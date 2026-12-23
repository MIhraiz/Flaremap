package com.raddware.flaremap

import com.raddware.flaremap.core.data.opening.CopyResult
import com.raddware.flaremap.core.data.opening.DataOpening
import com.raddware.flaremap.core.data.opening.DataState
import com.raddware.flaremap.core.data.opening.ResetResult
import com.raddware.flaremap.core.data.opening.StorageCause
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.platform.ExportResult
import com.raddware.flaremap.core.platform.UnlockResult
import com.raddware.flaremap.core.testing.FakeDataOpening
import com.raddware.flaremap.feature.onboarding.api.OnboardingRoute
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The start error's Processor, Reducer and policy on a real Store, over a real [StartFollower] (ADR 0015). */
@OptIn(ExperimentalCoroutinesApi::class) // runCurrent, advanceTimeBy
internal class StartErrorProcessorTest : StartErrorFixture() {
    @Test
    fun theFirstStateIsTheOneToShow() {
        assertEquals(StorageCause.InUse, startErrorState(StartState.Failed(StorageCause.InUse), canSave = true).cause)
        for (start in listOf(StartState.Reading, StartState.Decided)) {
            assertEquals(StartErrorState(canSave = false), startErrorState(start, canSave = false))
        }
    }

    /** The app tries again by itself; when that works everything closes and the State is the first one again. */
    @Test
    fun theErrorFollowsTheStartAndIsLeftWhenTheDataOpens() = runTest {
        val harness = harness(FakeDataOpening(notKnown, inUse, notKnown, opened))
        assertEquals(StorageCause.NotKnown, harness.state.cause)

        advanceTimeBy(SETTING_READ_PAUSE)
        runCurrent()
        assertEquals(StorageCause.InUse, harness.state.cause)
        advanceTimeBy(SETTING_READ_PAUSE)
        runCurrent()
        send(harness, StartErrorIntent.OpenQuestion, StartErrorIntent.SetUnderstood(true))
        assertEquals(StartFreshQuestion(isUnderstood = true), harness.state.question)
        assertEquals(false, harness.state.isRetrying, "the app's own attempts do not show")

        advanceTimeBy(SETTING_READ_PAUSE)
        runCurrent()
        assertEquals(StartErrorState(), harness.state)
    }

    @Test
    fun tryAgainIsBusyUntilTheAttemptEndedAndTriesAtOnce() = runTest {
        val fake = FakeDataOpening(notKnown, notKnown, opened)
        val ended = Channel<Unit>()
        val opening = object : DataOpening by fake {
            override suspend fun open(): DataState {
                ended.receive()
                return fake.open()
            }
        }
        val harness = harness(opening)
        send(harness, StartErrorIntent.TryAgain)
        val busy = StartErrorState(StorageCause.NotKnown, isRetrying = true)
        assertEquals(busy, harness.state)

        ended.trySend(Unit)
        runCurrent()
        assertEquals(1, fake.attempts)
        assertEquals(busy.copy(isRetrying = false), harness.state, "it was refused again")

        states.clear()
        send(harness, StartErrorIntent.TryAgain)
        ended.trySend(Unit)
        runCurrent()
        assertEquals(listOf(busy, StartErrorState()), states, "it stays busy until the error is left")
    }

    /** A cause with no "Try again" has none to press; a tap that was on its way when the cause changed is ignored. */
    @Test
    fun anActionTheCauseDoesNotOfferDoesNothing() = runTest {
        val opening = FakeDataOpening(DataState.Refused(StorageCause.NewerVersion, detail = null))
        val harness = harness(opening)
        send(harness, StartErrorIntent.TryAgain)
        askToDelete(harness)

        assertEquals(0, opening.attempts)
        assertEquals(0, reset.deletes)
        assertEquals(StartErrorState(StorageCause.NewerVersion), harness.state)

        val held = harness(FakeDataOpening(inUse))
        send(held, StartErrorIntent.SaveCopy)
        assertEquals(emptyList(), unlock.deviceReasons)
        assertEquals(StartErrorState(StorageCause.InUse), held.state)
    }

