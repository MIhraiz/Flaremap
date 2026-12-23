package com.raddware.flaremap

import com.raddware.flaremap.core.data.opening.DataOpening
import com.raddware.flaremap.core.data.opening.DataState
import com.raddware.flaremap.core.data.opening.ResetResult
import com.raddware.flaremap.core.data.opening.StorageCause
import com.raddware.flaremap.core.mvi.IntentPolicy
import com.raddware.flaremap.core.mvi.Output
import com.raddware.flaremap.core.mvi.StoreConfig
import com.raddware.flaremap.core.platform.UnlockResult
import com.raddware.flaremap.core.testing.FakeDataOpening
import com.raddware.flaremap.core.testing.TestAppDispatchers
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * "Start fresh?" and a copy when the user gives it up, or the cause changes, around the moment the unlock answers
 * (ADR 0015; S1114, S1116): the user's latest word wins, however late the State hears of it.
 */
@OptIn(ExperimentalCoroutinesApi::class) // runCurrent, advanceTimeBy, UnconfinedTestDispatcher
internal class StartErrorConfirmationTest : StartErrorFixture() {
    /** On a desktop the prompt does not cover the app: "Cancel" there wins over an unlock that comes after it. */
    @Test
    fun aQuestionClosedOrClearedDuringTheUnlockDeletesNothing() = runTest {
        val harness = harness(FakeDataOpening(notKnown))
        for (answer in listOf(UnlockResult.Unlocked, UnlockResult.NotAvailable)) {
            for (given in listOf(StartErrorIntent.CloseQuestion, StartErrorIntent.SetUnderstood(false))) {
                val prompt = CompletableDeferred<Unit>()
                unlock.nextDeviceAnswer = answer
                unlock.whileAsked = { prompt.await() }
                askToDelete(harness)
                assertEquals(null, harness.state.work, "nothing is deleted yet, so it does not say so")

                send(harness, given)
                prompt.complete(Unit)
                runCurrent()

                assertEquals(0, reset.deletes)
                assertEquals(null, harness.state.notice)
                send(harness, StartErrorIntent.CloseQuestion)
                assertEquals(StartErrorState(StorageCause.NotKnown), harness.state)
            }
        }
    }

    /** S1193: without a ticked box only a delete that is pending is confirmed, and only while it is still so. */
    @Test
    fun onlyAPendingDeleteNeedsNoBox() = runTest {
        for (cause in StorageCause.entries) {
            val harness = harness(FakeDataOpening(DataState.Refused(cause, detail = null)))
            for (shown in listOf(harness.state, StartErrorState(StorageCause.ResetPending))) {
                val heard = confirmation.heard(StartErrorIntent.DeleteEverything(), shown)

                val isPending = cause == StorageCause.ResetPending
                assertEquals(isPending, (heard as StartErrorIntent.DeleteEverything).confirmation != null, "$cause")
            }
            send(harness, StartErrorIntent.OpenQuestion, StartErrorIntent.DeleteEverything())
        }
        assertEquals(1, unlock.deviceReasons.size, "only for that one the unlock is asked")
    }

    /**
     * Its question can be given up too while the unlock is asked: that attempt is then not made, also if the question
     * is open again by then, which needs no box and so looks to the State as it did before.
     */
    @Test
    fun aPendingDeleteWhoseQuestionIsClosedDuringTheUnlockIsNotTriedNow() = runTest {
        reset.causeThen = StorageCause.ResetPending
        val shown = StartErrorState(StorageCause.ResetPending)
        val rows = mapOf(
            listOf(StartErrorIntent.CloseQuestion) to shown,
            listOf(StartErrorIntent.CloseQuestion, StartErrorIntent.OpenQuestion) to
                shown.copy(question = StartFreshQuestion(isUnfinished = true)),
        )
        for ((given, left) in rows) {
            val harness = harness(FakeDataOpening(pending))
            val prompt = CompletableDeferred<Unit>()
            unlock.whileAsked = { prompt.await() }
            val before = unlock.deviceReasons.size
            send(harness, StartErrorIntent.OpenQuestion, StartErrorIntent.DeleteEverything())
            assertEquals(before + 1, unlock.deviceReasons.size)

            given.forEach { harness.give(it) }
            prompt.complete(Unit)
            runCurrent()

            assertEquals(0, reset.deletes, "$given")
            assertEquals(left, harness.state, "$given")
        }
    }

