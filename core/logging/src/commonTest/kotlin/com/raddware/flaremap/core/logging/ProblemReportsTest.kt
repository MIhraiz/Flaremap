package com.raddware.flaremap.core.logging

import com.raddware.flaremap.core.common.BuildInfo
import com.raddware.flaremap.core.logging.MessageMasker.EMAIL
import com.raddware.flaremap.core.logging.MessageMasker.NUMBER
import com.raddware.flaremap.core.logging.MessageMasker.PATH
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The reports of the logs screen and the start error (ADR 0008, amended 2026-12-22). */
class ProblemReportsTest {
    private val reports = MaskedProblemReports(TestBuildInfo, FixedClock)

    private val ownFrames = (1..10).map { "com.raddware.flaremap.Data.open$it(Data.kt:$it)" }
    private val failure = ReportFailure(
        type = "SQLiteException",
        message = """unable to open C:\Users\Sara Ann\flaremap.db for sara@example.com, code 14""",
        frames = listOf("org.example.Library.open(Library.kt:1)") + ownFrames,
    )

    @Test
    fun aFailureIsAllInTheBodyWithItsMessageMaskedAndEightFramesOfTheAppsOwnCode() {
        val report = reports.ofFailure("the app could not open its data", "not classified", failure)

        val expected = listOf(
            "Problem: the app could not open its data",
            "Cause: not classified",
            "Error: SQLiteException",
            "Message: unable to open $PATH for $EMAIL code $NUMBER",
            "App: Flaremap 1.2.3 (build 7)",
            "Platform: Windows 11 10.0",
            "Time: $FIXED_TIME",
            "Frames:",
        ) + ownFrames.take(MAX_OWN_FRAMES)
        assertEquals(expected.joinToString("\n"), report.body)
        assertEquals(REPORT_ADDRESS, report.to)
        assertEquals("Flaremap problem: the app could not open its data", report.subject)
        assertNull(report.attachment)
    }

    /** The body fits a `mailto:` link on Windows: the message is cut first, then the last frames are left out. */
    @Test
    fun aLongFailureIsCutToFitALink() {
        listOf("x", "ش", "😀", " ").forEach { unit ->
            val long = failure.copy(message = unit.repeat(MessageMasker.MAX_MESSAGE_LENGTH / unit.length))

            val body = reports.ofFailure("problem", "cause", long).body

            assertTrue(encodedLength(body) <= MAX_BODY_LENGTH, "${encodedLength(body)} for '$unit'")
            assertTrue("Message: ${unit.repeat(2)}" in body, body)
            assertTrue(body.endsWith("Frames:"), body)
            assertFalse(body.last().isHighSurrogate() || body.contains("\uFFFD"), body)
        }
    }

    /** The subject names the problem too, so long words in any script are cut until the two fit the link together. */
    @Test
    fun longArabicWordsAreCutUntilTheSubjectAndTheBodyFitALink() {
        val words = "تعذر فتح بيانات التطبيق. ".repeat(60)
        val long = failure.copy(message = "x".repeat(MessageMasker.MAX_MESSAGE_LENGTH))

        val report = reports.ofFailure(words, words, long)

        val length = encodedLength(report.subject) + encodedLength(report.body)
        assertTrue(length <= MAX_BODY_LENGTH, "$length")
        assertTrue(report.subject.startsWith("Flaremap problem: تعذر فتح"), report.subject)
        assertTrue(report.body.startsWith("Problem: تعذر فتح"), report.body)
        assertTrue("\nCause: تعذر فتح" in report.body, report.body)
        assertTrue("\nMessage: xx" in report.body, report.body)
        assertFalse(report.subject.last().isHighSurrogate(), report.subject)
    }

    @Test
    fun aShortFailureKeepsItsEightFrames() {
        val body = reports.ofFailure("problem", "cause", failure.copy(message = "short")).body

        assertTrue(encodedLength(body) <= MAX_BODY_LENGTH, "${encodedLength(body)}")
        assertTrue(body.endsWith(ownFrames[MAX_OWN_FRAMES - 1]), body)
    }

    /** Percent-encoding as a `mailto:` link does it, counted from the UTF-8 bytes, independently of the builder. */
    private fun encodedLength(text: String): Int = text.encodeToByteArray().sumOf { byte ->
        val char = byte.toInt().toChar()
        if (byte >= 0 && (char.isLetterOrDigit() || char in "-_.~")) 1 else 3
    }

    @Test
    fun aDesktopBuildWithoutABuildNumberSaysNone() {
        val desktop = object : BuildInfo by TestBuildInfo {
            override val buildNumber: String = ""
        }

        val body = MaskedProblemReports(desktop, FixedClock).ofLog("", crash = null).body

        assertTrue("App: Flaremap 1.2.3\n" in body, body)
        assertFalse("build" in body, body)
    }

    @Test
    fun theLogsReportHasTheFactsInItsBodyAndTheLogAndTheCrashAttached() {
        val crash = TestReportBuilder.reportOf(IllegalStateException("""Mail sara@example.com at /home/sara/x.db"""))
        val log = "2026-12-22 INFO Started\n2026-12-22 WARN Lost C:\\Users\\Sara Ann\\x.db (Access is denied)"

        val report = reports.ofLog(log, crash)

        val facts = "App: Flaremap 1.2.3 (build 7)\nPlatform: Windows 11 10.0\nTime: $FIXED_TIME"
        assertEquals("Flaremap problem report\n$facts\nThe log is attached: $REPORT_FILE_NAME", report.body)
        assertEquals(REPORT_FILE_NAME, report.attachment?.name)
        val text = checkNotNull(report.attachment).text
        val expectedCrash = "Time: $FIXED_TIME\nApp version: 1.2.3" +
            "\nError: ${IllegalStateException::class.qualifiedName}" +
            "\nMessage: Mail $EMAIL at $PATH" +
            "\n    at com.raddware.flaremap.IllegalStateException.first(IllegalStateException.kt:12)" +
            "\n    at com.raddware.flaremap.IllegalStateException.second(IllegalStateException.kt:345)"
        assertTrue(text.startsWith("Flaremap report\n$facts\n\nLast crash\n$expectedCrash"), text)
        val expectedLog = "\n\nLog\n2026-12-22 INFO Started\n2026-12-22 WARN Lost $PATH (Access is denied)"
        assertTrue(text.endsWith(expectedLog), text)
    }

    @Test
    fun withoutACrashOrALogTheAttachmentSaysSo() {
        val text = checkNotNull(reports.ofLog("", crash = null).attachment).text

        assertTrue(text.endsWith("\n\nLast crash\nNone\n\nLog\nThe log is empty."), text)
    }
}
