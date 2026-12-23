package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign

internal const val BUTTON_ICON_TAG = "AppButton.icon"

/** Test tag on a busy button's progress indicator. */
internal const val BUTTON_BUSY_TAG = "AppButton.busy"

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
    TonalButton(ButtonLabel(text, leadingIcon), onClick, AppTheme.colors.surfaceContainer, modifier, enabled)
}

/**
 * [AppButton] for a control sitting on a card: the same tonal button on `surface`, so it stands out from the card's
 * `surfaceContainer` (`DESIGN_SYSTEM.md` sections 3.2 and 11). A separate function, not a parameter, because a sixth
 * parameter would fail detekt's `LongParameterList` (BUILD-04).
 */
@Composable
public fun OnCardAppButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: AppIconSource? = null,
) {
    TonalButton(ButtonLabel(text, leadingIcon), onClick, AppTheme.colors.surface, modifier, enabled)
}

/**
 * [AppButton] while its action runs, such as the start error's "Saving" (start-error draft, section 4): the tonal
 * button disabled, with the small [AppProgressIndicator] before [text], as [BusyPrimaryAppButton] is for the primary
 * button. It ignores taps and keeps Material's disabled colours, which are the same on every surface tier, so it
 * stands in for [AppButton] and [OnCardAppButton] alike. The indicator is silent, because the label already says what
 * is happening (A11Y-03); the button reads as an indeterminate progress as well as disabled. Showing it only after a
 * short delay, so a fast action does not flash it, is the caller's (UI-06).
 */
@Composable
public fun BusyAppButton(text: String, modifier: Modifier = Modifier) {
    TonalButton(
        label = ButtonLabel(text, leadingIcon = null, busy = true),
        onClick = {},
        container = AppTheme.colors.surfaceContainer,
        modifier = modifier.semantics { progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate },
        enabled = false,
    )
}

/**
 * What a button shows; the filled buttons of `AppActionButtons.kt` share it. [busy] shows the progress indicator in
 * place of the icon.
 */
internal class ButtonLabel(val text: String, val leadingIcon: AppIconSource?, val busy: Boolean = false)

/** Material's padding for a button with something before its label: 16dp before it and 24dp after the label. */
internal val ButtonLabel.contentPadding: PaddingValues
    get() = if (leadingIcon == null && !busy) {
        ButtonDefaults.ContentPadding
    } else {
        ButtonDefaults.ButtonWithIconContentPadding
    }

/**
 * A button's content in one row: the small progress indicator while busy, otherwise the leading icon if any, then the
 * label.
 */
@Composable
internal fun ButtonContent(label: ButtonLabel, modifier: Modifier = Modifier) {
    val leadingIcon = label.leadingIcon
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        if (label.busy) {
            AppProgressIndicator(
                contentDescription = null,
                modifier = Modifier.testTag(BUTTON_BUSY_TAG),
                size = AppProgressIndicatorSize.Small,
            )
            Spacer(Modifier.width(AppTheme.spacing.x2))
        } else if (leadingIcon != null) {
            AppIcon(leadingIcon, contentDescription = null, modifier = Modifier.testTag(BUTTON_ICON_TAG))
            Spacer(Modifier.width(AppTheme.spacing.x2))
        }
        AppText(text = label.text, style = AppTheme.typography.labelLarge.copy(textAlign = TextAlign.Center))
    }
}

@Composable
private fun TonalButton(
    label: ButtonLabel,
    onClick: () -> Unit,
    container: Color,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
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
            containerColor = container,
            contentColor = AppTheme.colors.onSurface,
        ),
        // With an icon: 16dp before it and 24dp after the label, as in the foundation design.
        contentPadding = label.contentPadding,
        interactionSource = interaction,
    ) {
        ButtonContent(label)
    }
}
