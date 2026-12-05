package com.raddware.flaremap.core.logging

import com.raddware.flaremap.core.logging.MessageMasker.EMAIL
import com.raddware.flaremap.core.logging.MessageMasker.NUMBER
import kotlin.test.Test
import kotlin.test.assertEquals

class CrashReportTest {
    @Test
    fun theTextHasTheHeaderThenEachExceptionWithItsFrames() {
        val report = CrashReport(
            FIXED_TIME,
            appVersion = "1.2.3",
            platform = "Android",
            exceptions = listOf(
                ExceptionRecord("a.First", "failed", listOf("a.First.run(First.kt:10)")),
                ExceptionRecord("b.Second", message = null, frames = listOf("b.Second.go(Second.kt:20)")),
            ),
        )

        val expected = """
            Flaremap crash report
            Time: 2026-11-28T10:00:00Z
            App version: 1.2.3
            Platform: Android

            exception a.First: failed
                at a.First.run(First.kt:10)
            caused by b.Second
                at b.Second.go(Second.kt:20)
        """.trimIndent()
        assertEquals(expected, report.text())
    }

    @Test
    fun messagesAreMaskedAgainButFramesAndTheVersionAreNot() {
        val report = CrashReport(
            FIXED_TIME,
            appVersion = "1.2.3",
            platform = "iOS",
            exceptions = listOf(
                ExceptionRecord("a.First", "jane@example.com owes 12", listOf("a.First.run(First.kt:10)")),
            ),
        )

        val text = report.text()

        assertEquals("exception a.First: $EMAIL owes $NUMBER", text.lines()[5])
        assertEquals("    at a.First.run(First.kt:10)", text.lines()[6])
        assertEquals("App version: 1.2.3", text.lines()[2])
    }

    @Test
    fun theTraceIsEachExceptionWithItsFramesWithoutTheHeader() {
        val report = CrashReport(
            FIXED_TIME,
            appVersion = "1.2.3",
            platform = "Desktop",
            exceptions = listOf(
                ExceptionRecord("a.First", "failed", listOf("a.First.run(First.kt:10)")),
                ExceptionRecord("b.Second", message = null, frames = listOf("b.Second.go(Second.kt:20)")),
            ),
        )

        val expected = """
            exception a.First: failed
                at a.First.run(First.kt:10)
            caused by b.Second
                at b.Second.go(Second.kt:20)
        """.trimIndent()
        assertEquals(expected, report.traceText())
    }

    @Test
    fun theTraceMasksMessagesAgainButNotFrames() {
        val report = CrashReport(
            FIXED_TIME,
            appVersion = "1.2.3",
            platform = "iOS",
            exceptions = listOf(
                ExceptionRecord("a.First", "jane@example.com owes 12", listOf("a.First.run(First.kt:10)")),
                ExceptionRecord("b.Second", "call 5551234", frames = emptyList()),
            ),
        )

        val lines = report.traceText().lines()

        assertEquals("exception a.First: $EMAIL owes $NUMBER", lines[0])
        assertEquals("    at a.First.run(First.kt:10)", lines[1])
        assertEquals("caused by b.Second: call $NUMBER", lines[2])
    }

    @Test
    fun aReportWithNoExceptionsHasAnEmptyTrace() {
        val report = CrashReport(FIXED_TIME, appVersion = "1.2.3", platform = "Android", exceptions = emptyList())

        assertEquals("", report.traceText())
    }
}
