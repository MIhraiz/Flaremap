package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Switch
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role

/**
 * A labelled switch. The whole row is one control with the switch role and its on or off state (A11Y-03), at
 * least 48dp high and growing with its label (A11Y-01, UI-15). The label is at the start, so it moves to the
 * right in right-to-left layouts (UI-05). Keyboard focus draws the focus ring around the row (section 12).
 */
@Composable
public fun AppSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    Row(
        modifier = modifier
            .focusRing(visible = focused, shape = AppTheme.shapes.small, color = AppTheme.colors.onSurface)
            .heightIn(min = AppTheme.spacing.minTouchTarget)
            .toggleable(
                value = checked,
                interactionSource = interaction,
                indication = ripple(),
                enabled = enabled,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            ),
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.x4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppText(text = label, modifier = Modifier.weight(1f), style = AppTheme.typography.bodyLarge)
        // No click handler of its own: the row toggles, so the switch is not a second control.
        Switch(checked = checked, onCheckedChange = null, enabled = enabled)
    }
}
