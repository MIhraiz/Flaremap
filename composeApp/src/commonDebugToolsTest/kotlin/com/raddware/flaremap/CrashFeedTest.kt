package com.raddware.flaremap

import com.raddware.flaremap.core.common.BuildInfo
import com.raddware.flaremap.core.logging.CrashReportBuilder
import com.raddware.flaremap.core.logging.LogControl
import com.raddware.flaremap.core.logging.LogTag
import com.raddware.flaremap.core.mvi.StoreFailure
import com.raddware.flaremap.core.testing.RecordingLogger
import org.koin.core.Koin
import org.koin.plugin.module.dsl.koinApplication
import kotlin.coroutines.cancellation.CancellationException
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertSame
import kotlin.test.assertTrue

private const val EMAIL = "jane.doe@example.org"
private const val NUMBER = "8675309"

/** The debug feed of ADR 0010, decision 3, with the app's real report builder; compiled only with the debug tools. */
class CrashFeedTest {
    private val koin: Koin = koinApplication<TestFlaremapKoinApplication>().koin
    private val logger = RecordingLogger()

    @AfterTest
    fun close() {
        koin.close()
    }

    @Test
    fun theGraphsSinkIsTheOneFeed() {
        val sink = koin.get<CrashSink>()

        assertIs<CrashFeed>(sink)
        assertSame(sink, koin.get<CrashFeed>())
    }

    /** The Store source end to end, and the feed's half of the crash hook's path (B3, SEC-01). */
    @Test
    fun aToldFailureIsKeptMaskedNewestFirst() {
        val feed = feed()
        storeFailureReporter(logger, feed)(StoreFailure.InProcessor(personalFailure("Mail")))
        feed.tell(personalFailure("Crash"))

        val records = feed.records.value

        assertEquals(2, records.size)
        records.forEach { record ->
            listOf(record.report.text(), record.toString()).forEach { text ->
                assertFalse(EMAIL in text || NUMBER in text, text)
                assertTrue("Weight <number> kg" in text, text)
            }
        }
        assertTrue("Crash <email> about <number>" in records[0].report.text())
        assertTrue("Mail <email> about <number>" in records[1].report.text())
    }

    @Test
    fun theFeedKeepsTheNewestTwentyAndDropsTheOldest() {
        val feed = feed()

        for (letter in 'a'..'u') feed.tell(IllegalStateException("failure $letter"))

        val messages = feed.records.value.map { it.report.exceptions.single().message }
        assertEquals(('u' downTo 'b').map { "failure $it" }, messages)
    }

    @Test
    fun aRepeatOfTheNewestIsCountedAndARepeatOfAnOlderOneIsAdded() {
        val feed = feed()
        val first = IllegalStateException("first")
        val second = IllegalStateException("second")

        feed.tell(first)
        feed.tell(second)
        feed.tell(second)
        feed.tell(first)

        val records = feed.records.value
        assertEquals(listOf("first", "second", "first"), records.map { it.report.exceptions.single().message })
        assertEquals(listOf(1, 2, 1), records.map { it.count })
    }

    @Test
    fun aReleaseBuildKeepsNothing() {
        val feed = feed(isDebug = false)

        feed.tell(IllegalStateException("crash"))

        assertEquals(emptyList(), feed.records.value)
    }

    /** The builder has no gate (ADR 0008), so a report is kept whatever the logging setting (b2). */
    @Test
    fun aFailureIsKeptWithLoggingOff() {
        koin.get<LogControl>().setEnabled(false)
        val feed = feed()

        feed.tell(IllegalStateException("crash"))

        assertEquals(1, feed.records.value.size)
    }

    /** The sink is a named last-resort boundary (owner, 2026-12-04; KT-08): it drops the record and logs no cause. */
    @Test
    fun aFailureWhoseReportCannotBeBuiltIsDroppedAndLoggedWithoutItsCause() {
        val feed = feed()

        feed.tell(HostileFailure(IllegalArgumentException("the message getter failed")))

        assertEquals(emptyList(), feed.records.value)
        val dropped = RecordingLogger.Entry(RecordingLogger.Level.Warn, LogTag.App, CrashFeedEvent.RecordDropped)
        assertEquals(listOf(dropped), logger.entries)
    }

    /** KT-04 (owner, 2026-12-04: "Let cancellation through"): a cancellation raised by the sink's own work. */
    @Test
    fun aCancellationRaisedWhileBuildingTheReportIsPassedOn() {
        val feed = feed()

        assertFailsWith<CancellationException> { feed.tell(HostileFailure(CancellationException("cancelled"))) }
        assertEquals(emptyList(), feed.records.value)
    }

    private fun feed(isDebug: Boolean = true): CrashFeed =
        CrashFeed(koin.get<CrashReportBuilder>(), FixedBuildInfo(isDebug), logger)

    private fun personalFailure(what: String): Throwable =
        IllegalStateException("$what $EMAIL about $NUMBER", IllegalArgumentException("Weight $NUMBER kg"))

    /** A throwable whose message cannot be read: building its report throws [failure]. */
    private class HostileFailure(private val failure: Throwable) : IllegalStateException() {
        override val message: String get() = throw failure
    }

    private class FixedBuildInfo(override val isDebug: Boolean) : BuildInfo {
        override val appVersion: String = "1.0.0"
        override val platform: String = "Test"
        override val buildNumber: String = "1"
        override val systemVersion: String = "Test 1"
    }
}
