package com.raddware.flaremap.feature.settings.impl.stored

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.data.inventory.DataCounts
import com.raddware.flaremap.core.data.inventory.ExportProgress
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.localization.LanguageSource
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.core.mvi.StoreLogic
import com.raddware.flaremap.core.platform.DataPlace
import com.raddware.flaremap.core.platform.ExportResult
import com.raddware.flaremap.core.platform.UnlockResult
import com.raddware.flaremap.core.testing.FakeDataInventory
import com.raddware.flaremap.core.testing.FakeDataLocation
import com.raddware.flaremap.core.testing.FakeFileExport
import com.raddware.flaremap.core.testing.FakeUnlockGate
import com.raddware.flaremap.core.testing.StoreHarness
import com.raddware.flaremap.core.toast.Toast
import com.raddware.flaremap.feature.settings.impl.EnglishSettingsStrings
import com.raddware.flaremap.feature.settings.impl.FakeSettingsNavigation
import com.raddware.flaremap.feature.settings.impl.NoticeEntry
import com.raddware.flaremap.feature.settings.impl.RecordingToaster
import com.raddware.flaremap.feature.settings.impl.SettingsToasts
import com.raddware.flaremap.feature.settings.impl.privacy.PrivacyMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

private typealias StoredHarness = StoreHarness<StoredState, StoredIntent, StoredPartial, Nothing>

private val COUNTS = DataCounts(people = 3, illnesses = 4, checkIns = 2_100, meals = 412, sleep = 365, treatments = 6)

/** The Processor, Reducer and policy of What is stored on a real Store, with the fakes and the recording toaster. */
class StoredProcessorTest {
    private val inventory = FakeDataInventory(COUNTS)
    private val files = FakeFileExport()
    private val gate = FakeUnlockGate()
    private val navigation = FakeSettingsNavigation().apply { storedOpen.value = true }
    private val toaster = RecordingToaster()
    private val languages = object : LanguageSource {
        override val language = MutableStateFlow(AppLanguage.English)
    }

    private fun TestScope.harness(): StoredHarness {
        val records = StoredRecords(inventory, files, FakeDataLocation(), gate, navigation, languages)
        return StoreHarness(
            this,
            StoredState(records.place, records.canExport),
            StoreLogic(StoredProcessor(records, navigation, SettingsToasts(toaster)), StoredReducer, ::storedPolicy),
            startIntents = listOf<StoredIntent>(StoredIntent.Load),
        )
    }

    private val content =
        StoredState(DataPlace.PhoneOnly, canExport = true, phase = ScreenPhase.Content(), counts = COUNTS)

    @Test
    fun theCountsShowAndFollowTheirChanges() = runTest {
        val harness = harness()
        advanceUntilIdle()
        assertEquals(content, harness.state)

        inventory.counts = COUNTS.copy(meals = 413)
        advanceUntilIdle()

        assertEquals(content.copy(counts = COUNTS.copy(meals = 413)), harness.state)
    }

    /** S886: counts that cannot be read are the whole screen's error, worded as its own, and "Try again" loads. */
    @Test
    fun everyStoreErrorIsTheScreensOwnAndRetryLoadsAgain() = runTest {
        val errors =
            listOf(AppError.NotFound, AppError.Invalid, AppError.Storage, AppError.NotAvailable, AppError.Unexpected)
        for (error in errors) {
            inventory.failure = error
            val harness = harness()
            advanceUntilIdle()
            assertEquals(ScreenPhase.Error(StoredFailure.DidNotLoad), harness.state.phase, "$error")

            inventory.failure = null
            harness.dispatch(StoredIntent.Retry)
            advanceUntilIdle()
            assertEquals(content, harness.state)
        }
    }

