package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp

internal const val TOAST_ACTION_TARGET_TAG = "AppToast.actionTarget"
internal const val TOAST_ACTION_ICON_TAG = "AppToast.actionIcon"

/** A toast action's drawn height and its touch target, which is also its layout height (A11Y-01). */
internal class ToastButtonSize(val height: Dp, val target: Dp)

/**
 * A toast's text action (`DESIGN_SYSTEM.md` section 11; 17-b7): Material's `TextButton` in [color], the message's
 * colour, with `labelLarge` text and `full` corners. [size] gives its drawn height and its touch target, so an "Undo"
 * at 40dp (owner exception, 2026-11-30; A11Y-01) is not padded back to 48 by the theme's minimum. Keyboard focus draws
 * the focus ring (section 12).
 */
@Composable
internal fun AppToastButton(
    action: AppToastAction,
    color: Color,
    size: ToastButtonSize,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val shape = AppTheme.shapes.full
    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides size.target) {
        // The target is outside the button, as in `AppIconButton`: the button is drawn at [height] in the middle of it.
        Box(
            modifier.minimumInteractiveComponentSize().testTag(TOAST_ACTION_TARGET_TAG),
            contentAlignment = Alignment.Center,
        ) {
            TextButton(
                onClick = action.onClick,
                modifier = Modifier
                    .testTag(TOAST_ACTION_TAG)
                    .focusRing(visible = focused, shape = shape, color = AppTheme.colors.onSurface)
                    .heightIn(min = size.height),
                shape = shape,
                colors = ButtonDefaults.textButtonColors(contentColor = color),
                contentPadding = if (action.icon == null) {
                    ButtonDefaults.TextButtonContentPadding
                } else {
                    ButtonDefaults.TextButtonWithIconContentPadding
                },
                interactionSource = interaction,
            ) {
                if (action.icon != null) {
                    AppIcon(
                        action.icon,
                        contentDescription = null,
                        modifier = Modifier.testTag(TOAST_ACTION_ICON_TAG),
                        size = AppIconSize.Small,
                    )
                    Spacer(Modifier.width(AppTheme.spacing.x2))
                }
                AppText(text = action.label, style = AppTheme.typography.labelLarge.copy(textAlign = TextAlign.Center))
            }
        }
    }
}
