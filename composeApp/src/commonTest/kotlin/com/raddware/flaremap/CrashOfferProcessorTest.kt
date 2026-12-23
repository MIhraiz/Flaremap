package com.raddware.flaremap

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.logging.CrashReport
import com.raddware.flaremap.core.logging.CrashReports
import com.raddware.flaremap.core.mvi.StoreLogic
import com.raddware.flaremap.core.testing.StoreHarness
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

/** The crash offer's Processor, Reducer and policy on a real Store (ADR 0008; follow-ups design F2, Q6, S540). */
@OptIn(ExperimentalCoroutinesApi::class) // runCurrent
class CrashOfferProcessorTest {
    private val record = CrashReport(Instant.fromEpochSeconds(0), "1.2.3", "Desktop", emptyList())
    private val crashes = OfferedCrashReports(record)
    private val reportsOpened = mutableListOf<Unit>()
    private val messages = mutableListOf<ShellMessage>()

    private fun TestScope.harness() = StoreHarness(
        this,
        CrashOfferState(),
        StoreLogic(
            CrashOfferProcessor(crashes, openReport = { reportsOpened += Unit }, messages = { messages += it }),
            CrashOfferReducer,
            ::crashOfferPolicy,
        ),
        startIntents = listOf<CrashOfferIntent>(CrashOfferIntent.Check),
    )

    @Test
    fun aKeptRecordIsOfferedAndNoneOrAnUnreadableOneIsNot() = runTest {
        assertEquals(true, harness().also { runCurrent() }.state.isOffered)

        crashes.record = null
        assertEquals(false, harness().also { runCurrent() }.state.isOffered)

        crashes.record = record
        crashes.failure = AppError.Invalid
        assertEquals(false, harness().also { runCurrent() }.state.isOffered)
        assertEquals(3, crashes.asked)
    }

    @Test
    fun dismissDeletesTheRecordAndEndsTheOffer() = runTest {
        val harness = harness()
        runCurrent()

        harness.dispatch(CrashOfferIntent.Dismiss)
        runCurrent()

        assertEquals(false, harness.state.isOffered)
        assertEquals(1, crashes.dismissals)
        assertEquals(emptyList(), messages)
        assertEquals(emptyList(), reportsOpened)
    }

    @Test
    fun aRecordThatWasNotDeletedIsToldAsAnError() = runTest {
        crashes.dismissFailure = AppError.Storage
        val harness = harness()
        runCurrent()

        harness.dispatch(CrashOfferIntent.Dismiss)
        runCurrent()

        assertEquals(false, harness.state.isOffered)
        assertEquals(listOf(ShellMessage.CrashRecordNotDeleted), messages)
    }

    @Test
    fun viewReportOpensTheReportAndKeepsTheRecord() = runTest {
        val harness = harness()
        runCurrent()

        harness.dispatch(CrashOfferIntent.ViewReport)
        runCurrent()

        assertEquals(false, harness.state.isOffered)
        assertEquals(1, reportsOpened.size)
        assertEquals(0, crashes.dismissals)
    }

    @Test
    fun closeKeepsTheRecordForTheNextStart() = runTest {
        val harness = harness()
        runCurrent()

        harness.dispatch(CrashOfferIntent.Close)
        runCurrent()

        assertEquals(false, harness.state.isOffered)
        assertEquals(0, crashes.dismissals)
        assertEquals(emptyList(), reportsOpened)
    }

    /** Two answers in the same event: the first one counts, and the record is deleted at most once. */
    @Test
    fun theOfferIsAnsweredOnce() = runTest {
        val harness = harness()
        runCurrent()

        harness.dispatch(CrashOfferIntent.Dismiss)
        harness.dispatch(CrashOfferIntent.ViewReport)
        harness.dispatch(CrashOfferIntent.Dismiss)
        runCurrent()

        assertEquals(1, crashes.dismissals)
        assertEquals(emptyList(), reportsOpened)
    }
}

/** A kept [record], or [failure] when it cannot be read; [dismissFailure] when it cannot be deleted. */
private class OfferedCrashReports(var record: CrashReport?) : CrashReports {
    var failure: AppError? = null
    var dismissFailure: AppError? = null
    var asked = 0
        private set
    var dismissals = 0
        private set

    override suspend fun pending(): Outcome<CrashReport?> {
        asked++
        return failure?.let { Outcome.Failure(it) } ?: Outcome.Success(record)
    }

    override suspend fun dismiss(): Outcome<Unit> {
        dismissals++
        return dismissFailure?.let { Outcome.Failure(it) } ?: Outcome.Success(Unit)
    }
}