    /** S1114: what the user did just before the unlock answered counts, though the State does not show it yet. */
    @Test
    fun aQuestionGivenUpButNotYetReducedWhenTheUnlockAnswersDeletesNothing() = runTest {
        val harness = harness(FakeDataOpening(notKnown))
        val shown = StartErrorState(StorageCause.NotKnown)
        val rows = listOf(
            StartErrorIntent.CloseQuestion to shown,
            StartErrorIntent.SetUnderstood(false) to shown.copy(question = StartFreshQuestion()),
        )
        for (answer in listOf(UnlockResult.Unlocked, UnlockResult.NotAvailable)) {
            for ((given, left) in rows) {
                val prompt = CompletableDeferred<Unit>()
                unlock.nextDeviceAnswer = answer
                unlock.whileAsked = { prompt.await() }
                askToDelete(harness)

                harness.give(given)
                prompt.complete(Unit)
                runCurrent()

                assertEquals(0, reset.deletes, "$given, $answer")
                assertEquals(left, harness.state, "$given, $answer")
                send(harness, StartErrorIntent.CloseQuestion)
            }
        }
    }

    /**
     * S1116: the cause changes to one that offers neither a copy nor "Start fresh" at the moment the unlock answers,
     * just before it and just after it. The State does not show it yet in either case.
     */
    @Test
    fun aCauseThatChangedButIsNotYetReducedWhenTheUnlockAnswersStopsTheWork() = runTest {
        for (isCopy in listOf(true, false)) {
            for (isCauseFirst in listOf(true, false)) {
                val prompt = CompletableDeferred<Unit>()
                unlock.whileAsked = { prompt.await() }
                val fake = FakeDataOpening(notKnown, inUse)
                val opening = object : DataOpening by fake {
                    override suspend fun open(): DataState {
                        if (!isCauseFirst) prompt.complete(Unit)
                        return fake.open()
                    }
                }
                val harness = harness(opening)
                backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                    start.state.first { it == StartState.Failed(StorageCause.InUse) }
                    prompt.complete(Unit)
                }
                if (isCopy) send(harness, StartErrorIntent.SaveCopy) else askToDelete(harness)

                advanceTimeBy(SETTING_READ_PAUSE)
                runCurrent()

                val case = "copy $isCopy, the cause first $isCauseFirst"
                assertEquals(true, prompt.isCompleted, case)
                assertEquals(0, copies.copies + reset.deletes, case)
                assertEquals(StartErrorState(StorageCause.InUse), harness.state, case)
            }
        }
    }

    /**
     * S1114 in any order of the main thread's work: what the user does to the question, and each new cause, reaches the
     * State many turns late, also through `Ordered`. A "Cancel" or a cleared box given before the unlock answers, or
     * even before the delete itself begins, wins all the same.
     */
    @Test
    fun aQuestionGivenUpWinsHoweverLateTheStateHearsOfIt() = runTest {
        val questionOrdered = { intent: StartErrorIntent ->
            if (intent.isAboutTheQuestion()) IntentPolicy.Ordered("question") else startErrorPolicy(intent)
        }
        for (policy in listOf(questionOrdered, ::startErrorPolicy)) {
            for (turns in 0..MANY_TURNS) {
                for (given in givenUp + givenUpAndTickedAgain) {
                    for (isAnsweredFirst in listOf(false, true)) {
                        val prompt = CompletableDeferred<Unit>()
                        unlock.whileAsked = { prompt.await() }
                        val harness = harness(FakeDataOpening(notKnown), policy = policy, late = { Late(it, turns) })
                        askToDelete(harness)
                        assertEquals(true, harness.state.canDelete)

                        if (isAnsweredFirst) prompt.complete(Unit)
                        given.forEach { harness.give(it) }
                        prompt.complete(Unit)
                        runCurrent()

                        assertEquals(0, reset.deletes, "$given, $turns turns late, answered first $isAnsweredFirst")
                        assertEquals(null, harness.state.work)
                    }
                }
            }
        }
    }

    /** "Delete everything" tapped in the same turn as a "Cancel" before it confirms nothing. */
    @Test
    fun aDeleteTappedRightAfterTheQuestionWasGivenUpAsksForNothing() = runTest {
        for (turns in 0..MANY_TURNS) {
            for (given in givenUp) {
                val harness = harness(FakeDataOpening(notKnown), late = { Late(it, turns) })
                send(harness, StartErrorIntent.OpenQuestion, StartErrorIntent.SetUnderstood(true))

                given.forEach { harness.give(it) }
                harness.give(StartErrorIntent.DeleteEverything())
                runCurrent()

                assertEquals(0, unlock.deviceReasons.size + reset.deletes, "$given, $turns turns late")
            }
        }
    }

    /** S1116 in any order: a cause that does not offer the work stops it before the State has heard of that cause. */
    @Test
    fun aNewCauseWinsHoweverLateTheStateHearsOfIt() = runTest {
        for (turns in 0..MANY_TURNS) {
            for (isCopy in listOf(true, false)) {
                val prompt = CompletableDeferred<Unit>()
                unlock.whileAsked = { prompt.await() }
                val harness = harness(FakeDataOpening(notKnown, inUse), late = { Late(it, turns) })
                backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                    start.state.first { it == StartState.Failed(StorageCause.InUse) }
                    prompt.complete(Unit)
                }
                if (isCopy) send(harness, StartErrorIntent.SaveCopy) else askToDelete(harness)
                advanceTimeBy(SETTING_READ_PAUSE)
                runCurrent()

                assertEquals(0, copies.copies + reset.deletes, "copy $isCopy, $turns turns late")
                assertEquals(StartErrorState(StorageCause.InUse), harness.state, "copy $isCopy, $turns turns late")
            }
        }
    }

    /**
     * S1189: the cause changes while the unlock is asked, and the question is ticked again under the cause shown then.
     * The old unlock's answer deletes nothing, however late the State hears of anything; a new press does.
     */
    @Test
    fun anUnlockAskedBeforeTheCauseChangedNeverDeletes() = runTest {
        val again = listOf(StartErrorIntent.OpenQuestion, StartErrorIntent.SetUnderstood(true))
        val rows = listOf(
            // The question closed with the first change, and is opened again under the cause it began with.
            listOf(inUse, notKnown) to again,
            listOf(inUse, damaged) to again,
            // The question stayed open and ticked.
            listOf(damaged) to emptyList(),
            listOf(damaged, notKnown) to emptyList(),
        )
        for ((causes, taps) in rows) {
            for (turns in 0..MANY_TURNS) {
                for (isTickedInTheSameTurn in listOf(true, false)) {
                    val case = "$causes, $turns turns late, in the same turn $isTickedInTheSameTurn"
                    val deletes = reset.deletes
                    val prompt = CompletableDeferred<Unit>()
                    unlock.whileAsked = { prompt.await() }
                    val harness = harness(FakeDataOpening(notKnown, *causes.toTypedArray()), late = { Late(it, turns) })
                    askToDelete(harness)
                    repeat(causes.size) {
                        advanceTimeBy(SETTING_READ_PAUSE)
                        runCurrent()
                    }
                    taps.forEach { harness.give(it) }
                    if (!isTickedInTheSameTurn) runCurrent()
                    prompt.complete(Unit)
                    runCurrent()

                    assertEquals(deletes, reset.deletes, case)
                    val ticked = StartFreshQuestion(isUnderstood = true)
                    assertEquals(StartErrorState(causes.last().cause, question = ticked), harness.state, case)

                    reset.causeThen = causes.last().cause
                    send(harness, StartErrorIntent.DeleteEverything())
                    assertEquals(deletes + 1, reset.deletes, case)
                }
            }
        }
    }

    /**
     * S1189 around the moment the unlock answers: the new cause comes some turns before it, with it or after it, and
     * offers "Start fresh" too. A delete begins only if the cause has not changed by then.
     */
    @Test
    fun aDeleteNeverBeginsUnderAnotherCauseThanItWasConfirmedUnder() = runTest {
        val begun = mutableListOf<StartState>()
        reset.whileDeleting = { begun += start.state.value }
        reset.nextResult = ResetResult.NothingDeleted
        for (turns in listOf(0, 1, MANY_TURNS)) {
            for (offset in -MANY_TURNS..MANY_TURNS) {
                val prompt = CompletableDeferred<Unit>()
                val arrival = CompletableDeferred<Unit>()
                unlock.whileAsked = { prompt.await() }
                reset.causeThen = StorageCause.NotKnown
                val fake = FakeDataOpening(notKnown, damaged)
                val opening = object : DataOpening by fake {
                    override suspend fun open(): DataState {
                        arrival.await()
                        reset.causeThen = StorageCause.Damaged
                        return fake.open()
                    }
                }
                val harness = harness(opening, late = { Late(it, turns) })
                askToDelete(harness)
                advanceTimeBy(SETTING_READ_PAUSE)
                runCurrent()

                backgroundScope.launch {
                    repeat(maxOf(0, -offset)) { yield() }
                    arrival.complete(Unit)
                }
                backgroundScope.launch {
                    repeat(maxOf(0, offset)) { yield() }
                    prompt.complete(Unit)
                }
                runCurrent()
                assertEquals(StorageCause.Damaged, harness.state.cause)
            }
        }
        assertEquals(setOf<StartState>(StartState.Failed(StorageCause.NotKnown)), begun.toSet())
    }

    /** S1189 where the State never hears of the cause: one that came and went counts, and so does one it shows late. */
    @Test
    fun aChangeOfCauseTheStateDidNotShowCountsToo() = runTest {
        val deaf = { processor: StartErrorTestProcessor -> Deaf(processor) }
        val prompt = CompletableDeferred<Unit>()
        unlock.whileAsked = { prompt.await() }
        val cameAndWent = harness(FakeDataOpening(notKnown, damaged, notKnown), late = deaf)
        askToDelete(cameAndWent)
        repeat(2) {
            advanceTimeBy(SETTING_READ_PAUSE)
            runCurrent()
        }
        prompt.complete(Unit)
        runCurrent()
        assertEquals(1, unlock.deviceReasons.size)
        assertEquals(0, reset.deletes)

        val shownLate = harness(FakeDataOpening(notKnown, damaged), late = deaf)
        send(shownLate, StartErrorIntent.OpenQuestion, StartErrorIntent.SetUnderstood(true))
        advanceTimeBy(SETTING_READ_PAUSE)
        runCurrent()
        assertEquals(StorageCause.NotKnown, shownLate.state.cause)
        send(shownLate, StartErrorIntent.DeleteEverything())
        assertEquals(1, unlock.deviceReasons.size, "pressed for a cause that is no longer the present one")
        assertEquals(0, reset.deletes)
    }

    /** Asking again after the question was given up is a new confirmation, and that one deletes. */
    @Test
    fun aQuestionThatWasGivenUpCanBeConfirmedAgain() = runTest {
        reset.nextResult = ResetResult.NothingDeleted
        val harness = harness(FakeDataOpening(notKnown))
        send(harness, StartErrorIntent.OpenQuestion, StartErrorIntent.SetUnderstood(true))
        send(harness, StartErrorIntent.CloseQuestion)
        askToDelete(harness)
        assertEquals(1, reset.deletes)

        send(harness, StartErrorIntent.SetUnderstood(false), StartErrorIntent.SetUnderstood(true))
        send(harness, StartErrorIntent.DeleteEverything())
        assertEquals(2, reset.deletes)
    }

    /** The question stays open while everything is deleted, so a "Cancel" then must not turn "Try again" off. */
    @Test
    fun aDeleteCanBeTriedAgainAfterACancelWhileItRan() = runTest {
        reset.nextResult = ResetResult.NothingDeleted
        for ((before, given) in listOf(
            StartErrorIntent.CloseQuestion,
            StartErrorIntent.SetUnderstood(false),
        ).withIndex()) {
            val running = CompletableDeferred<Unit>()
            reset.whileDeleting = { running.await() }
            val harness = harness(FakeDataOpening(notKnown))
            askToDelete(harness)
            assertEquals(StartErrorWork.Deleting, harness.state.work)
            send(harness, given)
            running.complete(Unit)
            runCurrent()
            val asked = StartFreshQuestion(isUnderstood = true, notice = StartErrorNotice.NothingDeleted)
            assertEquals(asked, harness.state.question, "$given")

            send(harness, StartErrorIntent.DeleteEverything())
            assertEquals((before + 1) * 2, reset.deletes, "$given")
        }
    }

    /** A delete that reached the Processor past [StartErrorStore] was confirmed by nobody. */
    @Test
    fun aDeleteWithoutAConfirmationAsksForNothing() = runTest {
        val harness = harness(FakeDataOpening(notKnown))
        send(harness, StartErrorIntent.OpenQuestion, StartErrorIntent.SetUnderstood(true))
        harness.dispatch(StartErrorIntent.DeleteEverything())
        runCurrent()

        assertEquals(0, unlock.deviceReasons.size + reset.deletes)
        assertEquals(true, harness.state.canDelete)
    }

    /** The app's own Store, over [follower]. */
    private fun TestScope.appStore(follower: StartFollower): StartErrorStore {
        backgroundScope.launch { follower.follow() }
        runCurrent()
        val main = TestAppDispatchers(testScheduler)
        return StartErrorStore(
            processor(follower),
            confirmation,
            follower,
            files,
            StoreConfig(failFast = true) {},
            main,
        )
    }

    /** The last moment there is: the delete was accepted and is about to begin in the next turn. */
    @Test
    fun aQuestionGivenUpInTheTurnTheDeleteIsAcceptedStillWins() = runTest {
        for (given in listOf(StartErrorIntent.CloseQuestion, StartErrorIntent.SetUnderstood(false))) {
            val store = appStore(follower(FakeDataOpening(notKnown)))
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                store.state.first { it.work == StartErrorWork.Deleting }
                store.dispatch(given)
            }
            for (tap in listOf(StartErrorIntent.OpenQuestion, StartErrorIntent.SetUnderstood(true))) {
                store.dispatch(tap)
                runCurrent()
            }
            store.dispatch(StartErrorIntent.DeleteEverything())
            runCurrent()

            assertEquals(0, reset.deletes, "$given")
            assertEquals(StartErrorState(StorageCause.NotKnown), store.state.value, "$given")
        }
        assertEquals(2, unlock.deviceReasons.size, "both were asked for")
    }

    /** The app's own Store lets the confirmation hear every tap. */
    @Test
    fun theStoreCountsTheTapsItself() = runTest {
        val store = appStore(follower(FakeDataOpening(notKnown)))
        reset.nextResult = ResetResult.NothingDeleted
        val prompt = CompletableDeferred<Unit>()
        unlock.whileAsked = { prompt.await() }
        val asked = listOf(
            StartErrorIntent.OpenQuestion,
            StartErrorIntent.SetUnderstood(true),
            StartErrorIntent.DeleteEverything(),
        )
        asked.forEach { store.dispatch(it).also { runCurrent() } }
        val confirmed = confirmation.heard(StartErrorIntent.DeleteEverything(), store.state.value)
        assertEquals(true, confirmation.stands((confirmed as StartErrorIntent.DeleteEverything).confirmation))
        store.dispatch(StartErrorIntent.CloseQuestion)
        assertEquals(false, confirmation.stands(confirmed.confirmation), "at once, before anything runs")
        prompt.complete(Unit)
        runCurrent()
        assertEquals(0, reset.deletes)

        asked.forEach { store.dispatch(it).also { runCurrent() } }
        assertEquals(1, reset.deletes)
        assertEquals(StartErrorNotice.NothingDeleted, store.state.value.question?.notice)
    }

    private val givenUp = listOf(
        listOf(StartErrorIntent.CloseQuestion),
        listOf(StartErrorIntent.SetUnderstood(false)),
    )
    private val givenUpAndTickedAgain = listOf(
        listOf(StartErrorIntent.CloseQuestion, StartErrorIntent.OpenQuestion, StartErrorIntent.SetUnderstood(true)),
        listOf(StartErrorIntent.SetUnderstood(false), StartErrorIntent.SetUnderstood(true)),
    )

    /** Tells of the first cause only, as if the State had not heard of the later ones yet. */
    private class Deaf(private val processor: StartErrorTestProcessor) : StartErrorTestProcessor by processor {
        override fun process(
            intent: StartErrorIntent,
            state: () -> StartErrorState,
        ): Flow<Output<StartErrorPartial, Nothing>> {
            val told = processor.process(intent, state)
            return if (intent == StartErrorIntent.ObserveStart) told.take(1) else told
        }
    }

    /** Tells what [processor] says of the question and of the cause [turns] turns of the main thread too late. */
    private class Late(private val processor: StartErrorTestProcessor, private val turns: Int) :
        StartErrorTestProcessor by processor {
        override fun process(
            intent: StartErrorIntent,
            state: () -> StartErrorState,
        ): Flow<Output<StartErrorPartial, Nothing>> {
            val told = processor.process(intent, state)
            val isLate = intent.isAboutTheQuestion() || intent == StartErrorIntent.ObserveStart
            return if (isLate) told.onEach { repeat(turns) { yield() } } else told
        }
    }

    private companion object {
        const val MANY_TURNS = 12

        fun StartErrorIntent.isAboutTheQuestion() = when (this) {
            StartErrorIntent.OpenQuestion, StartErrorIntent.CloseQuestion, is StartErrorIntent.SetUnderstood -> true
            else -> false
        }
    }
}
