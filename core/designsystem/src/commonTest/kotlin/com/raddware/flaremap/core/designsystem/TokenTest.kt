package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.test.Test
import kotlin.test.assertEquals

/** The size tokens are those of `DESIGN_SYSTEM.md` sections 4 to 6. */
class TokenTest {
    @Test
    fun theTypeScaleIsTheDesignSystemsSizeLineHeightAndWeight() {
        val type = AppThemeSpec.typography
        val scale = listOf(
            type.displayLarge, type.displayMedium, type.displaySmall, type.headlineLarge, type.headlineMedium,
            type.headlineSmall, type.titleLarge, type.titleMedium, type.titleSmall, type.bodyLarge, type.bodyMedium,
            type.bodySmall, type.labelLarge, type.labelMedium, type.labelSmall,
        ).map { Triple(it.fontSize, it.lineHeight, it.fontWeight) }

        val bold = FontWeight.Bold
        val semiBold = FontWeight.SemiBold
        val medium = FontWeight.Medium
        val normal = FontWeight.Normal
        assertEquals(
            listOf(
                Triple(56.sp, 60.sp, bold), Triple(44.sp, 48.sp, bold), Triple(40.sp, 44.sp, bold),
                Triple(32.sp, 36.sp, bold), Triple(28.sp, 32.sp, bold), Triple(24.sp, 28.sp, bold),
                Triple(22.sp, 28.sp, bold), Triple(16.sp, 24.sp, semiBold), Triple(14.sp, 20.sp, semiBold),
                Triple(16.sp, 24.sp, normal), Triple(14.sp, 20.sp, normal), Triple(12.sp, 16.sp, normal),
                Triple(14.sp, 20.sp, semiBold), Triple(12.sp, 16.sp, medium), Triple(11.sp, 16.sp, medium),
            ),
            scale,
        )
    }

    @Test
    fun theCompactTypeScaleIsSection61sDesktopColumnWithTheSameWeights() {
        val type = AppThemeSpec.compactTypography
        val scale = listOf(
            type.displayLarge, type.displayMedium, type.displaySmall, type.headlineLarge, type.headlineMedium,
            type.headlineSmall, type.titleLarge, type.titleMedium, type.titleSmall, type.bodyLarge, type.bodyMedium,
            type.bodySmall, type.labelLarge, type.labelMedium, type.labelSmall,
        ).map { Triple(it.fontSize, it.lineHeight, it.fontWeight) }

        val bold = FontWeight.Bold
        val semiBold = FontWeight.SemiBold
        val medium = FontWeight.Medium
        val normal = FontWeight.Normal
        assertEquals(
            listOf(
                Triple(44.sp, 48.sp, bold), Triple(36.sp, 40.sp, bold), Triple(32.sp, 36.sp, bold),
                Triple(26.sp, 32.sp, bold), Triple(24.sp, 28.sp, bold), Triple(20.sp, 24.sp, bold),
                Triple(18.sp, 24.sp, bold), Triple(14.sp, 20.sp, semiBold), Triple(13.sp, 18.sp, semiBold),
                Triple(14.sp, 20.sp, normal), Triple(13.sp, 18.sp, normal), Triple(12.sp, 16.sp, normal),
                Triple(13.sp, 18.sp, semiBold), Triple(12.sp, 16.sp, medium), Triple(11.sp, 16.sp, medium),
            ),
            scale,
        )
    }

    @Test
    fun theCornersAreTheDesignSystemsRadii() {
        val shapes = AppThemeSpec.shapes

        assertEquals(
            listOf(8.dp, 12.dp, 16.dp, 20.dp, 28.dp, 32.dp).map(::RoundedCornerShape),
            with(shapes) { listOf(small, medium, large, largeIncreased, extraLarge, extraLargeIncreased) },
        )
        assertEquals(RoundedCornerShape(percent = 50), shapes.full)
    }

    @Test
    fun theSpacingStepsAreTheDesignSystemsSteps() {
        val spacing = AppThemeSpec.spacing
        val steps = with(spacing) { listOf(x1, x1Half, x2, x3, x4, x5, x6, x8, x12) }

        assertEquals(listOf(4.dp, 6.dp, 8.dp, 12.dp, 16.dp, 20.dp, 24.dp, 32.dp, 48.dp), steps)
        // Every step is on the 2dp grid (section 6).
        assertEquals(emptyList(), steps.filter { it.value % 2 != 0f })
        assertEquals(16.dp, spacing.cardPadding)
        assertEquals(48.dp, spacing.minTouchTarget)
        assertEquals(320.dp, spacing.listPaneWidth)
        assertEquals(16.dp, spacing.paneGap)
    }

    @Test
    fun compactSpacingKeepsTheStepsAndHasSection61sCardPaddingAndTarget() {
        val default = AppThemeSpec.spacing
        val compact = AppThemeSpec.compactSpacing

        assertEquals(default.copy(cardPadding = 12.dp, minTouchTarget = 40.dp), compact)
    }
}
