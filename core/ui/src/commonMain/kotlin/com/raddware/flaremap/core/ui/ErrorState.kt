package com.raddware.flaremap.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.raddware.flaremap.core.designsystem.AppButton
import com.raddware.flaremap.core.designsystem.AppIcon
import com.raddware.flaremap.core.designsystem.AppIconSize
import com.raddware.flaremap.core.designsystem.AppIconSource
import com.raddware.flaremap.core.designsystem.AppIcons
import com.raddware.flaremap.core.designsystem.AppTheme

/**
 * An error state (`DESIGN_SYSTEM.md` section 11): a large [icon] over one [message] that names the failure, and the
 * one [action] that fits it (UI-16). The button is tonal. The icon only decorates, because the message says the same
 * (A11Y-03); it is `AppIcons.Warning` unless the screen chooses another, such as `AppIcons.Info` where nothing failed.
 * A feature builds its error slot with [specificErrorSlot] and draws its own failures with this.
 */
@Composable
public fun ErrorState(
    message: String,
    action: ErrorStateAction,
    modifier: Modifier = Modifier,
    icon: AppIconSource = AppIcons.Warning,
) {
    StateColumn(modifier) {
        AppIcon(
            icon = icon,
            contentDescription = null,
            modifier = Modifier.testTag(ERROR_ICON_TAG),
            tint = AppTheme.colors.onSurfaceVariant,
            size = AppIconSize.Large,
        )
        StateMessage(text = message)
        AppButton(text = action.label, onClick = action.onClick, leadingIcon = action.icon)
    }
}
