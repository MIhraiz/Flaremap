package com.raddware.flaremap

import com.raddware.flaremap.core.data.opening.DataState
import com.raddware.flaremap.core.data.opening.FailureDetail
import com.raddware.flaremap.core.data.opening.StorageCause
import com.raddware.flaremap.core.platform.MailDraft
import com.raddware.flaremap.core.platform.MailResult
import com.raddware.flaremap.core.testing.FakeDataOpening
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.milliseconds

/** "Report a problem" on the start error: its Processor, Reducer and policy on a real Store (ADR 0008, ADR 0015). */
@OptIn(ExperimentalCoroutinesApi::class) // runCurrent, advanceTimeBy
internal class StartErrorReportTest : StartErrorFixture() {
    /** Fixed English words for each cause, and for an error that no exception told of. */
    @Test
    fun theReportNamesTheCauseAndTheFailure() {
        val words = mapOf(
            StorageCause.Damaged to "damaged data file",
            StorageCause.NewerVersion to "data from a newer version of the app",
            StorageCause.NoSpace to "no free space",
            StorageCause.InUse to "in use by another program",
            StorageCause.LibraryNotLoaded to "SQLite did not load",
            StorageCause.ResetPending to "a delete that did not finish",
            StorageCause.NotKnown to "not classified",
        )
        for (cause in StorageCause.entries) {
            val told = assertNotNull(of(DataState.Refused(cause, FailureDetail("SomeException", "a message"))))
            assertEquals("the app could not open its data", told.subject)
            assertEquals("${words[cause]}, SomeException, a message, []", told.body)

            assertEquals("${words[cause]}, no exception, null, []", of(DataState.Refused(cause, detail = null))?.body)
        }
        assertNull(of(DataState.NotTried))
        assertNull(of(opened))
    }

    private fun of(state: DataState) = StartErrorReports(FakeDataOpening(state), PlainReports(), mail).ofNow()

    /** The report is of what is refused when it is asked for; it needs no unlock, and what is sent is what is shown. */
    @Test
    fun theEmailIsTheOneThatIsShown() = runTest {
        val refused = DataState.Refused(StorageCause.InUse, FailureDetail("Busy", "locked"))
        val harness = harness(FakeDataOpening(refused))
        send(harness, StartErrorIntent.OpenReport)
        val email = assertNotNull(harness.state.report).email
        assertEquals("in use by another program, Busy, locked, []", email.body)

        send(harness, StartErrorIntent.OpenEmail)
        assertEquals(listOf(MailDraft(email.to, email.subject, email.body, attachment = null)), mail.drafts)
        assertEquals(StartErrorState(StorageCause.InUse), harness.state)
        assertEquals(emptyList(), unlock.deviceReasons)
        assertEquals(0, mail.clears)
    }

    /** Each answer of the email app: gone, given up, or one the user is told of. */
    @Test
    fun eachMailAnswerHasItsOwnEnd() = runTest {
        val harness = harness(FakeDataOpening(notKnown))
        val rows = listOf(
            MailResult.Opened to null,
            MailResult.Sent to null,
            MailResult.Cancelled to false,
            MailResult.NoMailApp to true,
            MailResult.NotSaved to true,
        )
        for ((answer, hasNoMailApp) in rows) {
            mail.nextAnswer = answer
            send(harness, StartErrorIntent.OpenReport, StartErrorIntent.OpenEmail)
            assertEquals(hasNoMailApp, harness.state.report?.hasNoMailApp, "$answer")

            send(harness, StartErrorIntent.CloseReport)
            assertEquals(StartErrorState(StorageCause.NotKnown), harness.state, "$answer")
        }
    }

    /** MVI-10: whatever breaks, the message can still be copied. */
    @Test
    fun anEmailAppThatBreaksIsOneThatDidNotOpen() = runTest {
        val harness = harness(FakeDataOpening(notKnown), failFast = false)
        mail.whileOpening = { error("the email app broke") }
        send(harness, StartErrorIntent.OpenReport, StartErrorIntent.OpenEmail)

        assertEquals(true, harness.state.report?.hasNoMailApp)
        assertEquals(1, harness.failures.size)
    }

    @Test
    fun twoPressesOpenOneEmailAndAClosedSheetOpensNone() = runTest {
        val opening = CompletableDeferred<Unit>()
        mail.whileOpening = { opening.await() }
        val harness = harness(FakeDataOpening(notKnown))
        send(harness, StartErrorIntent.OpenEmail)
        assertEquals(0, mail.drafts.size)

        send(harness, StartErrorIntent.OpenReport, StartErrorIntent.OpenEmail, StartErrorIntent.OpenEmail)
        opening.complete(Unit)
        runCurrent()
        assertEquals(1, mail.drafts.size)
        assertNull(harness.state.report)
    }

    /** The button says how the copy went for two seconds, counted from the last press. */
    @Test
    fun copySaysHowItWentForAMoment() = runTest {
        val harness = harness(FakeDataOpening(notKnown))
        val almost = REPORT_COPY_SHOWN - 1.milliseconds
        send(harness, StartErrorIntent.OpenReport, StartErrorIntent.ReportCopied(isCopied = false))
        assertEquals(ReportCopy.Failed, harness.state.report?.copy)

        advanceTimeBy(almost)
        send(harness, StartErrorIntent.ReportCopied(isCopied = true))
        assertEquals(ReportCopy.Copied, harness.state.report?.copy)
        advanceTimeBy(almost)
        runCurrent()
        assertEquals(ReportCopy.Copied, harness.state.report?.copy)

        advanceTimeBy(1.milliseconds)
        runCurrent()
        assertEquals(ReportCopy.Ready, harness.state.report?.copy)
    }

    /** Owner, answer 5: the sheet closes when the data opens. Another cause meanwhile leaves it as it is (S1187). */
    @Test
    fun theSheetStaysForAnotherCauseAndClosesWhenTheDataOpens() = runTest {
        val harness = harness(FakeDataOpening(notKnown, inUse, opened))
        send(harness, StartErrorIntent.OpenReport)
        val report = harness.state.report

        advanceTimeBy(SETTING_READ_PAUSE)
        runCurrent()
        assertEquals(StartErrorState(StorageCause.InUse, report = report), harness.state)

        advanceTimeBy(SETTING_READ_PAUSE)
        runCurrent()
        assertEquals(StartErrorState(), harness.state)
    }
}
