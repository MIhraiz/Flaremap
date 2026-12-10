package com.raddware.flaremap.core.data.flare

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FlareRulesTest {
    @Test
    fun `the threshold is 7 without a baseline`() {
        assertEquals(7.0, FlareRules.effectiveThreshold(setting = null, baselineMedian = null))
    }

    @Test
    fun `the threshold is the baseline plus 2`() {
        assertEquals(6.5, FlareRules.effectiveThreshold(setting = null, baselineMedian = 4.5))
    }

    @Test
    fun `the default threshold is capped at 10`() {
        assertEquals(10.0, FlareRules.effectiveThreshold(setting = null, baselineMedian = 9.0))
    }

    @Test
    fun `a threshold the person set wins over the baseline`() {
        assertEquals(3.0, FlareRules.effectiveThreshold(setting = 3.0, baselineMedian = 9.0))
    }

    @Test
    fun `calm days default to 3 and the person's own wins`() {
        assertEquals(3, FlareRules.effectiveCalmDays(null))
        assertEquals(6, FlareRules.effectiveCalmDays(6))
    }

    @Test
    fun `settings fit from 0 to 10 and 1 to 14 days and each is optional`() {
        assertTrue(FlareRules.settingsFit(FlareSettings()))
        assertTrue(FlareRules.settingsFit(FlareSettings(threshold = 0.0, calmDays = 1)))
        assertTrue(FlareRules.settingsFit(FlareSettings(threshold = 10.0, calmDays = 14)))
        assertFalse(FlareRules.settingsFit(FlareSettings(threshold = 10.5)))
        assertFalse(FlareRules.settingsFit(FlareSettings(threshold = -0.5)))
        assertFalse(FlareRules.settingsFit(FlareSettings(threshold = Double.NaN)))
        assertFalse(FlareRules.settingsFit(FlareSettings(calmDays = 0)))
        assertFalse(FlareRules.settingsFit(FlareSettings(calmDays = 15)))
    }

    @Test
    fun `a good day is below the baseline and there are none without one`() {
        assertTrue(FlareRules.isGoodDay(level = 2.0, baselineMedian = 3.0))
        assertFalse(FlareRules.isGoodDay(level = 3.0, baselineMedian = 3.0))
        assertFalse(FlareRules.isGoodDay(level = 0.0, baselineMedian = null))
    }

    @Test
    fun `day ranges overlap when they share a day and an open end has no end`() {
        assertTrue(FlareRules.overlap(1, 5, 5, 8))
        assertFalse(FlareRules.overlap(1, 4, 5, 8))
        assertTrue(FlareRules.overlap(10, null, 2, 12))
        assertFalse(FlareRules.overlap(10, null, 2, 9))
    }

    @Test
    fun `insight keys are 1 to 80 characters without blanks around`() {
        assertTrue(FlareRules.keyFits("top-suspect"))
        assertFalse(FlareRules.keyFits(""))
        assertFalse(FlareRules.keyFits(" a"))
        assertFalse(FlareRules.keyFits("a".repeat(81)))
        assertTrue(FlareRules.keyFits("a".repeat(80)))
    }
}
