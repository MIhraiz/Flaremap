package com.raddware.flaremap.core.data.trackers

import com.raddware.flaremap.core.data.UnitKey
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

class TrackerRulesTest {
    private val now = Instant.parse("2026-12-06T12:00:00Z")
    private val water = TrackerDefinition(TrackerKey.Water, InputStyle.Counter, UnitKey.Glasses)

    private fun details(time: Instant = now, zone: String = "UTC", amount: Int = 1, key: String = "water") =
        TrackerEntryDetails(key, time, zone, amount)

    @Test
    fun eachStyleHasItsOwnRange() {
        assertTrue((1..5).all { TrackerRules.isValidAmount(InputStyle.ShapeScale, it) })
        assertFalse(TrackerRules.isValidAmount(InputStyle.ShapeScale, 0))
        assertFalse(TrackerRules.isValidAmount(InputStyle.ShapeScale, 6))
        assertTrue(TrackerRules.isValidAmount(InputStyle.Counter, 100))
        assertFalse(TrackerRules.isValidAmount(InputStyle.Counter, 101))
        assertFalse(TrackerRules.isValidAmount(InputStyle.Counter, 0))
        assertTrue(TrackerRules.isValidAmount(InputStyle.Duration, 1_440))
        assertFalse(TrackerRules.isValidAmount(InputStyle.Duration, 1_441))
        assertTrue(TrackerRules.isValidAmount(InputStyle.Toggle, 1))
        assertFalse(TrackerRules.isValidAmount(InputStyle.Toggle, 2))
    }

    @Test
    fun theDayIsTheLocalDayInTheZone() {
        val late = Instant.parse("2026-12-06T23:30:00Z")

        assertEquals(20_793L, TrackerRules.validate(details(time = late), water, late))
        assertEquals(20_794L, TrackerRules.validate(details(time = late, zone = "Asia/Amman"), water, late))
    }

    @Test
    fun anEditMayKeepAnOldDayButNeverMoveToOneOutsideTheWindow() {
        val old = now - 40.days
        val oldDay = TrackerRules.validate(details(time = old), water, now - 40.days)
        assertTrue(oldDay != null)

        assertNull(TrackerRules.validate(details(time = old), water, now))
        assertEquals(oldDay, TrackerRules.validate(details(time = old, amount = 4), water, now, previousDay = oldDay))
        assertNull(TrackerRules.validate(details(time = old + 1.days), water, now, previousDay = oldDay))
        assertTrue(TrackerRules.validate(details(time = now), water, now, previousDay = oldDay) != null)
        assertNull(TrackerRules.validate(details(amount = 0, time = old), water, now, previousDay = oldDay))
    }

    @Test
    fun theWindowIsTodayBackThirtyDaysAndTheKeyMustMatch() {
        assertTrue(TrackerRules.validate(details(time = now - 30.days), water, now) != null)
        assertNull(TrackerRules.validate(details(time = now - 31.days), water, now))
        assertNull(TrackerRules.validate(details(zone = "Nowhere/Land"), water, now))
        assertNull(TrackerRules.validate(details(key = "other"), water, now))
        assertNull(TrackerRules.validate(details(), null, now))
        assertNull(TrackerRules.validate(details(amount = 0), water, now))
    }
}
