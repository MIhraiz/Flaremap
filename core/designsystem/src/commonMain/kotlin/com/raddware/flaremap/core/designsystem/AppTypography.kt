package com.raddware.flaremap.core.designsystem

import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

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

// No font files yet (D11): both families are the default family until Bricolage Grotesque (numbers and
// titles) and Inter (everything else) are plugged in here.
private val DisplayFamily = FontFamily.Default
private val TextFamily = FontFamily.Default

/**
 * Starts from Material's style for the role, so its letter spacing and line-height settings stay, and
 * sets the family, weight, size and line height of section 4.1.
 */
private fun TextStyle.role(family: FontFamily, weight: FontWeight, size: TextUnit, lineHeight: TextUnit): TextStyle =
    copy(fontFamily = family, fontWeight = weight, fontSize = size, lineHeight = lineHeight)

private val Base = Typography()

internal val DefaultTypography = AppTypography(
    displayLarge = Base.displayLarge.role(DisplayFamily, FontWeight.Bold, 56.sp, 60.sp),
    displayMedium = Base.displayMedium.role(DisplayFamily, FontWeight.Bold, 44.sp, 48.sp),
    displaySmall = Base.displaySmall.role(DisplayFamily, FontWeight.Bold, 40.sp, 44.sp),
    headlineLarge = Base.headlineLarge.role(DisplayFamily, FontWeight.Bold, 32.sp, 36.sp),
    headlineMedium = Base.headlineMedium.role(DisplayFamily, FontWeight.Bold, 28.sp, 32.sp),
    headlineSmall = Base.headlineSmall.role(DisplayFamily, FontWeight.Bold, 24.sp, 28.sp),
    titleLarge = Base.titleLarge.role(DisplayFamily, FontWeight.Bold, 22.sp, 28.sp),
    titleMedium = Base.titleMedium.role(TextFamily, FontWeight.SemiBold, 16.sp, 24.sp),
    titleSmall = Base.titleSmall.role(TextFamily, FontWeight.SemiBold, 14.sp, 20.sp),
    bodyLarge = Base.bodyLarge.role(TextFamily, FontWeight.Normal, 16.sp, 24.sp),
    bodyMedium = Base.bodyMedium.role(TextFamily, FontWeight.Normal, 14.sp, 20.sp),
    bodySmall = Base.bodySmall.role(TextFamily, FontWeight.Normal, 12.sp, 16.sp),
    labelLarge = Base.labelLarge.role(TextFamily, FontWeight.SemiBold, 14.sp, 20.sp),
    labelMedium = Base.labelMedium.role(TextFamily, FontWeight.Medium, 12.sp, 16.sp),
    labelSmall = Base.labelSmall.role(TextFamily, FontWeight.Medium, 11.sp, 16.sp),
)
