package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.ScrollState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp

/** The thumb's thickness (proof slice `HANDOFF-21.md` 3.1, 3.5: a 6dp `outline` thumb). */
private val ThumbThickness = 6.dp

/** The thumb's distance from the edge of the area, as `proof-banner-count-details-light-desktop` draws it. */
private val ThumbEdgeInset = 4.dp

/** The track's distance from each end of the area. */
private val TrackEndInset = 8.dp

/** The shortest the thumb gets, however long the content. */
private val ThumbMinLength = 16.dp

/**
 * Draws a scroll bar over the area, for the desktop's Compact density (`DESIGN_SYSTEM.md` section 6.1;
 * `REVIEW.md` d41): a 6dp rounded [color] thumb on the right edge for [vertical] and on the bottom edge for
 * [horizontal], each only while its content overflows. The bars are always on the right and at the bottom, whatever the
 * layout direction, so they belong to left-to-right content such as a stack trace (`HANDOFF-21.md` question 9). The
 * thumb shows where the area is and does not take input: the wheel, the trackpad and the keyboard scroll it.
 * [enabled] is false at Default density, which has no bar (touch).
 */
internal fun Modifier.scrollbars(
    horizontal: ScrollState,
    vertical: ScrollState,
    color: Color,
    enabled: Boolean,
): Modifier = if (!enabled) {
    this
} else {
    drawWithContent {
        drawContent()
        drawThumb(vertical, isVertical = true, color)
        drawThumb(horizontal, isVertical = false, color)
    }
}

private fun DrawScope.drawThumb(state: ScrollState, isVertical: Boolean, color: Color) {
    // Before the first measure the range is unbounded; with nothing to scroll there is no bar.
    val scrollable = state.maxValue in 1 until Int.MAX_VALUE
    val area = if (isVertical) size.height else size.width
    val trackStart = TrackEndInset.toPx()
    val track = area - 2 * trackStart
    if (scrollable && track > 0f) {
        val length = (track * area / (area + state.maxValue)).coerceIn(ThumbMinLength.toPx().coerceAtMost(track), track)
        val along = trackStart + (track - length) * state.value / state.maxValue
        val thickness = ThumbThickness.toPx()
        val across = (if (isVertical) size.width else size.height) - ThumbEdgeInset.toPx() - thickness
        val topLeft = if (isVertical) Offset(across, along) else Offset(along, across)
        val thumb = if (isVertical) Size(thickness, length) else Size(length, thickness)
        drawRoundRect(color, topLeft, thumb, CornerRadius(thickness / 2))
    }
}