    @Test
    fun updateTheAppSaysThatItIsNotBuiltAndCanBeDismissed() = runTest {
        val harness = harness(FakeDataOpening(DataState.Refused(StorageCause.NewerVersion, detail = null)))
        send(harness, StartErrorIntent.UpdateApp)
        assertEquals(StartErrorNotice.UpdateNotBuilt, harness.state.notice)

        send(harness, StartErrorIntent.DismissNotice)
        assertEquals(null, harness.state.notice)
    }

    /** Each answer of the copy and of the platform's dialog, with what is said of it (ADR 0015, decision 5). */
    @Test
    fun eachEndOfACopyIsToldApart() = runTest {
        val harness = harness(FakeDataOpening(notKnown))
        val unreadable = StartErrorNotice.CopyNotRead
        val rows = listOf(
            CopyRow(ExportResult.Saved, said = copySaved),
            CopyRow(ExportResult.Cancelled, said = null),
            CopyRow(ExportResult.NotSaved, said = StartErrorNotice.CopyNotWritten),
            CopyRow(ExportResult.NotSaved, sourceFailed = true, said = unreadable),
            CopyRow(ExportResult.NotAvailable, said = StartErrorNotice.CopyNotWritten),
            CopyRow(ExportResult.Saved, refusal = CopyResult.Unreadable, said = unreadable),
            CopyRow(ExportResult.Saved, refusal = CopyResult.DataOpened, said = null),
        )
        for (row in rows) {
            files.nextResult = row.result
            copies.sourceFailed = row.sourceFailed
            copies.refusal = row.refusal
            send(harness, StartErrorIntent.DismissNotice, StartErrorIntent.SaveCopy)

            assertEquals(row.said, harness.state.notice, row.toString())
            assertEquals(null, harness.state.work, row.toString())
        }

        assertEquals(rows.size, copies.copies)
        assertEquals(List(rows.size) { "Save a copy" }, unlock.deviceReasons)
        assertEquals(List(5) { copies.fileName }, files.requests.map { it.name })
    }

    private data class CopyRow(
        val result: ExportResult,
        val sourceFailed: Boolean = false,
        val refusal: CopyResult<Nothing>? = null,
        val said: StartErrorNotice?,
    )

    /** While the save dialog is open: busy, no second copy, and nothing is deleted under it. */
    @Test
    fun whileACopyIsMadeNoOtherWorkBegins() = runTest {
        val chosen = CompletableDeferred<Unit>()
        files.whileOpen = { chosen.await() }
        val harness = harness(FakeDataOpening(notKnown))
        send(harness, StartErrorIntent.OpenQuestion, StartErrorIntent.SetUnderstood(true), StartErrorIntent.SaveCopy)
        assertEquals(StartErrorWork.Saving, harness.state.work)

        send(harness, StartErrorIntent.SaveCopy, StartErrorIntent.DeleteEverything())
        chosen.complete(Unit)
        runCurrent()

        assertEquals(1, copies.copies)
        assertEquals(0, reset.deletes)
        assertEquals(
            StartErrorState(
                StorageCause.NotKnown,
                isCopySaved = true,
                question = StartFreshQuestion(isUnderstood = true),
            ),
            harness.state,
        )
    }

    /** Nothing is busy yet while the prompt is up, so the one policy key keeps a second action away. */
    @Test
    fun whileThePromptIsUpNothingElseIsAskedFor() = runTest {
        val prompt = CompletableDeferred<Unit>()
        unlock.whileAsked = { prompt.await() }
        val harness = harness(FakeDataOpening(notKnown))
        send(harness, StartErrorIntent.SaveCopy, StartErrorIntent.SaveCopy)
        askToDelete(harness)
        prompt.complete(Unit)
        runCurrent()

        assertEquals(listOf("Save a copy"), unlock.deviceReasons)
        assertEquals(1, copies.copies)
        assertEquals(0, reset.deletes)
    }

