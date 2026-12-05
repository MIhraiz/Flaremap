package com.raddware.flaremap.core.designsystem

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Spacing and size tokens on the 2dp grid (`DESIGN_SYSTEM.md` section 6, owner 2026-11-30). Steps are named by 4dp
 * units, so [x3] is 3 x 4dp = 12dp and [x1Half] is 1.5 x 4dp = 6dp.
 */
@Immutable
public data class AppSpacing(
    val x1: Dp,
    /** Between an icon and its label in chips, tabs and badges. */
    val x1Half: Dp,
    val x2: Dp,
    val x3: Dp,
    val x4: Dp,
    val x5: Dp,
    val x6: Dp,
    val x8: Dp,
    val x12: Dp,
    val cardPadding: Dp,
    /** The smallest touch target of any interactive element, however small it looks (A11Y-01). */
    val minTouchTarget: Dp,
    /** Between the window edge and the content; read through `AppTheme.screenMargin`. */
    val screenMargin: ByWindowSize,
    /** Between cards; read through `AppTheme.cardGap`. */
    val cardGap: ByWindowSize,
    /** The list pane's width beside its detail (proof slice `REVIEW.md` a1, `HANDOFF-21.md` section 3.3). */
    val listPaneWidth: Dp,
    /** Between the list and detail panes, no divider (proof slice `REVIEW.md` a2, `HANDOFF-21.md` section 3.3). */
    val paneGap: Dp,
)

/** A size that depends on the window: one value for compact, one for medium, one for expanded and larger. */
@Immutable
public data class ByWindowSize(val compact: Dp, val medium: Dp, val expanded: Dp) {
    public fun of(windowSize: AppWindowSize): Dp = when (windowSize) {
        AppWindowSize.Compact -> compact
        AppWindowSize.Medium -> medium
        AppWindowSize.Expanded, AppWindowSize.Large -> expanded
    }
}

internal val DefaultSpacing = AppSpacing(
    x1 = 4.dp,
    x1Half = 6.dp,
    x2 = 8.dp,
    x3 = 12.dp,
    x4 = 16.dp,
    x5 = 20.dp,
    x6 = 24.dp,
    x8 = 32.dp,
    x12 = 48.dp,
    cardPadding = 16.dp,
    minTouchTarget = 48.dp,
    screenMargin = ByWindowSize(compact = 16.dp, medium = 24.dp, expanded = 32.dp),
    cardGap = ByWindowSize(compact = 8.dp, medium = 12.dp, expanded = 16.dp),
    listPaneWidth = 320.dp,
    paneGap = 16.dp,
)

/**
 * The spacing at Compact density (`DESIGN_SYSTEM.md` section 6.1): the same steps, so a step keeps its value, with the
 * card padding of 12 and the 40dp target (A11Y-01). The window margins, card gap and panes come with C34 step 38.
 */
internal val CompactSpacing = DefaultSpacing.copy(cardPadding = 12.dp, minTouchTarget = 40.dp)
