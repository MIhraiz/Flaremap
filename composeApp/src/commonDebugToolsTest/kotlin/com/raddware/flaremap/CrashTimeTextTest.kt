package com.raddware.flaremap

import kotlinx.datetime.FixedOffsetTimeZone
import kotlinx.datetime.TimeZone
import kotlinx.datetime.UtcOffset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

/** The crash record's time: English months, Western digits in every locale (owner, 2026-12-05). */
class CrashTimeTextTest {
    @Test
    fun theTimeReadsAsTheFramesDrawIt() {
        assertEquals("3 Dec 2026, 00:12:05", crashTimeText(Instant.parse("2026-12-03T00:12:05Z"), TimeZone.UTC))
    }

    @Test
    fun theTimeIsInTheGivenZone() {
        val amman = FixedOffsetTimeZone(UtcOffset(hours = 3))

        assertEquals("2 Jan 2027, 01:02:03", crashTimeText(Instant.parse("2027-01-01T22:02:03Z"), amman))
    }
}
