package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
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
        assertEquals(56.dp, spacing.modalActionHeight)
        assertEquals(16.dp, spacing.paneGap)
    }

    @Test
    fun defaultRoleTokensAreTheValuesTheScreensUsedBeforeTheyHadRoles() {
        val spacing = AppThemeSpec.spacing

        assertEquals(16.dp, spacing.paneInset)
        assertEquals(8.dp, spacing.textGap)
        assertEquals(8.dp, spacing.contentTopGap)
        assertEquals(8.dp, spacing.blockGap)
        assertEquals(4.dp, spacing.rowGap)
        assertEquals(24.dp, spacing.sectionPadding)
        assertEquals(16.dp, spacing.sectionGap)
        assertEquals(ByWindowSize(compact = 16.dp, medium = 24.dp, expanded = 32.dp), spacing.screenMargin)
        assertEquals(ByWindowSize(compact = 8.dp, medium = 12.dp, expanded = 16.dp), spacing.cardGap)
    }

    @Test
    fun compactSpacingKeepsEveryStepAndTakesSection61sAndTheFramesRoleValues() {
        val default = AppThemeSpec.spacing
        val compact = AppThemeSpec.compactSpacing

        // A step is a size, not a role: it keeps its value (owner, S16).
        val steps: (AppSpacing) -> List<Dp> = { with(it) { listOf(x1, x1Half, x2, x3, x4, x5, x6, x8, x12) } }
        assertEquals(steps(default), steps(compact))
        assertEquals(12.dp, compact.cardPadding)
        assertEquals(40.dp, compact.minTouchTarget)
        // HANDOFF-21.md 3.3 and DS 6.1: margin 12 / 16 / 24, card gap 8 / 8 / 12, list pane 280, gap 12.
        assertEquals(ByWindowSize(compact = 12.dp, medium = 16.dp, expanded = 24.dp), compact.screenMargin)
        assertEquals(ByWindowSize(compact = 8.dp, medium = 8.dp, expanded = 12.dp), compact.cardGap)
        assertEquals(280.dp, compact.listPaneWidth)
        assertEquals(40.dp, compact.modalActionHeight)
        assertEquals(12.dp, compact.paneGap)
        // HANDOFF-21.md 3.2 and the frame: content 12 inside its pane, name to text 6, card 4 under the bar.
        assertEquals(12.dp, compact.paneInset)
        assertEquals(6.dp, compact.textGap)
        assertEquals(4.dp, compact.contentTopGap)
        assertEquals(8.dp, compact.blockGap)
        // Rows stay 4 apart (HANDOFF-21.md 3.1); no frame draws another section padding or gap.
        assertEquals(4.dp, compact.rowGap)
        assertEquals(24.dp, compact.sectionPadding)
        assertEquals(16.dp, compact.sectionGap)
    }
}