    /** S783: a cancelled unlock says nothing; S1080: one that could not be asked does, where the user is. */
    @Test
    fun withoutTheUnlockNothingIsCopiedOrDeleted() = runTest {
        shownLanguage.value = AppLanguage.Arabic
        val harness = harness(FakeDataOpening(notKnown))
        val failed = StartErrorNotice.UnlockNotConfirmed
        val rows = listOf(
            UnlockResult.Cancelled to null,
            UnlockResult.NoCredential to failed,
            UnlockResult.NotAvailable to failed,
        )
        for ((answer, said) in rows) {
            unlock.nextDeviceAnswer = answer
            send(harness, StartErrorIntent.SaveCopy)
            assertEquals(StartErrorState(StorageCause.NotKnown, notice = said), harness.state, "copy, $answer")

            send(harness, StartErrorIntent.DismissNotice)
            askToDelete(harness)
            val question = StartFreshQuestion(isUnderstood = true, notice = said)
            assertEquals(StartErrorState(StorageCause.NotKnown, question = question), harness.state, "$answer")
            send(harness, StartErrorIntent.CloseQuestion)
        }

        assertEquals(0, copies.copies + reset.deletes)
        assertEquals(List(3) { listOf("حفظ نسخة", "احذف كل شيء") }.flatten(), unlock.deviceReasons)
    }

    /** MVI-12: a card and its Dismiss in one turn apply in their order. */
    @Test
    fun aCardAndItsDismissApplyInTheirOrder() = runTest {
        val harness = harness(FakeDataOpening(DataState.Refused(StorageCause.NewerVersion, detail = null)))
        states.clear()
        val taps =
            listOf(StartErrorIntent.UpdateApp, StartErrorIntent.DismissNotice, StartErrorIntent.UpdateApp)
        taps.forEach { harness.give(it) }
        runCurrent()

        val built = StartErrorNotice.UpdateNotBuilt
        assertEquals(listOf(built, null, built), states.map { it.notice })
    }

    /** MVI-12: several taps in one turn of the main thread apply in the order they came. */
    @Test
    fun tapsOnTheQuestionApplyInTheirOrder() = runTest {
        val harness = harness(FakeDataOpening(notKnown))
        val taps = listOf(
            StartErrorIntent.OpenQuestion,
            StartErrorIntent.SetUnderstood(true),
            StartErrorIntent.CloseQuestion,
            StartErrorIntent.OpenQuestion,
            StartErrorIntent.SetUnderstood(true),
            StartErrorIntent.SetUnderstood(false),
        )
        states.clear()
        taps.forEach { harness.give(it) }
        runCurrent()

        val expected = listOf(false, true, null, false, true, false)
        assertEquals(expected, states.map { it.question?.isUnderstood })
    }

    /** Owner, answer 5, and S1075: the app opened while the prompt was up, and its answer is dropped. */
    @Test
    fun anUnlockAfterTheDataOpenedDoesNothing() = runTest {
        val prompt = CompletableDeferred<Unit>()
        unlock.whileAsked = { prompt.await() }
        for (isCopy in listOf(true, false)) {
            val harness = harness(FakeDataOpening(notKnown, opened))
            if (isCopy) send(harness, StartErrorIntent.SaveCopy) else askToDelete(harness)
            advanceTimeBy(SETTING_READ_PAUSE)
            runCurrent()
            assertEquals(StartErrorState(), harness.state)
        }
        prompt.complete(Unit)
        runCurrent()

        assertEquals(0, copies.copies + reset.deletes)
    }

