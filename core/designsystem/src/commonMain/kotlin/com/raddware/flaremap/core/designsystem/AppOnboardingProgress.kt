package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp

/** Test tag on each progress mark. */
internal const val PROGRESS_MARK_TAG = "AppOnboardingProgress.mark"

/** Test tag on the visible count. */
internal const val PROGRESS_LABEL_TAG = "AppOnboardingProgress.label"

/** The height of a progress mark (`DESIGN_SYSTEM.md` section 11, onboarding progress). */
internal val ProgressMarkHeight = 8.dp

/**
 * Where onboarding is: the step shown, [currentIndex] counted from 0, of [stepCount] steps, with its count as [label],
 * such as "2 of 6", and the [spokenLabel] read in its place, such as "Step 2 of 6" (A11Y-03).
 */
@Immutable
public data class AppOnboardingStep(
    val currentIndex: Int,
    val stepCount: Int,
    val label: String,
    val spokenLabel: String,
)

/**
 * Back on an onboarding step: its spoken [label] and what it does, [onClick]. One value, as [AppModalClose] is, so the
 * frame's parameter list stays within detekt's limit (BUILD-04).
 */
@Immutable
public data class AppOnboardingBack(val label: String, val onClick: () -> Unit)

/**
 * The top of an onboarding step (`DESIGN_SYSTEM.md` section 11, onboarding progress; S916, S917, S919): a row with
 * Back at the start and the count in `labelLarge` at the end, and under it a mark per step. The marks are 8dp high
 * with 8dp between them and share the width they are given equally; the finished steps and the current one are
 * `primary`, the steps to come `outlineVariant`. The count says the step in words, so it is never shown by colour
 * alone (A11Y-04). [AppOnboardingStep.currentIndex] is kept inside the steps.
 *
 * [back] is [AppIconButton], with its icon in line with the content's edge. Without it, on the first step, the row
 * keeps its height, so the marks and what follows stay in place from step to step (S917). The
 * count is read once, as its spoken label; the marks are not read. They keep their size at Compact density and change
 * without motion; the step's own transition carries the motion (S139).
 *
 * Material 3 has no step or page indicator, so the marks are drawn from its shape and colour tokens (UI-17).
 */
@Composable
public fun AppOnboardingProgress(step: AppOnboardingStep, back: AppOnboardingBack?, modifier: Modifier = Modifier) {
    val spacing = AppTheme.spacing
    Column(modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = spacing.minTouchTarget),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (back != null) {
                // The icon, not the touch target, lines up with the content's edge.
                val overhang = (spacing.minTouchTarget - AppIconSize.Default.current) / 2
                AppIconButton(AppIcons.Back, back.label, back.onClick, Modifier.offset(x = -overhang))
            }
            Spacer(Modifier.weight(1f))
            AppText(
                text = step.label,
                modifier = Modifier
                    .testTag(PROGRESS_LABEL_TAG)
                    .clearAndSetSemantics { contentDescription = step.spokenLabel },
                style = AppTheme.typography.labelLarge,
                color = AppTheme.colors.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(spacing.x2))
        ProgressMarks(step)
    }
}

@Composable
private fun ProgressMarks(step: AppOnboardingStep) {
    val colors = AppTheme.colors
    val count = step.stepCount.coerceAtLeast(1)
    val current = step.currentIndex.coerceIn(0, count - 1)
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.x2),
    ) {
        repeat(count) { index ->
            Box(
                Modifier
                    .testTag(PROGRESS_MARK_TAG)
                    .weight(1f)
                    .height(ProgressMarkHeight)
                    .background(
                        color = if (index <= current) colors.primary else colors.outlineVariant,
                        shape = AppTheme.shapes.full,
                    ),
            )
        }
    }
}

/** The onboarding previews' step: the second of six. */
internal const val ONBOARDING_PREVIEW_INDEX = 1
internal const val ONBOARDING_PREVIEW_STEPS = 6

/** The second of six steps, with Back. */
@Preview
@Composable
private fun AppOnboardingProgressPreview(@PreviewParameter(PreviewConfigProvider::class) config: PreviewConfig) {
    AppPreview(config) {
        val strings = currentDesignSystemStrings()
        AppOnboardingProgress(
            step = AppOnboardingStep(
                currentIndex = ONBOARDING_PREVIEW_INDEX,
                stepCount = ONBOARDING_PREVIEW_STEPS,
                label = strings.sampleProgress,
                spokenLabel = strings.sampleProgressSpoken,
            ),
            back = AppOnboardingBack(strings.sampleBack, onClick = {}),
        )
    }
}
