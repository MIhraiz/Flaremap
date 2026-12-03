package com.raddware.flaremap.core.designsystem

import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Material's active indicator inside its 48dp container, as a share of the container: 38dp of 48dp. */
private const val PULSE_SHARE = 38f / 48f

/**
 * How large an indicator is drawn. An indicator does not scale with text, so its size is fixed (UI-15). [Default]
 * (48dp, Material's loading indicator container) fills a screen state; [Small] (20dp) sits in the updating pill
 * (proof slice review a6).
 */
public enum class AppProgressIndicatorSize(internal val dp: Dp) {
    Small(20.dp),
    Default(48.dp),
}

/** The faintest opacity of the pulse. */
private const val PULSE_MIN_ALPHA = 0.35f

internal const val LOADING_INDICATOR_TAG = "AppProgressIndicator.loading"
internal const val PULSE_TAG = "AppProgressIndicator.pulse"

/**
 * An indeterminate progress indicator (owner, 2026-11-29). With full motion it is Material's Expressive
 * loading indicator, a shape morph; with reduced motion it is a still circle whose opacity pulses, so nothing
 * moves in space (A11Y-06). Screen readers read [contentDescription] and an indeterminate progress (A11Y-03). With a
 * null [contentDescription] the indicator is silent, for a control whose own label already says it is working, such
 * as the updating pill. It is drawn at [size].
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
public fun AppProgressIndicator(
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: AppProgressIndicatorSize = AppProgressIndicatorSize.Default,
) {
    val motion = AppTheme.motion
    val color = AppTheme.colors.primary
    val semantics = if (contentDescription == null) {
        Modifier.clearAndSetSemantics {}
    } else {
        Modifier.semantics(mergeDescendants = true) {
            this.contentDescription = contentDescription
            progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
        }
    }
    Box(
        modifier = modifier
            .size(size.dp)
            .then(semantics),
        contentAlignment = Alignment.Center,
    ) {
        if (motion.isReduced) {
            val pulse = rememberInfiniteTransition(label = "pulse")
            val alpha by pulse.animateFloat(PULSE_MIN_ALPHA, 1f, motion.pulse(), label = "alpha")
            Box(
                Modifier
                    .testTag(PULSE_TAG)
                    .size(size.dp * PULSE_SHARE)
                    .graphicsLayer { this.alpha = alpha }
                    .background(color, CircleShape),
            )
        } else {
            LoadingIndicator(modifier = Modifier.testTag(LOADING_INDICATOR_TAG), color = color)
        }
    }
}
