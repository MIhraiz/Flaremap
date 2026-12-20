package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter

/**
 * A quiet action beside a screen's primary one, such as onboarding's "Skip" (`DESIGN_SYSTEM.md` section 11; owner,
 * 2026-12-19, S920, an exception to UI-10's tonal button): Material's `TextButton` (UI-17) with its label in `primary`
 * in `labelLarge`, `full` corners, at least the touch target high and growing with its label (A11Y-01, UI-15). Keyboard
 * focus draws the focus ring (section 12). Disabled, its label is at Material's 38%.
 */
@Composable
public fun AppTextButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val shape = AppTheme.shapes.full
    TextButton(
        onClick = onClick,
        modifier = modifier
            .focusRing(visible = focused, shape = shape, color = AppTheme.colors.onSurface)
            .heightIn(min = AppTheme.spacing.minTouchTarget),
        enabled = enabled,
        shape = shape,
        colors = ButtonDefaults.textButtonColors(contentColor = AppTheme.colors.primary),
        interactionSource = interaction,
    ) {
        AppText(text = text, style = AppTheme.typography.labelLarge.copy(textAlign = TextAlign.Center))
    }
}

/** The text button, enabled and disabled. */
@Preview
@Composable
private fun AppTextButtonPreview(@PreviewParameter(PreviewConfigProvider::class) config: PreviewConfig) {
    AppPreview(config) {
        val strings = currentDesignSystemStrings()
        Column {
            AppTextButton(strings.sampleAction, onClick = {})
            AppTextButton(strings.sampleAction, onClick = {}, enabled = false)
        }
    }
}
