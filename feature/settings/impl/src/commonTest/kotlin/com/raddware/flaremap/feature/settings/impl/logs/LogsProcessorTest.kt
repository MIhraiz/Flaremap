package com.raddware.flaremap.feature.settings.impl.logs

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.data.SettingKey
import com.raddware.flaremap.core.logging.CrashReport
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.core.mvi.StoreLogic
import com.raddware.flaremap.core.platform.MailDraft
import com.raddware.flaremap.core.platform.MailFile
import com.raddware.flaremap.core.platform.MailResult
import com.raddware.flaremap.core.testing.FakeReportMail
import com.raddware.flaremap.core.testing.FakeSettingsStore
import com.raddware.flaremap.core.testing.StoreHarness
import com.raddware.flaremap.core.toast.Toast
import com.raddware.flaremap.core.toast.ToastEnd
import com.raddware.flaremap.feature.settings.impl.FakeSettingsNavigation
import com.raddware.flaremap.feature.settings.impl.NoticeEntry
import com.raddware.flaremap.feature.settings.impl.RecordingToaster
import com.raddware.flaremap.feature.settings.impl.SettingDidNotChange
import com.raddware.flaremap.feature.settings.impl.SettingsToasts
import com.raddware.flaremap.feature.settings.impl.choice.SettingChange
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

private typealias LogsHarness = StoreHarness<LogsState, LogsIntent, LogsPartial, Nothing>

/** The Processor, Reducer and policy of Logs and reports on a real Store, with the fakes. */
class LogsProcessorTest {
    private val settings = FakeSettingsStore()
    private val archive = FakeLogArchive()
    private val crashes = FakeCrashReports()
    private var mail = FakeReportMail()
    private val navigation = FakeSettingsNavigation()
    private val toaster = RecordingToaster()
    private val toasts = SettingsToasts<LogsIntent>(toaster)
    private val content = LogsState(canShare = true, phase = ScreenPhase.Content())
    private val report = reportOf(archive.log)

    private fun TestScope.harness(): LogsHarness {
        val records = logRecords(archive, crashes, mail, RecordingToaster())
        val harness = StoreHarness(
            this,
            LogsState(records.canShare),
            StoreLogic(LogsProcessor(records, settings, navigation, toasts), LogsReducer, ::logsPolicy),
            startIntents = listOf<LogsIntent>(LogsIntent.Load),
        )
        advanceUntilIdle()
        return harness
    }

    private fun TestScope.send(harness: LogsHarness, intent: LogsIntent) {
        harness.dispatch(intent)
        advanceUntilIdle()
    }

    private fun TestScope.preview(): LogsHarness = harness().also { send(it, LogsIntent.OpenReport) }

    @Test
    fun theStoredSettingShowsAndFollowsItsChanges() = runTest {
        val harness = harness()
        assertEquals(content, harness.state)

        settings.put(SettingKey.LoggingEnabled, "false")
        advanceUntilIdle()

        assertEquals(content.copy(logOn = false), harness.state)
    }

    @Test
    fun aFailedReadAndAnUnknownTextAreTheScreensOwnErrorAndRetryLoadsAgain() = runTest {
        settings.readFailure = AppError.Storage
        val harness = harness()
        val failed = ScreenPhase.Error(LogsFailure.DidNotLoad)
        assertEquals(failed, harness.state.phase)

        settings.readFailure = null
        send(harness, LogsIntent.Retry)
        assertEquals(content, harness.state)

        settings.put(SettingKey.LoggingEnabled, "nope")
        send(harness, LogsIntent.Load)
        // Shown already, so it is the refresh notice (MVI-02).
        assertEquals(listOf(NoticeEntry<LogsNotice>(0, LogsNotice.RefreshFailed)), harness.state.notices)

        val fresh = harness()
        assertEquals(failed, fresh.state.phase)
    }

    @Test
    fun theSwitchWritesTheStoredText() = runTest {
        val harness = harness()

        send(harness, LogsIntent.SetLogging(on = false))
        send(harness, LogsIntent.SetLogging(on = true))

        assertEquals(
            listOf<Pair<SettingKey, String?>>(
                SettingKey.LoggingEnabled to "false",
                SettingKey.LoggingEnabled to "true",
            ),
            settings.writes,
        )
        assertEquals(content, harness.state)
    }

    /** S520: the switch keeps the choice while the toast is open, then shows the stored value. */
    @Test
    fun aFailedSaveKeepsTheChoiceUntilItsToastEnds() = runTest {
        val harness = harness()
        settings.writeFailure = AppError.Storage

        send(harness, LogsIntent.SetLogging(on = false))
        assertEquals(false, harness.state.shownLogOn)
        assertEquals(true, harness.state.logOn)
        val expected = SettingDidNotChange(SettingChange.Logging(on = false))
        assertEquals(expected, (toaster.shown.single() as Toast.Error).message)

        toaster.end(ToastEnd.Dismissed)
        advanceUntilIdle()
        assertEquals(content, harness.state)
    }

