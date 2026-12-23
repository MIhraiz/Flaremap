package com.raddware.flaremap.core.designsystem

import com.raddware.flaremap.core.localization.AppLanguage
import kotlin.test.Test
import kotlin.test.assertEquals

/** The dates the date picker names (S1230), in both languages. */
class CivilDateTest {
    @Test
    fun aDayIsItsYearMonthDayAndWeekday() {
        assertEquals(CivilDate(1970, 1, 1, weekday = 4), civilDate(0))
        assertEquals(CivilDate(1969, 12, 31, weekday = 3), civilDate(-1))
        assertEquals(CivilDate(2000, 2, 29, weekday = 2), civilDate(11_016))
        assertEquals(CivilDate(2020, 1, 1, weekday = 3), civilDate(18_262))
        assertEquals(CivilDate(2020, 11, 28, weekday = 6), civilDate(18_594))
        // 2100 has no leap day.
        assertEquals(CivilDate(2100, 3, 1, weekday = 1), civilDate(47_541))
    }

    @Test
    fun theNamesAreTheLanguagesOwnWithWesternDigits() {
        val english = designSystemStrings(AppLanguage.English).dateTime
        val arabic = designSystemStrings(AppLanguage.Arabic).dateTime

        assertEquals("November 2020", english.monthAndYear(11, 2020))
        assertEquals("نوفمبر 2020", arabic.monthAndYear(11, 2020))
        assertEquals("Saturday, 28 November 2020", english.wholeDay(6, 28, 11, 2020))
        assertEquals("السبت، 28 نوفمبر 2020", arabic.wholeDay(6, 28, 11, 2020))
        assertEquals("28 Nov 2020, \u206820:05\u2069", english.dayAndTime(28, 11, 2020, "20:05"))
        assertEquals("28 نوفمبر، \u206820:05\u2069", arabic.dayAndTime(28, 11, year = null, "20:05"))
    }
}
