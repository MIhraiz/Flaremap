package com.raddware.flaremap.core.designsystem

import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

/** The type roles (`DESIGN_SYSTEM.md` section 4.1). Sizes are in sp, so they follow the font scale. */
@Immutable
public data class AppTypography(
    val displayLarge: TextStyle,
    val displayMedium: TextStyle,
    val displaySmall: TextStyle,
    val headlineLarge: TextStyle,
    val headlineMedium: TextStyle,
    val headlineSmall: TextStyle,
    val titleLarge: TextStyle,
    val titleMedium: TextStyle,
    val titleSmall: TextStyle,
    val bodyLarge: TextStyle,
    val bodyMedium: TextStyle,
    val bodySmall: TextStyle,
    val labelLarge: TextStyle,
    val labelMedium: TextStyle,
    val labelSmall: TextStyle,
)

internal fun AppTypography.toMaterial(): Typography = Typography(
    displayLarge = displayLarge,
    displayMedium = displayMedium,
    displaySmall = displaySmall,
    headlineLarge = headlineLarge,
    headlineMedium = headlineMedium,
    headlineSmall = headlineSmall,
    titleLarge = titleLarge,
    titleMedium = titleMedium,
    titleSmall = titleSmall,
    bodyLarge = bodyLarge,
    bodyMedium = bodyMedium,
    bodySmall = bodySmall,
    labelLarge = labelLarge,
    labelMedium = labelMedium,
    labelSmall = labelSmall,
)

/**
 * The families are set by [AppTheme], which loads the bundled fonts ([withFonts]); the spec holds the sizes only, so it
 * needs no composition.
 */
private val SpecFamily = FontFamily.Default

/** Tabular figures, so numbers that update or sit in a column keep their width (section 4.1). */
private const val TABULAR_FIGURES = "tnum"

/**
 * Starts from Material's style for the role, so its line-height settings stay, and sets the family, weight, size and
 * line height of section 4.1. Letter spacing is 0 on every role, as in the foundation design (owner, 2026-11-30).
 */
private fun TextStyle.role(weight: FontWeight, size: TextUnit, lineHeight: TextUnit): TextStyle = copy(
    fontFamily = SpecFamily,
    fontWeight = weight,
    fontSize = size,
    lineHeight = lineHeight,
    letterSpacing = 0.sp,
    fontFeatureSettings = TABULAR_FIGURES,
)

private val Base = Typography()

internal val DefaultTypography = AppTypography(
    displayLarge = Base.displayLarge.role(FontWeight.Bold, 56.sp, 60.sp),
    displayMedium = Base.displayMedium.role(FontWeight.Bold, 44.sp, 48.sp),
    displaySmall = Base.displaySmall.role(FontWeight.Bold, 40.sp, 44.sp),
    headlineLarge = Base.headlineLarge.role(FontWeight.Bold, 32.sp, 36.sp),
    headlineMedium = Base.headlineMedium.role(FontWeight.Bold, 28.sp, 32.sp),
    headlineSmall = Base.headlineSmall.role(FontWeight.Bold, 24.sp, 28.sp),
    titleLarge = Base.titleLarge.role(FontWeight.Bold, 22.sp, 28.sp),
    titleMedium = Base.titleMedium.role(FontWeight.SemiBold, 16.sp, 24.sp),
    titleSmall = Base.titleSmall.role(FontWeight.SemiBold, 14.sp, 20.sp),
    bodyLarge = Base.bodyLarge.role(FontWeight.Normal, 16.sp, 24.sp),
    bodyMedium = Base.bodyMedium.role(FontWeight.Normal, 14.sp, 20.sp),
    bodySmall = Base.bodySmall.role(FontWeight.Normal, 12.sp, 16.sp),
    labelLarge = Base.labelLarge.role(FontWeight.SemiBold, 14.sp, 20.sp),
    labelMedium = Base.labelMedium.role(FontWeight.Medium, 12.sp, 16.sp),
    labelSmall = Base.labelSmall.role(FontWeight.Medium, 11.sp, 16.sp),
)

/** The desktop type scale for Compact density: section 6.1's Desktop column, the same weights. */
internal val CompactTypography = AppTypography(
    displayLarge = Base.displayLarge.role(FontWeight.Bold, 44.sp, 48.sp),
    displayMedium = Base.displayMedium.role(FontWeight.Bold, 36.sp, 40.sp),
    displaySmall = Base.displaySmall.role(FontWeight.Bold, 32.sp, 36.sp),
    headlineLarge = Base.headlineLarge.role(FontWeight.Bold, 26.sp, 32.sp),
    headlineMedium = Base.headlineMedium.role(FontWeight.Bold, 24.sp, 28.sp),
    headlineSmall = Base.headlineSmall.role(FontWeight.Bold, 20.sp, 24.sp),
    titleLarge = Base.titleLarge.role(FontWeight.Bold, 18.sp, 24.sp),
    titleMedium = Base.titleMedium.role(FontWeight.SemiBold, 14.sp, 20.sp),
    titleSmall = Base.titleSmall.role(FontWeight.SemiBold, 13.sp, 18.sp),
    bodyLarge = Base.bodyLarge.role(FontWeight.Normal, 14.sp, 20.sp),
    bodyMedium = Base.bodyMedium.role(FontWeight.Normal, 13.sp, 18.sp),
    bodySmall = Base.bodySmall.role(FontWeight.Normal, 12.sp, 16.sp),
    labelLarge = Base.labelLarge.role(FontWeight.SemiBold, 13.sp, 18.sp),
    labelMedium = Base.labelMedium.role(FontWeight.Medium, 12.sp, 16.sp),
    labelSmall = Base.labelSmall.role(FontWeight.Medium, 11.sp, 16.sp),
)

/** Arabic lines are about 20% taller (section 4.2). */
private const val ARABIC_LINE_HEIGHT = 1.2f

/** No Arabic text is smaller than this (section 4.2); `labelSmall` is raised to it. */
private val ArabicMinimumSize = 12.sp

/**
 * These roles with [families]: display to `titleLarge` in the display family, the rest in the text family
 * (section 4.1). With [arabic], each line height grows by about 20%, rounded to a whole sp, and no size is below 12sp
 * (section 4.2).
 */
internal fun AppTypography.withFonts(families: AppFontFamilies, arabic: Boolean): AppTypography {
    fun TextStyle.set(family: FontFamily): TextStyle {
        val styled = copy(fontFamily = family)
        if (!arabic) return styled
        val size = if (fontSize < ArabicMinimumSize) ArabicMinimumSize else fontSize
        return styled.copy(fontSize = size, lineHeight = (lineHeight.value * ARABIC_LINE_HEIGHT).roundToInt().sp)
    }
    val display = families.display
    val text = families.text
    return AppTypography(
        displayLarge = displayLarge.set(display),
        displayMedium = displayMedium.set(display),
        displaySmall = displaySmall.set(display),
        headlineLarge = headlineLarge.set(display),
        headlineMedium = headlineMedium.set(display),
        headlineSmall = headlineSmall.set(display),
        titleLarge = titleLarge.set(display),
        titleMedium = titleMedium.set(text),
        titleSmall = titleSmall.set(text),
        bodyLarge = bodyLarge.set(text),
        bodyMedium = bodyMedium.set(text),
        bodySmall = bodySmall.set(text),
        labelLarge = labelLarge.set(text),
        labelMedium = labelMedium.set(text),
        labelSmall = labelSmall.set(text),
    )
}
