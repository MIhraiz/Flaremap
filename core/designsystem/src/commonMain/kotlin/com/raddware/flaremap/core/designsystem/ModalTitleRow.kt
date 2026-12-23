package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/**
 * The title row of a sheet or dialog: [title] in `titleLarge` as a heading, its first line centred on a Close button
 * [close] at the end, 16dp after the title; a long title wraps (proof slice `REVIEW.md` d22, d23, d28).
 *
 * At Compact density Close is a 36dp circle in a 40dp target (section 6.1). The circle keeps the place the 48dp one has
 * at Default, flush with the row's top and end edges, so the target reaches 2dp past them; the title is centred on the
 * circle, and the row is as tall as the target (`REVIEW.md` d40).
 */
@Composable
internal fun ModalTitleRow(title: String, close: AppModalClose, modifier: Modifier = Modifier) {
    val spacing = AppTheme.spacing
    val style = AppTheme.typography.titleLarge
    val firstLine = with(LocalDensity.current) { style.lineHeight.toDp() }
    val circle = AppTheme.density.iconButtonSize
    // How far the target reaches past the circle on each side: 0 at Default.
    val overhang = (spacing.minTouchTarget - circle) / 2
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        AppText(
            text = title,
            style = style,
            modifier = Modifier
                .weight(1f)
                .padding(top = ((circle - firstLine) / 2).coerceAtLeast(0.dp))
                .semantics { heading() },
        )
        Spacer(Modifier.width(spacing.x4))
        AppIconButton(
            AppIcons.Close,
            contentDescription = close.label,
            onClick = close.onClick,
            modifier = Modifier.offset(x = overhang, y = -overhang),
            enabled = close.enabled,
        )
    }
}
