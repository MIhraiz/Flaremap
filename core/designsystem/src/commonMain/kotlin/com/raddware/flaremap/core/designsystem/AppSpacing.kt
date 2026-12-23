package com.raddware.flaremap.core.designsystem

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Spacing and size tokens on the 2dp grid (`DESIGN_SYSTEM.md` section 6, owner 2026-11-30). Steps are named by 4dp
 * units, so [x3] is 3 x 4dp = 12dp and [x1Half] is 1.5 x 4dp = 6dp. A step is a size and keeps its value at every
 * density; a distance with a role (a gap, a margin, a padding) has a role-named token with one value per density
 * (owner, 2026-12-06, S16), so a screen never picks a step for a role.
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
    /** The least height of a sheet's or dialog's action, such as its Save (`DESIGN_SYSTEM.md` section 6). */
    val modalActionHeight: Dp,
    /** Between the window edge and the content; read through `AppTheme.screenMargin`. */
    val screenMargin: ByWindowSize,
    /** Between cards; read through `AppTheme.cardGap`. */
    val cardGap: ByWindowSize,
    /** The list pane's width beside its detail (proof slice `REVIEW.md` a1, `HANDOFF-21.md` section 3.3). */
    val listPaneWidth: Dp,
    /** Between the list and detail panes, no divider (proof slice `REVIEW.md` a2, `HANDOFF-21.md` section 3.3). */
    val paneGap: Dp,
    /**
     * Between a pane's edge and its content. The list-detail scene puts `screenMargin - paneInset` outside each pane,
     * so the content lands on the screen margin (proof slice `REVIEW.md` d10, d39).
     */
    val paneInset: Dp,
    /** Between a name and the text under it. */
    val textGap: Dp,
    /** Between a top bar and the content under it. */
    val contentTopGap: Dp,
    /** Between blocks stacked in a pane, such as the updating pill and the card under it. */
    val blockGap: Dp,
    /** Between the rows of a list. */
    val rowGap: Dp,
    /** Between a pane's edge and a section that fills it, such as a placeholder. */
    val sectionPadding: Dp,
    /** Between the parts of such a section. */
    val sectionGap: Dp,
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
    modalActionHeight = 56.dp,
    screenMargin = ByWindowSize(compact = 16.dp, medium = 24.dp, expanded = 32.dp),
    cardGap = ByWindowSize(compact = 8.dp, medium = 12.dp, expanded = 16.dp),
    listPaneWidth = 320.dp,
    paneGap = 16.dp,
    paneInset = 16.dp,
    textGap = 8.dp,
    contentTopGap = 8.dp,
    blockGap = 8.dp,
    rowGap = 4.dp,
    sectionPadding = 24.dp,
    sectionGap = 16.dp,
)

/**
 * The spacing at Compact density (`DESIGN_SYSTEM.md` section 6.1; `HANDOFF-21.md` 3.1 to 3.3): the same steps, so a
 * step keeps its value, and the role tokens' Compact values. The card padding is 12 and the target 40dp (A11Y-01); the
 * screen margin 12 / 16 / 24 and the card gap 8 / 8 / 12; the list pane 280 with a 12 gap; a pane's content 12 inside
 * its edge; 6 from a name to its text; 4 between the top bar and the card, as the frame draws it
 * (`proof-detail-content-light-desktop`). The block gap, the row gap (rows 4 apart, `HANDOFF-21.md` 3.1) and the
 * section padding and gap have no different Compact value drawn and stay 8, 4, 24 and 16.
 */
internal val CompactSpacing = DefaultSpacing.copy(
    cardPadding = 12.dp,
    minTouchTarget = 40.dp,
    modalActionHeight = 40.dp,
    screenMargin = ByWindowSize(compact = 12.dp, medium = 16.dp, expanded = 24.dp),
    cardGap = ByWindowSize(compact = 8.dp, medium = 8.dp, expanded = 12.dp),
    listPaneWidth = 280.dp,
    paneGap = 12.dp,
    paneInset = 12.dp,
    textGap = 6.dp,
    contentTopGap = 4.dp,
    blockGap = 8.dp,
)