    /** MVI-02: a load that fails while the counts show keeps them and is a notice; loading again clears it. */
    @Test
    fun aFailureWithTheCountsShownIsANoticeAndRetryClearsIt() = runTest {
        val harness = harness()
        advanceUntilIdle()
        inventory.failure = AppError.Storage
        harness.dispatch(StoredIntent.Load)
        advanceUntilIdle()
        val notice = NoticeEntry<StoredNotice>(0, StoredNotice.RefreshFailed)
        assertEquals(content.copy(notices = listOf(notice), noticeCount = 1), harness.state)

        inventory.failure = null
        harness.dispatch(StoredIntent.Retry)
        advanceUntilIdle()

        assertEquals(content.copy(noticeCount = 1), harness.state)
    }

    /** Sent once each, and one dismissed leaves the other. */
    @Test
    fun aDismissedNoticeGoesAlone() = runTest {
        val harness = harness()
        advanceUntilIdle()
        inventory.failure = AppError.Storage
        harness.dispatch(StoredIntent.Load)
        advanceUntilIdle()
        harness.dispatch(StoredIntent.Load)
        advanceUntilIdle()

        harness.dispatch(StoredIntent.DismissNotice(0))
        advanceUntilIdle()

        assertEquals(listOf(NoticeEntry<StoredNotice>(1, StoredNotice.RefreshFailed)), harness.state.notices)
    }

    @Test
    fun anExportSavesTheFileAndSaysSo() = runTest {
        languages.language.value = AppLanguage.Arabic
        val harness = harness()
        advanceUntilIdle()

        harness.dispatch(StoredIntent.Export)
        advanceUntilIdle()

        assertEquals(listOf(AppLanguage.Arabic), inventory.exports)
        assertEquals(listOf(inventory.file.name), files.requests.map { it.name })
        assertEquals(inventory.file.writeTo, files.requests.single().writeTo)
        assertEquals(listOf<Toast>(Toast.Info(StoredMessage.ExportSaved)), toaster.shown)
        assertEquals(content, harness.state)
    }

    /** The newest progress shows from the reading until the dialog has answered. */
    @Test
    fun theProgressShowsUntilTheDialogAnswers() = runTest {
        val read = CompletableDeferred<Unit>()
        val chosen = CompletableDeferred<Unit>()
        inventory.whileReading = { read.await() }
        files.whileOpen = { chosen.await() }
        val harness = harness()
        advanceUntilIdle()
        val running = content.copy(export = ExportStep.Running(ExportProgress(done = 2, total = 2)))

        harness.dispatch(StoredIntent.Export)
        advanceUntilIdle()
        assertEquals(running, harness.state)
        assertEquals(0, files.requests.size)

        read.complete(Unit)
        advanceUntilIdle()
        assertEquals(running, harness.state)
        assertEquals(1, files.requests.size)

        chosen.complete(Unit)
        advanceUntilIdle()
        assertEquals(content, harness.state)
    }

    /** One export at a time: a tap while one runs opens no second dialog, and the next one works. */
    @Test
    fun aTapWhileAnExportRunsIsIgnored() = runTest {
        val chosen = CompletableDeferred<Unit>()
        files.whileOpen = { chosen.await() }
        val harness = harness()
        advanceUntilIdle()
        harness.dispatch(StoredIntent.Export)
        advanceUntilIdle()

        harness.dispatch(StoredIntent.Export)
        advanceUntilIdle()
        assertEquals(1, inventory.exports.size)

        chosen.complete(Unit)
        advanceUntilIdle()
        assertEquals(1, files.requests.size)
        harness.dispatch(StoredIntent.Export)
        advanceUntilIdle()
        assertEquals(2, files.requests.size)
    }

    /** S886: closing the dialog says nothing, and it clears the note of an earlier failure. */
    @Test
    fun closingTheDialogGoesBackWithNoMessage() = runTest {
        val harness = harness()
        files.nextResult = ExportResult.NotSaved
        harness.dispatch(StoredIntent.Export)
        advanceUntilIdle()
        assertEquals(content.copy(export = ExportStep.Failed), harness.state)

        files.nextResult = ExportResult.Cancelled
        harness.dispatch(StoredIntent.Export)
        advanceUntilIdle()

        assertEquals(content, harness.state)
        assertEquals(emptyList(), toaster.shown)
    }