    @Test
    fun tryAgainAfterAFailedSaveSavesTheSamePosition() = runTest {
        val harness = harness()
        settings.writeFailure = AppError.Storage
        send(harness, LogsIntent.SetLogging(on = false))

        settings.writeFailure = null
        toaster.end(ToastEnd.Acted)
        checkNotNull(toaster.action()).onAction()
        send(harness, toasts.retries.first())

        assertEquals("false", settings.valueOf(SettingKey.LoggingEnabled))
        assertEquals(content.copy(logOn = false), harness.state)
    }

    @Test
    fun deletingAsksThenClearsTheLogAndTheReportFileAndSaysSo() = runTest {
        val harness = harness()
        send(harness, LogsIntent.AskDelete)
        assertEquals(content.copy(deleteAsked = true), harness.state)
        send(harness, LogsIntent.DismissDelete)
        assertEquals(content, harness.state)
        assertEquals(0, archive.clears)

        send(harness, LogsIntent.AskDelete)
        send(harness, LogsIntent.ConfirmDelete)

        assertEquals(1, archive.clears)
        assertEquals(1, mail.clears)
        assertEquals(0, crashes.dismissals)
        assertEquals(content, harness.state)
        assertEquals(listOf<Toast>(Toast.Info(LogsMessage.LogDeleted)), toaster.shown)
    }

    @Test
    fun aFailedDeleteSaysSoAndTryAgainDeletes() = runTest {
        archive.clearFailure = AppError.Storage
        val harness = harness()
        send(harness, LogsIntent.ConfirmDelete)
        assertEquals(LogsMessage.LogNotDeleted, (toaster.shown.single() as Toast.Error).message)

        archive.clearFailure = null
        checkNotNull(toaster.action()).onAction()
        send(harness, toasts.retries.first())

        assertEquals(2, archive.clears)
        assertEquals(Toast.Info(LogsMessage.LogDeleted), toaster.shown.last())
    }

    @Test
    fun thePreviewIsLoadingThenTheReportWithThePendingCrash() = runTest {
        val read = CompletableDeferred<Unit>()
        archive.whileReading = { read.await() }
        val crash = CrashReport(Instant.fromEpochSeconds(0), "9.9", "Test", emptyList())
        crashes.crash = crash
        val harness = preview()
        assertEquals(LogPreview.Loading, harness.state.preview)

        read.complete(Unit)
        advanceUntilIdle()

        assertEquals(LogPreview.Ready(reportOf(archive.log, crash), withCrash = true), harness.state.preview)
    }

    /** What the preview shows is what is sent: the log is read once (ADR 0008). */
    @Test
    fun theReportIsSentAsBuiltThoughTheLogChangedSince() = runTest {
        val harness = preview()
        archive.log = ""
        crashes.crash = CrashReport(Instant.fromEpochSeconds(0), "9.9", "Test", emptyList())

        send(harness, LogsIntent.OpenEmail)

        val file = MailFile("report.txt", checkNotNull(report.attachment).text)
        assertEquals(listOf(MailDraft(report.to, report.subject, report.body, file)), mail.drafts)
        assertEquals(1, archive.reads)
        assertNull(harness.state.preview)
    }

    @Test
    fun closingWhileReadingLeavesThePreviewClosed() = runTest {
        val read = CompletableDeferred<Unit>()
        archive.whileReading = { read.await() }
        val harness = preview()

        send(harness, LogsIntent.CloseReport)
        read.complete(Unit)
        advanceUntilIdle()

        assertNull(harness.state.preview)
    }

    @Test
    fun anEmptyLogWithNoCrashIsEmptyAndACrashAloneIsAReport() = runTest {
        archive.log = ""
        val harness = preview()
        assertEquals(LogPreview.Empty, harness.state.preview)

        val crash = CrashReport(Instant.fromEpochSeconds(0), "9.9", "Test", emptyList())
        crashes.crash = crash
        send(harness, LogsIntent.OpenReport)

        assertEquals(LogPreview.Ready(reportOf("", crash), withCrash = true), harness.state.preview)
    }

    @Test
    fun aCrashThatCannotBeReadCountsAsNone() = runTest {
        crashes.failure = AppError.Invalid
        assertEquals(LogPreview.Ready(report), preview().state.preview)
    }

    @Test
    fun anUnreadableLogSaysSoAndTryAgainReads() = runTest {
        archive.readFailure = AppError.Storage
        val harness = preview()
        assertEquals(LogPreview.Unreadable, harness.state.preview)

        archive.readFailure = null
        send(harness, LogsIntent.OpenReport)

        assertEquals(LogPreview.Ready(report), harness.state.preview)
    }

    @Test
    fun eachMailResultClosesStaysOrSaysWhy() = runTest {
        val expected = listOf(
            MailResult.Opened to null,
            MailResult.Cancelled to LogPreview.Ready(report),
            MailResult.NotSaved to LogPreview.Ready(report, ReportBanner.NotSaved(sharing = false)),
            MailResult.NoMailApp to LogPreview.Ready(report, ReportBanner.NoMailApp),
        )
        for ((result, shown) in expected) {
            mail.nextAnswer = result
            val harness = preview()

            send(harness, LogsIntent.OpenEmail)

            assertEquals(shown, harness.state.preview, "$result")
        }
    }

