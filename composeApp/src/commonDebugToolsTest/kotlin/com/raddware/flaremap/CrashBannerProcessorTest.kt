package com.raddware.flaremap

import com.raddware.flaremap.core.common.BuildInfo
import com.raddware.flaremap.core.logging.CrashReport
import com.raddware.flaremap.core.logging.CrashReportBuilder
import com.raddware.flaremap.core.logging.ExceptionRecord
import com.raddware.flaremap.core.mvi.Reducer
import com.raddware.flaremap.core.mvi.StoreLogic
import com.raddware.flaremap.core.testing.RecordingLogger
import com.raddware.flaremap.core.testing.StoreHarness
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

/** The banner's Processor, Reducer and policy on a real Store (StoreHarness), over a real feed (ADR 0010; B2). */
class CrashBannerProcessorTest {
    private val feed = CrashFeed(TypeOnlyReports, DebugBuild, RecordingLogger())

    /** Every `RecordsChanged` the Store reduces, in order, so a second subscription to the feed shows. */
    private val recordsChanged = mutableListOf<List<CrashFeedRecord>>()

    private val countingReducer = Reducer<CrashBannerState, CrashBannerPartial> { state, partial ->
        if (partial is CrashBannerPartial.RecordsChanged) recordsChanged += partial.records
        CrashBannerReducer.reduce(state, partial)
    }

    private fun TestScope.harness() = StoreHarness(
        this,
        CrashBannerState(),
        StoreLogic(CrashBannerProcessor(feed), countingReducer, ::crashBannerPolicy),
        startIntents = listOf<CrashBannerIntent>(CrashBannerIntent.ObserveRecords),
    )

    @OptIn(ExperimentalCoroutinesApi::class) // runCurrent
    @Test
    fun theStartIntentShowsWhatTheFeedHasAndEachLaterCrash() = runTest {
        feed.tell(IllegalStateException("first"))
        val harness = harness()
        runCurrent()
        assertEquals(1, harness.state.records.size)
        assertEquals(true, harness.state.isShown)

        harness.dispatch(CrashBannerIntent.Dismiss)
        runCurrent()
        assertEquals(false, harness.state.isShown)

        // A repeat of the newest crash keeps it hidden (owner, 2026-12-04: "A different crash only").
        feed.tell(IllegalStateException("first"))
        runCurrent()
        assertEquals(2, harness.state.records.single().count)
        assertEquals(false, harness.state.isShown)

        feed.tell(IllegalArgumentException("second"))
        runCurrent()
        assertEquals(feed.records.value, harness.state.records)
        assertEquals(true, harness.state.isShown)
    }

    @OptIn(ExperimentalCoroutinesApi::class) // runCurrent
    @Test
    fun aSecondStartIntentDoesNotDoubleTheRecords() = runTest {
        val harness = harness()
        harness.dispatch(CrashBannerIntent.ObserveRecords)
        runCurrent()

        feed.tell(IllegalStateException("first"))
        runCurrent()
        val afterFirst = feed.records.value
        feed.tell(IllegalArgumentException("second"))
        runCurrent()

        assertEquals(listOf(emptyList(), afterFirst, feed.records.value), recordsChanged)
        assertEquals(feed.records.value, harness.state.records)
    }

    @OptIn(ExperimentalCoroutinesApi::class) // runCurrent
    @Test
    fun theRecordOpensAndCloses() = runTest {
        feed.tell(IllegalStateException("first"))
        val harness = harness()
        runCurrent()

        harness.dispatch(CrashBannerIntent.OpenRecord)
        runCurrent()
        assertEquals(true, harness.state.isRecordOpen)

        harness.dispatch(CrashBannerIntent.CloseRecord)
        runCurrent()
        assertEquals(false, harness.state.isRecordOpen)
    }

    /** A report of the throwable's type only, so each type is its own record. */
    private object TypeOnlyReports : CrashReportBuilder {
        override fun reportOf(throwable: Throwable): CrashReport = CrashReport(
            Instant.fromEpochMilliseconds(0),
            "1.0.0",
            "Test",
            listOf(ExceptionRecord(throwable::class.simpleName.orEmpty(), message = null, frames = emptyList())),
        )
    }

    private object DebugBuild : BuildInfo {
        override val isDebug: Boolean = true
        override val appVersion: String = "1.0.0"
        override val platform: String = "Test"
        override val buildNumber: String = "1"
        override val systemVersion: String = "Test 1"
    }
}
