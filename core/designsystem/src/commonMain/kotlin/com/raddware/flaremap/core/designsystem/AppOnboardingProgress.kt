package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp
import flaremap.core.designsystem.generated.resources.Res
import flaremap.core.designsystem.generated.resources.preview_progress
import flaremap.core.designsystem.generated.resources.preview_progress_spoken
import org.jetbrains.compose.resources.stringResource

/** Test tag on each progress mark, the current one and the others. */
internal const val PROGRESS_MARK_TAG = "AppOnboardingProgress.mark"

/** Test tag on the visible label. */
internal const val PROGRESS_LABEL_TAG = "AppOnboardingProgress.label"

/** The current step's bar and the other steps' dots (`DESIGN_SYSTEM.md` section 11, onboarding progress). */
internal val ProgressBarWidth = 24.dp
internal val ProgressMarkSize = 8.dp

/**
 * Where onboarding is (`DESIGN_SYSTEM.md` section 11, onboarding progress; design review 07-b6): a mark per step, the
 * current one a 24 x 8dp `primary` bar and the others 8dp `outlineVariant` dots, followed by [label] in `labelLarge`,
 * such as "1 of 3", so the step is never shown by the marks alone (SPEC A3, A11Y-04). [currentIndex] counts from 0
 * and is kept inside the [stepCount] steps.
 *
 * The caller gives the text with its number, [label] and the [spokenLabel] read in its place, such as "Step 1 of 3"
 * (A11Y-03); the marks and the label are one node to a screen reader. The marks keep their size at Compact density
 * and change without motion; the screen's step transition carries the motion (S139).
 *
 * Material 3 has no step or page indicator, so the marks are drawn from its shape and colour tokens (UI-17).
 */
@Composable
public fun AppOnboardingProgress(
    currentIndex: Int,
    stepCount: Int,
    label: String,
    spokenLabel: String,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    val spacing = AppTheme.spacing
    val count = stepCount.coerceAtLeast(1)
    val current = currentIndex.coerceIn(0, count - 1)
    Row(
        modifier = modifier.semantics(mergeDescendants = true) { contentDescription = spokenLabel },
        horizontalArrangement = Arrangement.spacedBy(spacing.x2),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(count) { index ->
            val isCurrent = index == current
            Box(
                Modifier
                    .testTag(PROGRESS_MARK_TAG)
                    .size(width = if (isCurrent) ProgressBarWidth else ProgressMarkSize, height = ProgressMarkSize)
                    .background(
                        color = if (isCurrent) colors.primary else colors.outlineVariant,
                        shape = AppTheme.shapes.full,
                    ),
            )
        }
        AppText(
            text = label,
            // The spoken label stands in for it, so it is not read twice.
            modifier = Modifier.testTag(PROGRESS_LABEL_TAG).padding(start = spacing.x1).clearAndSetSemantics {},
            style = AppTheme.typography.labelLarge,
            color = colors.onSurfaceVariant,
        )
    }
}

/** The first of three steps. */
@Preview
@Composable
private fun AppOnboardingProgressPreview(@PreviewParameter(PreviewConfigProvider::class) config: PreviewConfig) {
    AppPreview(config) {
        AppOnboardingProgress(
            currentIndex = 0,
            stepCount = 3,
            label = stringResource(Res.string.preview_progress),
            spokenLabel = stringResource(Res.string.preview_progress_spoken),
        )
    }
}
