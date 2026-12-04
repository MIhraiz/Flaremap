package com.raddware.flaremap

import com.raddware.flaremap.core.logging.CrashReport
import com.raddware.flaremap.core.logging.ExceptionRecord
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant

private const val EMAIL = "jane.doe@example.org"
private const val NUMBER = "8675309"

/**
 * What "Copy" puts on the clipboard (B3; plan step 33): every record of this run, newest first, each as its masked
 * `CrashReport.text()`, apart by a `---` line, with "Repeated N times" after a record that repeated (main session's
 * calls, 2026-12-05, ADR 0010).
 */
class CrashCopyTextTest {
    private val first = record("first", millis = 1)
    private val second = record("second", millis = 2)

    @Test
    fun oneRecordIsItsReportsText() {
        assertEquals(first.report.text(), crashCopyText(listOf(first)))
    }

    @Test
    fun recordsKeepTheFeedsNewestFirstOrderWithADividerBetween() {
        val text = crashCopyText(listOf(second, first))

        assertEquals(second.report.text() + "\n\n---\n\n" + first.report.text(), text)
    }

    @Test
    fun aRepeatedRecordSaysHowOftenAndASingleOneSaysNothing() {
        val text = crashCopyText(listOf(second.copy(count = 3), first))

        assertEquals(second.report.text() + "\nRepeated 3 times\n\n---\n\n" + first.report.text(), text)
    }

    @Test
    fun noRecordsCopyNothing() {
        assertEquals("", crashCopyText(emptyList()))
    }

    /** SEC-01: a message that reached a report unmasked is masked in the copy, which reads only `text()`. */
    @Test
    fun theCopyHoldsNoEmailOrNumber() {
        val personal = CrashFeedRecord(
            CrashReport(
                Instant.fromEpochMilliseconds(0),
                "1.0.0",
                "Test",
                listOf(ExceptionRecord("a.Crash", "Mail $EMAIL about $NUMBER", frames = listOf("a.B.c(B.kt:1)"))),
            ),
        )

        val text = crashCopyText(listOf(personal, first))

        assertFalse(EMAIL in text || NUMBER in text, text)
        assertTrue("Mail <email> about <number>" in text, text)
    }

    private fun record(message: String, millis: Long): CrashFeedRecord {
        val exceptions = listOf(ExceptionRecord("a.B", message, frames = listOf("a.B.c(B.kt:1)")))
        return CrashFeedRecord(CrashReport(Instant.fromEpochMilliseconds(millis), "1.0.0", "Test", exceptions))
    }
}
