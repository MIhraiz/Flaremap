package com.raddware.flaremap.core.designsystem

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.font.FontFamily
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

/** Display to `titleLarge`: the roles in the display family (section 4.1). */
private const val DISPLAY_ROLES = 7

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
            AppTheme(spec, ThemeChoice(darkTheme = false)) {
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
        // The theme gives the spec's roles the fonts it loaded: one display and one text family (section 4).
        val given = assertNotNull(typography).roles()
        // English unless a language is given (S170), whatever the device's language.
        val unloaded = AppFontFamilies(FontFamily.Default, FontFamily.Default)
        val expected = spec.typography.withFonts(unloaded, arabic = false).roles()
        assertEquals(expected.map { it.copy(fontFamily = null) }, given.map { it.copy(fontFamily = null) })
        val display = given.take(DISPLAY_ROLES).map { it.fontFamily }.toSet()
        val text = given.drop(DISPLAY_ROLES).map { it.fontFamily }.toSet()
        assertEquals(1, display.size)
        assertEquals(1, text.size)
        assertNotEquals(display, text)
        assertFalse(FontFamily.Default in display + text, "the bundled fonts, not the default family")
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

    private fun AppTypography.roles() = listOf(
        displayLarge, displayMedium, displaySmall, headlineLarge, headlineMedium, headlineSmall, titleLarge,
        titleMedium, titleSmall, bodyLarge, bodyMedium, bodySmall, labelLarge, labelMedium, labelSmall,
    )

    private class Seen(
        val colors: AppColors,
        val severity: SeverityColors,
        val sleep: SleepColors,
        val accents: IllnessAccents,
        val isDark: Boolean,
        val material: ColorScheme,
    )
}
