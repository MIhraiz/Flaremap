package com.raddware.flaremap.core.designsystem

import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp
import kotlin.test.Test
import kotlin.test.assertEquals

private val Display = FontFamily.Serif
private val Text = FontFamily.Monospace
private val Families = AppFontFamilies(display = Display, text = Text)

/** `DESIGN_SYSTEM.md` sections 4.1 and 4.2: which family each role uses, tracking, tabular figures, Arabic lines. */
class TypographyFontsTest {
    private val spec = AppThemeSpec.typography

    @Test
    fun numbersAndTitlesUseTheDisplayFamilyAndTheRestTheTextFamily() {
        val families = spec.withFonts(Families, arabic = false).all().map { it.fontFamily }

        assertEquals(List(7) { Display } + List(8) { Text }, families)
    }

    @Test
    fun everyRoleHasNoLetterSpacingAndTabularFigures() {
        for (style in spec.all()) {
            assertEquals(0.sp, style.letterSpacing)
            assertEquals("tnum", style.fontFeatureSettings)
        }
    }

    @Test
    fun latinKeepsTheSpecsSizesAndLineHeights() {
        val latin = spec.withFonts(Families, arabic = false).all()

        assertEquals(spec.all().map { it.fontSize to it.lineHeight }, latin.map { it.fontSize to it.lineHeight })
    }

    @Test
    fun arabicLinesAreAboutAFifthTallerAndNoTextIsBelow12sp() {
        val arabic = spec.withFonts(Families, arabic = true).all()

        // The foundation design's Arabic type sheet, `labelSmall` raised to 12sp.
        assertEquals(
            listOf(72, 58, 53, 43, 38, 34, 34, 29, 24, 29, 24, 19, 24, 19, 19).map { it.sp },
            arabic.map { it.lineHeight },
        )
        assertEquals(spec.all().map { if (it.fontSize.value < 12f) 12.sp else it.fontSize }, arabic.map { it.fontSize })
    }

    private fun AppTypography.all() = listOf(
        displayLarge, displayMedium, displaySmall, headlineLarge, headlineMedium, headlineSmall, titleLarge,
        titleMedium, titleSmall, bodyLarge, bodyMedium, bodySmall, labelLarge, labelMedium, labelSmall,
    )
}
