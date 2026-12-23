package com.raddware.flaremap

import com.raddware.flaremap.core.data.onboarding.OnboardingStep
import com.raddware.flaremap.core.data.onboarding.StartPoint
import com.raddware.flaremap.core.data.opening.CopyResult
import com.raddware.flaremap.core.data.opening.DataOpening
import com.raddware.flaremap.core.data.opening.DataState
import com.raddware.flaremap.core.data.opening.ResetResult
import com.raddware.flaremap.core.data.opening.StorageCause
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.localization.LanguageSource
import com.raddware.flaremap.core.mvi.Reducer
import com.raddware.flaremap.core.mvi.StoreLogic
import com.raddware.flaremap.core.platform.ExportResult
import com.raddware.flaremap.core.platform.UnlockResult
import com.raddware.flaremap.core.testing.FakeDataFileCopy
import com.raddware.flaremap.core.testing.FakeDataOpening
import com.raddware.flaremap.core.testing.FakeDataReset
import com.raddware.flaremap.core.testing.FakeFileExport
import com.raddware.flaremap.core.testing.FakeOnboardingProgress
import com.raddware.flaremap.core.testing.FakePersonRepository
import com.raddware.flaremap.core.testing.FakeSettingsStore
import com.raddware.flaremap.core.testing.FakeUnlockGate
import com.raddware.flaremap.core.testing.RecordingLogger
import com.raddware.flaremap.core.testing.StoreHarness
import com.raddware.flaremap.core.testing.TestAppDispatchers
import com.raddware.flaremap.feature.onboarding.api.OnboardingRoute
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

private typealias StartErrorHarness =
    StoreHarness<StartErrorState, StartErrorIntent, StartErrorPartial, Nothing>

/** The start error's Processor, Reducer and policy on a real Store, over a real [StartFollower] (ADR 0015). */
@OptIn(ExperimentalCoroutinesApi::class) // runCurrent, advanceTimeBy, UnconfinedTestDispatcher
class StartErrorProcessorTest {
    private val copies = FakeDataFileCopy()
    private val reset = FakeDataReset()
    private val files = FakeFileExport()
    private val unlock = FakeUnlockGate()
    private val shownLanguage = MutableStateFlow(AppLanguage.English)
    private val languages = object : LanguageSource {
        override val language = shownLanguage
    }

    private val notKnown = DataState.Refused(StorageCause.NotKnown, detail = null)
    private val inUse = DataState.Refused(StorageCause.InUse, detail = null)
    private val opened = DataState.Opened(StartPoint.App)
    private val nobody = DataState.Opened(StartPoint.Onboarding(OnboardingStep.Name, nobody = true))
    private val copySaved = StartErrorNotice.CopySaved(copies.fileName)

    private lateinit var navigator: AppNavigator
    private lateinit var start: StartFollower

    /** Every State the Store had after its first one, oldest first. */
    private val states = mutableListOf<StartErrorState>()

    private val recordingReducer = Reducer<StartErrorState, StartErrorPartial> { state, partial ->
        StartErrorReducer.reduce(state, partial).also { if (it != state) states += it }
    }

    /** The settings are read at once, from data of their own, so only the follower makes attempts on [opening]. */
    private fun TestScope.follower(opening: DataOpening): StartFollower {
        val settings = FakeSettingsStore()
        val open = FakeDataOpening()
        val startup = StartupSettings(
            open,
            LanguageSetting(settings, open, FakeDeviceLanguage("en")),
            ThemeSetting(settings, open),
            MotionSetting(settings, open, FakeSystemReducedMotion()),
            DisplaySizeSetting(settings, open, buildInfoOf("Desktop")),
            backgroundScope,
        ).also { it.start() }
        navigator = AppNavigator(TestAppDispatchers(testScheduler))
        val progress = FakeOnboardingProgress(FakePersonRepository(), settings)
        return StartFollower(opening, startup, progress, navigator, RecordingLogger())
    }

    /** The error is shown for [opening]'s first state, and follows it. */
    private fun TestScope.harness(opening: DataOpening, failFast: Boolean = true): StartErrorHarness {
        val follower = follower(opening)
        start = follower
        backgroundScope.launch { follower.follow() }
        val harness = StartErrorHarness(
            this,
            startErrorState(follower.state.value, canSave = true),
            StoreLogic(
                StartErrorProcessor(follower, copies, reset, files, unlock, languages),
                recordingReducer,
                ::startErrorPolicy,
            ),
            failFast,
            startIntents = listOf(StartErrorIntent.ObserveStart),
        )
        runCurrent()
        return harness
    }

    private fun TestScope.send(harness: StartErrorHarness, vararg intents: StartErrorIntent) = intents.forEach {
        harness.dispatch(it)
        runCurrent()
    }

    private fun TestScope.askToDelete(harness: StartErrorHarness) = send(
        harness,
        StartErrorIntent.OpenQuestion,
        StartErrorIntent.SetUnderstood(true),
        StartErrorIntent.DeleteEverything,
    )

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

        send(harness, StartErrorIntent.SaveCopy, StartErrorIntent.DeleteEverything)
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

                harness.dispatch(given)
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
        taps.forEach(harness::dispatch)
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

    @Test
    fun aDeleteThatDoesNotEndWellSaysSoInTheQuestion() = runTest {
        val opening = FakeDataOpening(notKnown)
        val harness = harness(opening)
        val ticked = StartFreshQuestion(isUnderstood = true)
        val rows = listOf(
            ResetResult.NothingDeleted to ticked.copy(notice = StartErrorNotice.NothingDeleted),
            ResetResult.Unfinished to ticked.copy(notice = StartErrorNotice.DeleteUnfinished),
            ResetResult.DataOpened to null,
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
        val harness = harness(FakeDataOpening(notKnown))
        for ((before, result) in listOf(ResetResult.NothingDeleted, ResetResult.Unfinished).withIndex()) {
            reset.nextResult = result
            send(harness, StartErrorIntent.CloseQuestion)
            askToDelete(harness)
            send(harness, StartErrorIntent.DeleteEverything)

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
        assertEquals(StartErrorNotice.DeleteUnfinished, harness.state.question?.notice)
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
        harness.dispatch(StartErrorIntent.CloseQuestion)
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
