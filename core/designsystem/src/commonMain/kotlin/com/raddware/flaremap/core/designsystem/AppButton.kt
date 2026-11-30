package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign

internal const val BUTTON_ICON_TAG = "AppButton.icon"

/**
 * The tonal button for every action that is not the screen's one primary action (UI-10,
 * `DESIGN_SYSTEM.md` section 11): `surfaceContainer` with `full` corners. It is at least 48dp high and grows
 * with its label, so the label is never clipped at 200% font (A11Y-01, UI-15). A [leadingIcon] sits before the label
 * and only decorates, because the label says what the button does. Keyboard focus draws the focus ring (section 12).
 * Disabled, it keeps Material's 12% container and 38% label (plan choice, delegated by the owner, 2026-11-30).
 */
@Composable
public fun AppButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: AppIconSource? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val shape = AppTheme.shapes.full
    FilledTonalButton(
        onClick = onClick,
        modifier = modifier
            .focusRing(visible = focused, shape = shape, color = AppTheme.colors.onSurface)
            .heightIn(min = AppTheme.spacing.minTouchTarget),
        enabled = enabled,
        shape = shape,
        colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = AppTheme.colors.surfaceContainer,
            contentColor = AppTheme.colors.onSurface,
        ),
        // With an icon: 16dp before it and 24dp after the label, as in the foundation design.
        contentPadding = if (leadingIcon == null) {
            ButtonDefaults.ContentPadding
        } else {
            ButtonDefaults.ButtonWithIconContentPadding
        },
        interactionSource = interaction,
    ) {
        if (leadingIcon != null) {
            AppIcon(leadingIcon, contentDescription = null, modifier = Modifier.testTag(BUTTON_ICON_TAG))
            Spacer(Modifier.width(AppTheme.spacing.x2))
        }
        AppText(text = text, style = AppTheme.typography.labelLarge.copy(textAlign = TextAlign.Center))
    }
}
