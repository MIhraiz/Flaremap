package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Test tag on the frame's column: the whole window on a phone, the centred column in a larger window. */
internal const val ONBOARDING_COLUMN_TAG = "AppOnboardingFrame.column"

/** The column in a window wider than a phone's (`DESIGN_SYSTEM.md` section 11, onboarding frame; S917). */
internal val OnboardingColumnWidth = 480.dp
internal val OnboardingColumnHeight = 640.dp
internal val OnboardingColumnTop = 80.dp

/**
 * One onboarding step (`DESIGN_SYSTEM.md` section 11, onboarding frame; onboarding drafts; S916, S917, S921): the
 * progress row with [back] at the top, [body] under it, which scrolls when it is taller than its room, and [buttons] at
 * the bottom, stacked with 8dp between them: "Skip" above "Next", so "Next" is in the same place on every step. The
 * progress, the body and the buttons stay in place from step to step; only the body changes.
 *
 * In a compact window it fills the window inside the safe drawing area, the keyboard included, with 24dp at the sides
 * and the bottom and 8dp above the progress row. In a wider window it is a column 480dp wide and 640dp high, centred
 * 80dp from the top, and lower when the window is lower, keeping 24dp at the bottom (S1007). The body starts 24dp
 * under the marks and the buttons 16dp under the body.
 */
@Composable
public fun AppOnboardingFrame(
    step: AppOnboardingStep,
    back: AppOnboardingBack?,
    buttons: @Composable ColumnScope.() -> Unit,
    modifier: Modifier = Modifier,
    body: @Composable ColumnScope.() -> Unit,
) {
    val spacing = AppTheme.spacing
    val content: @Composable ColumnScope.() -> Unit = {
        AppOnboardingProgress(step, back)
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(top = spacing.x6),
            content = body,
        )
        Column(
            Modifier.fillMaxWidth().padding(top = spacing.x4),
            verticalArrangement = Arrangement.spacedBy(spacing.x2),
            content = buttons,
        )
    }
    if (AppTheme.windowSize == AppWindowSize.Compact) {
        Column(
            modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(start = spacing.x6, top = spacing.x2, end = spacing.x6, bottom = spacing.x6)
                .testTag(ONBOARDING_COLUMN_TAG),
            content = content,
        )
    } else {
        BoxWithConstraints(
            modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing),
            contentAlignment = Alignment.TopCenter,
        ) {
            val height = columnHeight(maxHeight, spacing.x6)
            Box(Modifier.padding(top = OnboardingColumnTop)) {
                Column(
                    Modifier.width(OnboardingColumnWidth).heightIn(max = height).testTag(ONBOARDING_COLUMN_TAG),
                    content = content,
                )
            }
        }
    }
}

/** 640dp, or what the window leaves under the top distance with [bottom] kept free. */
private fun columnHeight(available: Dp, bottom: Dp): Dp =
    (available - OnboardingColumnTop - bottom).coerceIn(0.dp, OnboardingColumnHeight)

/** The second of six steps: a line, then "Skip" above "Next". */
@Preview
@Composable
private fun AppOnboardingFramePreview(@PreviewParameter(PreviewConfigProvider::class) config: PreviewConfig) {
    AppPreview(config) {
        val strings = currentDesignSystemStrings()
        AppOnboardingFrame(
            step = AppOnboardingStep(
                currentIndex = ONBOARDING_PREVIEW_INDEX,
                stepCount = ONBOARDING_PREVIEW_STEPS,
                label = strings.sampleProgress,
                spokenLabel = strings.sampleProgressSpoken,
            ),
            back = AppOnboardingBack(strings.sampleBack, onClick = {}),
            buttons = {
                AppTextButton(strings.sampleAction, onClick = {}, modifier = Modifier.fillMaxWidth())
                PrimaryAppButton(strings.sampleAction, onClick = {}, modifier = Modifier.fillMaxWidth())
            },
        ) {
            AppText(strings.sampleCardText)
        }
    }
}