    /** The new data is made at once, not after the pause, and onboarding is the root the app is shown on. */
    @Test
    fun afterTheDeleteTheAppOpensOnOnboarding() = runTest {
        val opening = FakeDataOpening(notKnown, nobody)
        val deleted = CompletableDeferred<Unit>()
        reset.whileDeleting = { deleted.await() }
        val harness = harness(opening)
        askToDelete(harness)
        assertEquals(StartErrorWork.Deleting, harness.state.work)
        assertEquals(0, opening.attempts)

        states.clear()
        deleted.complete(Unit)
        runCurrent()

        assertEquals(listOf(StartErrorState()), states, "the question stays until the error is left")
        assertEquals(1, opening.attempts)
        assertEquals(OnboardingRoute, navigator.activeDestination.value)
        assertEquals(listOf("Delete everything"), unlock.deviceReasons)
    }

    /** The delete worked and new data cannot be made, as on a full device: the question is done with. */
    @Test
    fun afterADeleteWhoseNewDataDoesNotOpenTheErrorSaysWhy() = runTest {
        val harness = harness(FakeDataOpening(notKnown, DataState.Refused(StorageCause.NoSpace, detail = null)))
        askToDelete(harness)

        assertEquals(StartErrorState(StorageCause.NoSpace), harness.state)
    }

    /** S1184, S1189: the attempt the delete waits for can end with another cause, also one that offers it. */
    @Test
    fun aDeleteThatWaitedForAnAttemptDeletesOnlyForTheCauseItWasConfirmedUnder() = runTest {
        for (cause in StorageCause.entries) {
            val before = reset.deletes
            reset.causeThen = cause
            val harness = harness(FakeDataOpening(notKnown))
            askToDelete(harness)

            assertEquals(cause == StorageCause.NotKnown, reset.deletes > before, "$cause")
            assertEquals(StartErrorState(StorageCause.NotKnown), harness.state, "$cause: the question is done with")
        }
    }

    /** S1193: the attempt after it says that the delete is pending, so closing the question does not forget it. */
    @Test
    fun anUnfinishedDeleteStaysUnfinishedWhenTheQuestionIsClosedAndOpened() = runTest {
        val opening = FakeDataOpening(notKnown, pending, pending, nobody)
        val harness = harness(opening)
        reset.nextResult = ResetResult.Unfinished
        askToDelete(harness)
        assertEquals(1, opening.attempts, "asked at once, not after the pause")
        val shown = StartErrorState(StorageCause.ResetPending)
        val unfinished = StartFreshQuestion(isUnderstood = true, StartErrorNotice.DeleteUnfinished)
        assertEquals(shown.copy(question = unfinished), harness.state)

        send(harness, StartErrorIntent.CloseQuestion)
        assertEquals(shown, harness.state)
        send(harness, StartErrorIntent.SaveCopy)
        assertEquals(0, copies.copies, "what is left is not the data")
        send(harness, StartErrorIntent.OpenQuestion)
        assertEquals(shown.copy(question = StartFreshQuestion(isUnfinished = true)), harness.state)

        // No box to tick: it was confirmed before it began. The unlock is asked again.
        reset.causeThen = StorageCause.ResetPending
        send(harness, StartErrorIntent.DeleteEverything())
        assertEquals(2, reset.deletes)
        assertEquals(2, unlock.deviceReasons.size)
        assertEquals(StartErrorNotice.DeleteUnfinished, harness.state.question?.notice)

        reset.nextResult = ResetResult.Done
        send(harness, StartErrorIntent.DeleteEverything())
        assertEquals(StartErrorState(), harness.state)
        assertEquals(OnboardingRoute, navigator.activeDestination.value)
    }

    /** What the reset could not delete the next attempt could, and the new data is there or says why not. */
    @Test
    fun anUnfinishedDeleteThatTheNextAttemptFinishesIsDone() = runTest {
        reset.nextResult = ResetResult.Unfinished
        for ((answer, left) in listOf(nobody to StartErrorState(), inUse to StartErrorState(StorageCause.InUse))) {
            val harness = harness(FakeDataOpening(notKnown, answer))
            askToDelete(harness)
            assertEquals(left, harness.state)
        }
    }

