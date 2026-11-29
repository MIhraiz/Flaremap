package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role

/**
 * A labelled switch. The whole row is one control with the switch role and its on or off state (A11Y-03), at
 * least 48dp high and growing with its label (A11Y-01, UI-15). The label is at the start, so it moves to the
 * right in right-to-left layouts (UI-05).
 */
@Composable
public fun AppSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Row(
        modifier = modifier
            .heightIn(min = AppTheme.spacing.minTouchTarget)
            .toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange),
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.x4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppText(text = label, modifier = Modifier.weight(1f), style = AppTheme.typography.bodyLarge)
        // No click handler of its own: the row toggles, so the switch is not a second control.
        Switch(checked = checked, onCheckedChange = null, enabled = enabled)
    }
}
