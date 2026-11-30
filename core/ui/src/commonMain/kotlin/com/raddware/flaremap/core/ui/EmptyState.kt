package com.raddware.flaremap.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.raddware.flaremap.core.designsystem.AppButton
import com.raddware.flaremap.core.designsystem.AppPicturePlaceholder

/**
 * An empty state (`DESIGN_SYSTEM.md` section 11): one [picture], one line, and the screen's one [action]. The button is
 * tonal, because on the destinations the quick-log button is the one filled action. The picture is the screen's
 * illustration; until it exists, the placeholder stands in. A screen passes it as its empty slot:
 * `ScreenStateSlots(empty = { EmptyState(message, action = EmptyStateAction(label, onLog, AppIcons.Add)) })`.
 */
@Composable
public fun EmptyState(
    message: String,
    modifier: Modifier = Modifier,
    action: EmptyStateAction? = null,
    picture: @Composable () -> Unit = { AppPicturePlaceholder() },
) {
    StateColumn(modifier) {
        picture()
        StateMessage(text = message)
        if (action != null) AppButton(text = action.label, onClick = action.onClick, leadingIcon = action.icon)
    }
}
