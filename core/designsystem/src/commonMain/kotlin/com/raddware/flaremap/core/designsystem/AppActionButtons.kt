package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter

/**
 * The screen's one primary action (UI-10, `DESIGN_SYSTEM.md` section 11): Material's filled `Button` (UI-17) in
 * `primary` with `onPrimary` text and `full` corners, at least 48dp high and growing with its label (A11Y-01, UI-15).
 * A [leadingIcon] only decorates, because the label says what the button does. Keyboard focus draws the focus ring.
 * Disabled, it keeps Material's 12% container and 38% label, as [AppButton] does.
 */
@Composable
public fun PrimaryAppButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: AppIconSource? = null,
) {
    val colors = AppTheme.colors
    FilledAction(ButtonLabel(text, leadingIcon), onClick, colors.primary to colors.onPrimary, modifier, enabled)
}

/**
 * The screen's primary action while it runs (illness profiles design, "Saving"): the [PrimaryAppButton] disabled, with
 * the small [AppProgressIndicator] before [text], which says what is happening ("Saving"). Material has no loading
 * button, so this is its filled `Button` with `enabled = false` (UI-17): it ignores taps and keeps Material's disabled
 * colours. The indicator is silent, because the label already says it (A11Y-03); the button reads as an
 * indeterminate progress as well as disabled. A screen shows it in place of its primary button while the action runs.
 */
@Composable
public fun BusyPrimaryAppButton(text: String, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    FilledAction(
        label = ButtonLabel(text, leadingIcon = null, busy = true),
        onClick = {},
        colors = colors.primary to colors.onPrimary,
        modifier = modifier.semantics { progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate },
        enabled = false,
    )
}

/**
 * The button that confirms a destructive action (UI-11; `DESIGN_SYSTEM.md` section 11, the delete dialog): Material's
 * filled `Button` in `error` with `onError` text. It is a separate function from [PrimaryAppButton], so a screen's
 * one primary action stays the only one in `primary` (UI-10). Otherwise it is the same: 48dp at least, growing with
 * its label, the focus ring, and Material's disabled colours.
 */
@Composable
public fun DestructiveAppButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: AppIconSource? = null,
) {
    val colors = AppTheme.colors
    FilledAction(ButtonLabel(text, leadingIcon), onClick, colors.error to colors.onError, modifier, enabled)
}

/**
 * The [DestructiveAppButton] while its action runs, such as the start error's "Deleting" (start-error draft, section
 * 8) and the delete flow's (delete-flow drafts, "New parts needed"): the same button disabled, with the small
 * [AppProgressIndicator] before [text], exactly as [BusyPrimaryAppButton] is. It ignores taps and keeps Material's
 * disabled colours, so it is no longer in `error` while it runs. The indicator is silent; the button reads as an
 * indeterminate progress as well as disabled (A11Y-03).
 */
@Composable
public fun BusyDestructiveAppButton(text: String, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    FilledAction(
        label = ButtonLabel(text, leadingIcon = null, busy = true),
        onClick = {},
        colors = colors.error to colors.onError,
        modifier = modifier.semantics { progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate },
        enabled = false,
    )
}

@Composable
private fun FilledAction(
    label: ButtonLabel,
    onClick: () -> Unit,
    colors: Pair<Color, Color>,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val shape = AppTheme.shapes.full
    Button(
        onClick = onClick,
        modifier = modifier
            .focusRing(visible = focused, shape = shape, color = AppTheme.colors.onSurface)
            .heightIn(min = AppTheme.spacing.minTouchTarget),
        enabled = enabled,
        shape = shape,
        colors = ButtonDefaults.buttonColors(containerColor = colors.first, contentColor = colors.second),
        contentPadding = label.contentPadding,
        interactionSource = interaction,
    ) {
        ButtonContent(label)
    }
}

/** The primary and the destructive button enabled, disabled and busy, and a busy tonal button. */
@Preview
@Composable
private fun AppActionButtonsPreview(@PreviewParameter(PreviewConfigProvider::class) config: PreviewConfig) {
    AppPreview(config) {
        val strings = currentDesignSystemStrings()
        Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.x2)) {
            PrimaryAppButton(strings.sampleAction, onClick = {})
            PrimaryAppButton(strings.sampleAction, onClick = {}, enabled = false)
            BusyPrimaryAppButton(strings.sampleAction)
            DestructiveAppButton(strings.sampleAction, onClick = {}, leadingIcon = AppIcons.Delete)
            DestructiveAppButton(strings.sampleAction, onClick = {}, enabled = false)
            BusyDestructiveAppButton(strings.sampleAction)
            BusyAppButton(strings.sampleAction)
        }
    }
}
