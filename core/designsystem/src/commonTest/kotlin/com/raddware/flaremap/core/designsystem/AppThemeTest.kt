package com.raddware.flaremap.core.designsystem

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue

class AppThemeTest {
    @Test
    fun theDarkSwitchChoosesTheDarkPaletteForProjectAndMaterialTokens() = runComposeUiTest {
        val seen = mutableMapOf<Boolean, Seen>()
        setContent {
            for (dark in listOf(false, true)) {
                AppTheme(darkTheme = dark) {
                    seen[dark] = Seen(
                        AppTheme.colors,
                        AppTheme.severity,
                        AppTheme.sleep,
                        AppTheme.accents,
                        AppTheme.isDarkTheme,
                        MaterialTheme.colorScheme,
                    )
                }
            }
        }
        waitForIdle()

        for ((dark, palette) in mapOf(false to AppThemeSpec.light, true to AppThemeSpec.dark)) {
            val values = seen.getValue(dark)
            assertSame(palette.colors, values.colors)
            assertSame(palette.severity, values.severity)
            assertSame(palette.sleep, values.sleep)
            assertSame(palette.accents, values.accents)
            assertEquals(dark, values.isDark)
            assertEquals(palette.colors.surface, values.material.surface)
            assertEquals(palette.colors.primary, values.material.primary)
        }
    }

    @Test
    fun theGivenSpecIsTheOneProvided() = runComposeUiTest {
        val light = AppThemeSpec.light
        val spec = AppThemeSpec.copy(
            light = light.copy(colors = light.colors.copy(primary = light.colors.error)),
            spacing = AppThemeSpec.spacing.copy(cardPadding = AppThemeSpec.spacing.x6),
        )
        var colors: AppColors? = null
        var spacing: AppSpacing? = null
        var typography: AppTypography? = null
        var shapes: AppShapes? = null
        var materialPrimary: Color? = null
        setContent {
            AppTheme(spec = spec, darkTheme = false) {
                colors = AppTheme.colors
                spacing = AppTheme.spacing
                typography = AppTheme.typography
                shapes = AppTheme.shapes
                materialPrimary = MaterialTheme.colorScheme.primary
            }
        }
        waitForIdle()

        assertEquals(spec.light.colors, colors)
        assertEquals(spec.spacing, spacing)
        assertEquals(spec.typography, typography)
        assertEquals(spec.shapes, shapes)
        assertEquals(light.colors.error, materialPrimary)
    }

    @Test
    fun theThemeModeResolvesAgainstTheSystem() {
        assertFalse(ThemeMode.System.isDark(systemIsDark = false))
        assertTrue(ThemeMode.System.isDark(systemIsDark = true))
        assertFalse(ThemeMode.Light.isDark(systemIsDark = true))
        assertTrue(ThemeMode.Dark.isDark(systemIsDark = false))
    }

    private class Seen(
        val colors: AppColors,
        val severity: SeverityColors,
        val sleep: SleepColors,
        val accents: IllnessAccents,
        val isDark: Boolean,
        val material: ColorScheme,
    )
}
