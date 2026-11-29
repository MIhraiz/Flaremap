package com.raddware.flaremap.core.designsystem

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class SeverityTest {
    @Test
    fun eachValueHasTheBandOfTheDesignSystem() {
        val bands = (SEVERITY_MIN..SEVERITY_MAX).associateWith(::severityBand)

        assertEquals(
            mapOf(0 to 0, 1 to 1, 2 to 1, 3 to 2, 4 to 2, 5 to 3, 6 to 3, 7 to 4, 8 to 4, 9 to 5, 10 to 5),
            bands,
        )
    }

    @Test
    fun aValueOutsideTheScaleHasNoBand() {
        assertFailsWith<IllegalArgumentException> { severityBand(-1) }
        assertFailsWith<IllegalArgumentException> { severityBand(11) }
    }

    @Test
    fun eachValueHasItsOwnFillInBothThemes() {
        for (palette in listOf(AppThemeSpec.light, AppThemeSpec.dark)) {
            val fills = (SEVERITY_MIN..SEVERITY_MAX).map(palette.severity::fill)
            assertEquals(fills.size, fills.toSet().size)
        }
    }

    @Test
    fun aValueOutsideTheScaleHasNoColour() {
        assertFailsWith<IllegalArgumentException> { AppThemeSpec.light.severity.fill(11) }
        assertFailsWith<IllegalArgumentException> { AppThemeSpec.dark.severity.onFill(-1) }
    }

    @Test
    fun severityColoursNeedOneColourPerValue() {
        val colors = AppThemeSpec.light.severity

        assertFailsWith<IllegalArgumentException> { colors.copy(fills = colors.fills.drop(1)) }
        assertFailsWith<IllegalArgumentException> { colors.copy(onFills = colors.onFills + colors.stroke) }
    }

    @Test
    fun sleepColoursHaveOneFillPerQuality() {
        val sleep = AppThemeSpec.light.sleep

        assertEquals(sleep.fills.first(), sleep.fill(SLEEP_QUALITY_MIN))
        assertEquals(sleep.fills.last(), sleep.fill(SLEEP_QUALITY_MAX))
        assertFailsWith<IllegalArgumentException> { sleep.fill(0) }
        assertFailsWith<IllegalArgumentException> { sleep.copy(fills = sleep.fills.drop(1)) }
    }
}
