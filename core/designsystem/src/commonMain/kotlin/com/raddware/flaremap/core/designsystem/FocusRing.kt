package com.raddware.flaremap.core.designsystem

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.dp

/** The focus ring's line (`DESIGN_SYSTEM.md` section 12, owner 2026-11-30). */
internal val FocusRingWidth = 2.dp

/** The gap between a control's edge and its focus ring. */
internal val FocusRingOffset = 2.dp

/**
 * While [visible], a [FocusRingWidth] ring in [color] around the control, [FocusRingOffset] outside its edge and
 * following [shape]. It is drawn outside the bounds, so it changes no layout. It follows keyboard focus. That a tap
 * does not focus a control, so a tap draws no ring, is unverified (`UNVERIFIED.md`, CR1).
 */
internal fun Modifier.focusRing(visible: Boolean, shape: Shape, color: Color): Modifier = if (!visible) {
    this
} else {
    drawBehind {
        val width = FocusRingWidth.toPx()
        val inset = FocusRingOffset.toPx() + width / 2
        val outline = shape.createOutline(
            Size(size.width + inset * 2, size.height + inset * 2),
            layoutDirection,
            this,
        )
        translate(-inset, -inset) { drawOutline(outline, color, style = Stroke(width)) }
    }
}
