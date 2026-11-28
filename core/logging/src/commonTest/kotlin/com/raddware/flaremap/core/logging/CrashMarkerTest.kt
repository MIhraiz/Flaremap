package com.raddware.flaremap.core.logging

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CrashMarkerTest {
    private val report = CrashReport(
        FIXED_TIME,
        appVersion = "1.2.3",
        platform = "Android",
        exceptions = listOf(
            ExceptionRecord("a.First", "line one\nline two\r\\n stays \\", listOf("a.First.run(First.kt:1)", "x\ny")),
            ExceptionRecord("b.Second", message = null, frames = emptyList()),
            ExceptionRecord("c.Third", message = "", frames = listOf("c.Third.go(Third.kt:3)")),
        ),
    )

    @Test
    fun aReportRoundTripsWithLineBreaksAndBackslashes() {
        assertEquals(report, CrashMarker.parse(CrashMarker.format(report)))
    }

    @Test
    fun eachValueStaysOnItsOwnLine() {
        val lines = CrashMarker.format(report).lines().filter { it.isNotEmpty() }

        assertEquals(
            listOf("time", "appVersion", "platform") +
                listOf("exception", "message", "frame", "frame") +
                listOf("exception") +
                listOf("exception", "message", "frame"),
            lines.drop(1).map { it.substringBefore(' ') },
        )
    }

    @Test
    fun anEmptyAppVersionRoundTrips() {
        val empty = report.copy(appVersion = "")

        assertEquals(empty, CrashMarker.parse(CrashMarker.format(empty)))
    }

    @Test
    fun anythingElseIsNotAMarker() {
        val valid = CrashMarker.format(report)
        val invalid = listOf(
            "",
            "flaremap-crash-record 2\n" + valid.substringAfter('\n'),
            valid.replace("time ${FIXED_TIME.toEpochMilliseconds()}", "time soon"),
            valid.replace("platform Android\n", ""),
            valid.replace("appVersion 1.2.3\n", "") + "appVersion 1.2.3\n",
            valid.substringBefore("exception "),
            valid.replace("exception a.First\n", ""),
            valid + "message second message\n",
            valid + "colour red\n",
            valid.replace("message line one", "message line \\t one"),
            valid.replace("platform Android", "platform Android\\"),
        )

        invalid.forEach { assertNull(CrashMarker.parse(it), "parsed: $it") }
    }
}
