package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign

/**
 * The tonal button for every action that is not the screen's one primary action (UI-10,
 * `DESIGN_SYSTEM.md` section 11): `surfaceContainer` with `full` corners. It is at least 48dp high and grows
 * with its label, so the label is never clipped at 200% font (A11Y-01, UI-15).
 */
@Composable
public fun AppButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    FilledTonalButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = AppTheme.spacing.minTouchTarget),
        enabled = enabled,
        shape = AppTheme.shapes.full,
        colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = AppTheme.colors.surfaceContainer,
            contentColor = AppTheme.colors.onSurface,
        ),
    ) {
        AppText(text = text, style = AppTheme.typography.labelLarge.copy(textAlign = TextAlign.Center))
    }
}