    @Test
    fun aDeleteThatDoesNotEndWellSaysSoInTheQuestion() = runTest {
        val opening = FakeDataOpening(notKnown)
        val harness = harness(opening)
        val ticked = StartFreshQuestion(isUnderstood = true)
        val rows = listOf(
            ResetResult.NothingDeleted to ticked.copy(notice = StartErrorNotice.NothingDeleted),
            ResetResult.DataOpened to null,
            ResetResult.NotOffered to null,
        )
        for ((result, question) in rows) {
            reset.nextResult = result
            askToDelete(harness)
            assertEquals(StartErrorState(StorageCause.NotKnown, question = question), harness.state, "$result")
            send(harness, StartErrorIntent.CloseQuestion)
        }

        assertEquals(0, opening.attempts, "nothing new to open")
    }

    /** Owner, 2026-12-21: the unlock is asked before "Delete everything", so also when it is tried again. */
    @Test
    fun everyTryAtTheDeleteAsksForTheUnlock() = runTest {
        val harness = harness(FakeDataOpening(notKnown, pending))
        for ((before, result) in listOf(ResetResult.NothingDeleted, ResetResult.Unfinished).withIndex()) {
            reset.nextResult = result
            send(harness, StartErrorIntent.CloseQuestion)
            askToDelete(harness)
            // Why the data is refused by then.
            if (result == ResetResult.Unfinished) reset.causeThen = StorageCause.ResetPending
            send(harness, StartErrorIntent.DeleteEverything())

            assertEquals((before + 1) * 2, reset.deletes, "$result")
            assertEquals((before + 1) * 2, unlock.deviceReasons.size, "$result")
        }
    }

    /** MVI-07, MVI-08: whatever is thrown, nothing stays busy and something is said. */
    @Test
    fun aFailureNobodyForesawLeavesNothingBusy() = runTest {
        val harness = harness(FakeDataOpening(notKnown), failFast = false)
        files.whileOpen = { throw IllegalStateException("the dialog broke") }
        send(harness, StartErrorIntent.SaveCopy)
        assertEquals(StartErrorState(StorageCause.NotKnown, notice = StartErrorNotice.CopyNotWritten), harness.state)
        assertEquals(1, harness.failures.size)

        files.whileOpen = { throw CancellationException("the dialog was given up") }
        send(harness, StartErrorIntent.DismissNotice, StartErrorIntent.SaveCopy)
        assertEquals(StartErrorState(StorageCause.NotKnown, notice = StartErrorNotice.CopyNotWritten), harness.state)
        assertEquals(1, harness.failures.size, "that is an end like any other")

        reset.whileDeleting = { throw IllegalStateException("the delete broke") }
        askToDelete(harness)
        assertEquals(StartErrorNotice.DeleteBroke, harness.state.question?.notice)
        assertEquals(null, harness.state.work)
    }

    /** MVI-10: nothing had begun, and that is said wherever the user is by then. */
    @Test
    fun anUnlockThatBreaksSaysThatNothingWasDeleted() = runTest {
        val harness = harness(FakeDataOpening(notKnown), failFast = false)
        val prompt = CompletableDeferred<Unit>()
        unlock.whileAsked = {
            prompt.await()
            error("the prompt broke")
        }
        askToDelete(harness)
        harness.give(StartErrorIntent.CloseQuestion)
        prompt.complete(Unit)
        runCurrent()
        val nothing = StartErrorNotice.NothingDeleted
        assertEquals(StartErrorState(StorageCause.NotKnown, notice = nothing), harness.state)

        send(harness, StartErrorIntent.DismissNotice)
        askToDelete(harness)
        val question = StartFreshQuestion(isUnderstood = true, notice = nothing)
        assertEquals(StartErrorState(StorageCause.NotKnown, question = question), harness.state)
        assertEquals(0, reset.deletes)
        assertEquals(2, harness.failures.size)
    }
}
