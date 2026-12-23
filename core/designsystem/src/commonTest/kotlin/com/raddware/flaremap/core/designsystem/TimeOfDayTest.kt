package com.raddware.flaremap.core.designsystem

import com.raddware.flaremap.core.localization.AppLanguage
import kotlin.test.Test
import kotlin.test.assertEquals

/** Midnight, a morning minute under ten, the last before noon, noon, an evening and the day's last minute. */
private val MINUTES = listOf(0, 8 * 60 + 5, 11 * 60 + 59, 12 * 60, 20 * 60, 23 * 60 + 59)

class TimeOfDayTest {
    private fun shown(is24Hour: Boolean, language: AppLanguage) = MINUTES.map { timeOfDay(it, is24Hour, language) }

    @Test
    fun theTwelveHourClockNamesTheDaysHalfInTheAppsLanguage() {
        assertEquals(
            listOf("12:00 AM", "8:05 AM", "11:59 AM", "12:00 PM", "8:00 PM", "11:59 PM"),
            shown(is24Hour = false, AppLanguage.English),
        )
        assertEquals(
            listOf("12:00 ص", "8:05 ص", "11:59 ص", "12:00 م", "8:00 م", "11:59 م"),
            shown(is24Hour = false, AppLanguage.Arabic),
        )
    }

    @Test
    fun theTwentyFourHourClockIsTheSameInBothLanguages() {
        val expected = listOf("00:00", "08:05", "11:59", "12:00", "20:00", "23:59")

        assertEquals(expected, shown(is24Hour = true, AppLanguage.English))
        assertEquals(expected, shown(is24Hour = true, AppLanguage.Arabic))
    }

    @Test
    fun aMinuteOutsideOneDayIsTheTimeItFallsOn() {
        assertEquals("00:01", timeOfDay(24 * 60 + 1, is24Hour = true, AppLanguage.English))
        assertEquals("23:59", timeOfDay(-1, is24Hour = true, AppLanguage.English))
    }
}
