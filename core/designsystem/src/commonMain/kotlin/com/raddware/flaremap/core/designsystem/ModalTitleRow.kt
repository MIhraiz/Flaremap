package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** The Close button's size, which the title's first line is centred on (`AppIconButton`). */
private val CloseSize = 48.dp

/**
 * The title row of a sheet or dialog: [title] in `titleLarge` as a heading, its first line centred on a Close button
 * named [closeLabel] at the end, 16dp after the title; a long title wraps (proof slice `REVIEW.md` d22, d23, d28).
 */
@Composable
internal fun ModalTitleRow(title: String, closeLabel: String, onClose: () -> Unit, modifier: Modifier = Modifier) {
    val spacing = AppTheme.spacing
    val style = AppTheme.typography.titleLarge
    val firstLine = with(LocalDensity.current) { style.lineHeight.toDp() }
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        AppText(
            text = title,
            style = style,
            modifier = Modifier
                .weight(1f)
                .padding(top = ((CloseSize - firstLine) / 2).coerceAtLeast(0.dp))
                .semantics { heading() },
        )
        Spacer(Modifier.width(spacing.x4))
        AppIconButton(AppIcons.Close, contentDescription = closeLabel, onClick = onClose)
    }
}
