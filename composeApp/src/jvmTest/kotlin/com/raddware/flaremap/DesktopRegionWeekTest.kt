package com.raddware.flaremap

import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The desktop reader of the region's first day of the week (ADR 0012, section 3; KMP-02). */
class DesktopRegionWeekTest {
    private val before = Locale.getDefault()

    @AfterTest
    fun restore() {
        Locale.setDefault(before)
    }

    @Test
    fun itFollowsTheDefaultLocalesRegionCountingSundayAsOne() {
        Locale.setDefault(Locale.US)
        assertEquals(1, DesktopRegionWeek().firstDay())

        Locale.setDefault(Locale.GERMANY)
        assertEquals(2, DesktopRegionWeek().firstDay())
    }
}
