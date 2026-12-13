package com.raddware.flaremap.feature.illnesses.impl.list

import com.raddware.flaremap.core.testing.FakeTimeZoneSource
import com.raddware.flaremap.core.testing.TestClock
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** The device's day: read at once, then looked at every minute, told again only when it changes (owner, 2026-12-13). */
class LocalTodayTest {
    private val clock = TestClock(Instant.parse("2026-12-12T23:58:30Z"))
    private val zones = FakeTimeZoneSource("UTC")
    private val today = DeviceLocalToday(clock, zones)

    @Test
    fun theDayIsToldAtOnceThenAgainOnlyAfterMidnight() = runTest {
        val days = mutableListOf<Long?>()
        backgroundScope.launch { today.days().collect { days += it } }
        runCurrent()
        assertEquals(listOf<Long?>(DEC_12), days)

        clock.advanceBy(1.minutes)
        advanceTimeBy(CheckEvery)
        runCurrent()
        assertEquals(listOf<Long?>(DEC_12), days, "Still the 12th: nothing new")

        clock.advanceBy(1.minutes)
        advanceTimeBy(CheckEvery)
        runCurrent()
        assertEquals(listOf<Long?>(DEC_12, DEC_13), days)
    }

    @Test
    fun aZoneWhereItIsAnotherDayIsToldAtTheNextLook() = runTest {
        val days = mutableListOf<Long?>()
        backgroundScope.launch { today.days().collect { days += it } }
        runCurrent()

        zones.zone = "Asia/Amman"
        advanceTimeBy(CheckEvery)
        runCurrent()

        assertEquals(listOf<Long?>(DEC_12, DEC_13), days)
    }

    @Test
    fun aZoneThatDoesNotExistIsNoDay() = runTest {
        zones.zone = "Nowhere/Never"
        val days = mutableListOf<Long?>()
        backgroundScope.launch { today.days().collect { days += it } }
        runCurrent()

        assertEquals(listOf<Long?>(null), days)
    }

    private companion object {
        const val DEC_12 = 20_799L
        const val DEC_13 = 20_800L
    }
}
