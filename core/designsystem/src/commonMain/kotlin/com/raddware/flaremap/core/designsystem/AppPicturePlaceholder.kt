package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.dp

/** The empty-state picture's box (foundation design, owner 2026-11-30). A picture does not scale with text (UI-15). */
private val PictureSize = 96.dp
private val DashWidth = 2.dp
private val DashLength = 6.dp
private val DashGap = 6.dp

/**
 * Stands in for an empty-state picture until its illustration exists (`DESIGN_SYSTEM.md` section 11): a dashed
 * rounded square in `outlineVariant`, the colour of a gap (section 3.4). It only decorates, so it has no semantics.
 */
@Composable
public fun AppPicturePlaceholder(modifier: Modifier = Modifier) {
    val color = AppTheme.colors.outlineVariant
    val shape = AppTheme.shapes.extraLarge
    Box(
        modifier = modifier
            .size(PictureSize)
            .drawBehind {
                val width = DashWidth.toPx()
                val outline = shape.createOutline(Size(size.width - width, size.height - width), layoutDirection, this)
                val dashes = PathEffect.dashPathEffect(floatArrayOf(DashLength.toPx(), DashGap.toPx()))
                translate(width / 2, width / 2) {
                    drawOutline(outline, color, style = Stroke(width = width, pathEffect = dashes))
                }
            },
    )
}
