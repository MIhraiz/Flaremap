package com.raddware.flaremap.core.testing

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class TestClockTest {
    @Test
    fun theClockStandsStillUntilMoved() {
        val clock = TestClock(Instant.fromEpochMilliseconds(500))

        assertEquals(Instant.fromEpochMilliseconds(500), clock.now())
        assertEquals(Instant.fromEpochMilliseconds(500), clock.now())

        clock.advanceBy(1.minutes)
        assertEquals(Instant.fromEpochMilliseconds(60_500), clock.now())
    }
}