    /** Whatever comes back, the screen leaves "Exporting" and shows the failure, and the next export works. */
    @Test
    fun everyFailureIsTheNoteAndTheNextExportWorks() = runTest {
        val broken = IllegalStateException("a provider's bug")
        val failures = listOf<Pair<String, () -> Unit>>(
            "reading" to { inventory.failure = AppError.Storage },
            "reading threw" to { inventory.whileReading = { throw broken } },
            "not saved" to { files.nextResult = ExportResult.NotSaved },
            "no dialog" to { files.nextResult = ExportResult.NotAvailable },
            "saving threw" to { files.whileOpen = { throw broken } },
            "saving was cancelled by another" to { files.whileOpen = { throw CancellationException("not ours") } },
            "the lock's setting" to { gate.nextAnswer = null },
        )
        for ((what, fail) in failures) {
            val harness = harness()
            advanceUntilIdle()
            fail()
            harness.dispatch(StoredIntent.Export)
            advanceUntilIdle()
            assertEquals(content.copy(export = ExportStep.Failed), harness.state, what)
            assertEquals(emptyList(), toaster.shown, what)

            inventory.failure = null
            inventory.whileReading = {}
            files.nextResult = ExportResult.Cancelled
            files.whileOpen = {}
            gate.nextAnswer = UnlockResult.Unlocked
            harness.dispatch(StoredIntent.Export)
            advanceUntilIdle()
            assertEquals(content, harness.state, what)
        }
    }

    /** S874: every export asks the one unlock rule first, with the button's text, and reads only once it lets it. */
    @Test
    fun everyExportAsksForTheUnlockFirst() = runTest {
        val harness = harness()
        val readBefore = mutableListOf<Int>()
        gate.whileAsked = { readBefore += inventory.exports.size }
        repeat(2) {
            harness.dispatch(StoredIntent.Export)
            advanceUntilIdle()
        }

        assertEquals(List(2) { EnglishSettingsStrings.stored.export }, gate.reasons)
        assertEquals(listOf(0, 1), readBefore)
        assertEquals(2, files.requests.size)
    }

    /** Nothing is read before the unlock; a closed prompt says nothing. */
    @Test
    fun aClosedUnlockReadsNothing() = runTest {
        gate.nextAnswer = UnlockResult.Cancelled
        val harness = harness()

        harness.dispatch(StoredIntent.Export)
        advanceUntilIdle()

        assertEquals(content, harness.state)
        assertEquals(emptyList(), inventory.exports)
        assertEquals(emptyList(), toaster.shown)
    }

    /** S954: as in Privacy (S766), a lock that cannot be asked for has its own toast, and nothing is exported. */
    @Test
    fun anUnlockThatCannotBeAskedForHasItsToast() = runTest {
        val harness = harness()

        gate.nextAnswer = UnlockResult.NoCredential
        harness.dispatch(StoredIntent.Export)
        advanceUntilIdle()
        gate.nextAnswer = UnlockResult.NotAvailable
        harness.dispatch(StoredIntent.Export)
        advanceUntilIdle()

        val toasts = listOf<Toast>(
            Toast.Error(PrivacyMessage.NoScreenLock),
            Toast.Error(PrivacyMessage.LockNotAvailable),
        )
        assertEquals(toasts, toaster.shown)
        assertEquals(content, harness.state)
        assertEquals(emptyList(), inventory.exports)
    }

    /** While the prompt is open the export runs already, with no progress yet, so its button is off. */
    @Test
    fun theButtonIsOffWhileTheUnlockIsAskedFor() = runTest {
        gate.whileAsked = { awaitCancellation() }
        val harness = harness()

        harness.dispatch(StoredIntent.Export)
        advanceUntilIdle()

        assertEquals(content.copy(export = ExportStep.Running()), harness.state)
    }