    @Test
    fun sharingSendsTheAttachmentAndKeepsThePreview() = runTest {
        val file = MailFile("report.txt", checkNotNull(report.attachment).text)
        val harness = preview()
        mail.nextAnswer = MailResult.NoMailApp
        send(harness, LogsIntent.OpenEmail)
        val banner = LogPreview.Ready(report, ReportBanner.NoMailApp)

        for ((result, shown) in listOf(
            MailResult.Opened to banner,
            MailResult.Cancelled to banner,
            MailResult.NotSaved to LogPreview.Ready(report, ReportBanner.NotSaved(sharing = true)),
        )) {
            mail.nextAnswer = result
            send(harness, LogsIntent.ShareReport)
            assertEquals(shown, harness.state.preview, "$result")
        }
        assertEquals(listOf(file, file, file), mail.shared)

        send(harness, LogsIntent.DismissBanner)
        assertEquals(LogPreview.Ready(report), harness.state.preview)
    }

    /**
     * The pending crash record goes once a report that holds it reaches a mail app, so it is not offered again at the
     * next start; a share and any other answer keep it, and its banner keeps it with the report (ADR 0008, S1062).
     */
    @Test
    fun theCrashRecordGoesOnceItsReportReachesAMailApp() = runTest {
        val crash = CrashReport(Instant.fromEpochSeconds(0), "9.9", "Test", emptyList())
        val withCrash = reportOf(archive.log, crash)
        for (result in listOf(MailResult.Cancelled, MailResult.NotSaved, MailResult.NoMailApp)) {
            crashes.crash = crash
            mail.nextAnswer = result
            val harness = preview()

            send(harness, LogsIntent.OpenEmail)

            assertEquals(0, crashes.dismissals, "$result")
            assertEquals(true, (harness.state.preview as LogPreview.Ready).withCrash, "$result")
        }

        mail.nextAnswer = MailResult.NoMailApp
        val harness = preview()
        send(harness, LogsIntent.OpenEmail)
        // A share never takes the record: Android's chooser does not say where the file went, and the iPhone's sheet
        // calls Copy, Save to Files and AirDrop sent too.
        for (result in listOf(MailResult.Cancelled, MailResult.Opened, MailResult.Sent)) {
            mail.nextAnswer = result
            send(harness, LogsIntent.ShareReport)
            assertEquals(0, crashes.dismissals, "$result")
        }
        assertEquals(LogPreview.Ready(withCrash, ReportBanner.NoMailApp, withCrash = true), harness.state.preview)

        mail.nextAnswer = MailResult.Opened
        send(harness, LogsIntent.OpenEmail)
        assertEquals(1, crashes.dismissals)
        assertNull(harness.state.preview)
    }

    /** On the iPhone the composer answers once it is closed: a draft sent or saved takes the record (S1062). */
    @Test
    fun anEmailSentOrSavedTakesTheRecordAndClosesThePreview() = runTest {
        crashes.crash = CrashReport(Instant.fromEpochSeconds(0), "9.9", "Test", emptyList())
        mail.nextAnswer = MailResult.Sent
        val harness = preview()

        send(harness, LogsIntent.OpenEmail)

        assertEquals(1, crashes.dismissals)
        assertNull(harness.state.preview)
    }

    @Test
    fun aReportWithoutTheCrashLeavesTheRecordAlone() = runTest {
        val harness = preview()
        crashes.crash = CrashReport(Instant.fromEpochSeconds(0), "9.9", "Test", emptyList())

        send(harness, LogsIntent.OpenEmail)

        assertEquals(0, crashes.dismissals)
    }

    @Test
    fun theCopyIsSaidAsItWent() = runTest {
        val harness = harness()

        send(harness, LogsIntent.AddressCopied(copied = true))
        send(harness, LogsIntent.AddressCopied(copied = false))

        assertEquals(
            listOf<Toast>(Toast.Info(LogsMessage.AddressCopied), Toast.Error(LogsMessage.CopyFailed)),
            toaster.shown,
        )
    }

    @Test
    fun backLeavesOnce() = runTest {
        val harness = harness()

        harness.dispatch(LogsIntent.Back)
        harness.dispatch(LogsIntent.Back)
        advanceUntilIdle()

        assertEquals(listOf<FakeSettingsNavigation.Call>(FakeSettingsNavigation.Call.LeaveLogs), navigation.calls)
    }

    @Test
    fun theDesktopHasNoShare() = runTest {
        mail = FakeReportMail(canShare = false)

        assertEquals(false, harness().state.canShare)
    }

    /** A dismissed notice goes; the refresh notice goes with "Try again". */
    @Test
    fun aNoticeGoesWhenDismissed() = runTest {
        val harness = harness()
        settings.readFailure = AppError.Storage
        send(harness, LogsIntent.Load)

        send(harness, LogsIntent.DismissNotice(0))

        assertEquals(emptyList(), harness.state.notices)
    }
}
