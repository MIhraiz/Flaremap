package com.raddware.flaremap.core.logging

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CrashIssueLinkTest {
    private val link = CrashIssueLink("owner/flaremap-reports")

    @Test
    fun theAddressOpensANewIssueWithTheTypeAsTitleAndTheReportTextAsBody() {
        val report = report(frames = listOf("a.b.Screen.save(Screen.kt:42)"))

        val url = link.issueUrl(report)

        val start = "https://github.com/owner/flaremap-reports/issues/new?title=Crash%3A%20IllegalStateException&body="
        assertTrue(url.startsWith(start), url)
        assertEquals(report.text(), decode(url.removePrefix(start)))
    }

    @Test
    fun theQueryHoldsOnlyUnreservedCharactersAndEscapes() {
        val url = link.issueUrl(report(frames = listOf("ä ö & = ? # / + % ل 😀")))

        val query = url.substringAfter('?')
        assertTrue(Regex("""title=[A-Za-z0-9\-_.~%]*&body=[A-Za-z0-9\-_.~%]*""").matches(query), query)
    }

    @Test
    fun aLongReportIsCutToTheLimitWithANote() {
        val report = report(frames = (1..2_000).map { "a.b.Deep.call(Deep.kt:$it)" })

        val url = link.issueUrl(report)
        val body = decode(url.substringAfter("&body="))

        assertTrue(url.length <= MAX_ISSUE_URL_LENGTH, "length ${url.length}")
        assertTrue(url.length > MAX_ISSUE_URL_LENGTH - "%F0%9F%98%80".length - 3, "length ${url.length}")
        assertTrue(body.endsWith(TRUNCATED_NOTE), body.takeLast(100))
        assertTrue(report.text().startsWith(body.removeSuffix(TRUNCATED_NOTE)))
    }

    @Test
    fun theCutNeverSplitsAMultiByteCharacterOrAnEscape() {
        val wide = "😀لä"
        (0 until 12).forEach { shift ->
            val report = report(frames = listOf("x".repeat(shift) + wide.repeat(1_500)))

            val url = link.issueUrl(report)
            val body = decode(url.substringAfter("&body="))

            assertTrue(url.length <= MAX_ISSUE_URL_LENGTH)
            assertFalse('�' in body, "shift $shift")
            assertTrue(report.text().startsWith(body.removeSuffix(TRUNCATED_NOTE)), "shift $shift")
        }
    }

    @Test
    fun aShortReportIsNotCut() {
        val body = decode(link.issueUrl(report(frames = emptyList())).substringAfter("&body="))

        assertFalse(body.endsWith(TRUNCATED_NOTE))
    }

    @Test
    fun theRepositoryMustBeOwnerSlashName() {
        listOf("", "owner", "owner/", "/name", "owner/name/extra", "owner name/x", "owner/na me", "-owner/x").forEach {
            assertFailsWith<IllegalArgumentException>(it) { CrashIssueLink(it) }
        }
    }

    private fun report(frames: List<String>) = CrashReport(
        FIXED_TIME,
        appVersion = "1.2.3",
        platform = "Desktop",
        exceptions = listOf(ExceptionRecord("java.lang.IllegalStateException", "failed", frames)),
    )

    /** Percent-decoding, strict: anything but an unreserved character or a `%XX` escape fails the test. */
    private fun decode(encoded: String): String {
        val bytes = mutableListOf<Byte>()
        var index = 0
        while (index < encoded.length) {
            val char = encoded[index]
            if (char == '%') {
                bytes += encoded.substring(index + 1, index + 3).toInt(radix = 16).toByte()
                index += 3
            } else {
                assertTrue(char.isLetterOrDigit() || char in "-_.~", "unescaped $char")
                bytes += char.code.toByte()
                index += 1
            }
        }
        return bytes.toByteArray().decodeToString()
    }
}