    /** S950: another screen on top while the unlock was asked for, a check-in or another tab, ends it unread. */
    @Test
    fun aScreenOnTopDuringTheUnlockEndsItWithNothingRead() = runTest {
        gate.whileAsked = { navigation.storedOpen.value = false }
        val harness = harness()

        harness.dispatch(StoredIntent.Export)
        advanceUntilIdle()

        assertEquals(emptyList(), inventory.exports)
        assertEquals(emptyList(), files.requests)
        assertEquals(emptyList(), toaster.shown)
        assertEquals(content, harness.state)
    }

    /** S950: leaving during the unlock prompt, which then succeeds, reads nothing and opens no dialog. */
    @Test
    fun leavingDuringTheUnlockThatThenSucceedsReadsNothing() = runTest {
        val answered = CompletableDeferred<Unit>()
        gate.whileAsked = { answered.await() }
        val harness = harness()
        harness.dispatch(StoredIntent.Export)
        advanceUntilIdle()

        harness.cancel()
        navigation.storedOpen.value = false
        answered.complete(Unit)
        advanceUntilIdle()

        assertEquals(emptyList(), inventory.exports)
        assertEquals(emptyList(), files.requests)
        assertEquals(emptyList(), toaster.shown)
    }

    /** S950: a screen put on top while the records are read opens no dialog over it. */
    @Test
    fun aScreenOnTopDuringTheReadingOpensNoDialog() = runTest {
        inventory.whileReading = { navigation.storedOpen.value = false }
        val harness = harness()

        harness.dispatch(StoredIntent.Export)
        advanceUntilIdle()

        assertEquals(1, inventory.exports.size)
        assertEquals(emptyList(), files.requests)
        assertEquals(emptyList(), toaster.shown)
        assertEquals(content, harness.state)
    }

    /** S950: a platform that writes before its dialog asks the file, wanted only while the screen is on top. */
    @Test
    fun theFileIsWantedOnlyWhileTheScreenIsOnTop() = runTest {
        val harness = harness()
        harness.dispatch(StoredIntent.Export)
        advanceUntilIdle()
        val file = files.requests.single()

        assertEquals(true, file.isWanted())
        navigation.storedOpen.value = false
        assertEquals(false, file.isWanted())
    }

    /** MVI-11: a save that ends just as the screen is left is still told; nothing waits between the two. */
    @Test
    fun aSaveThatEndsAsTheScreenIsLeftIsStillTold() = runTest {
        val harness = harness()
        advanceUntilIdle()
        files.whileOpen = { launch { harness.cancel() } }

        harness.dispatch(StoredIntent.Export)
        advanceUntilIdle()

        assertEquals(listOf<Toast>(Toast.Info(StoredMessage.ExportSaved)), toaster.shown)
    }

    /** S950: leaving before the dialog ends the export there; none opens over another screen. */
    @Test
    fun leavingWhileReadingOpensNoDialog() = runTest {
        val read = CompletableDeferred<Unit>()
        inventory.whileReading = { read.await() }
        val harness = harness()
        harness.dispatch(StoredIntent.Export)
        advanceUntilIdle()

        harness.cancel()
        read.complete(Unit)
        advanceUntilIdle()

        assertEquals(emptyList(), files.requests)
        assertEquals(emptyList(), toaster.shown)
    }

    @Test
    fun backLeavesOnceForTapsInTheSameEvent() = runTest {
        val harness = harness()

        harness.dispatch(StoredIntent.Back)
        harness.dispatch(StoredIntent.Back)
        advanceUntilIdle()

        assertEquals(listOf<FakeSettingsNavigation.Call>(FakeSettingsNavigation.Call.LeaveStored), navigation.calls)
    }
}
