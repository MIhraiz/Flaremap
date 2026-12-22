package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter

/** Test tag on a metric switch row's switch. */
internal const val METRIC_SWITCH_TAG = "AppMetricSwitchRow.switch"

/**
 * A metric with its "Required" switch and nothing else (onboarding drafts, the metrics step): the metric row's title,
 * type icon and line ([AppMetricRow]) without its reorder handle and with no tap of its own. The whole row is one
 * switch (A11Y-03): a tap anywhere on it calls [onRequiredChange], and screen readers read the title and the line with
 * [stateDescription] as the switch's state, such as "Required" or "Not required", so they say what is on. Built on
 * Material 3's `ListItem` and `Switch` (UI-17), 64dp minimum (52dp at Compact density), growing with its text (UI-15).
 * [AppMetricRowContent.requiredLabel] is not used: the rows stand under their illness's name, the heading, with
 * "Required" at the end of its line.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
public fun AppMetricSwitchRow(
    content: AppMetricRowContent,
    onRequiredChange: (Boolean) -> Unit,
    stateDescription: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = AppTheme.colors
    val sizes = rowSizes(hasLine = true)
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val shape = AppTheme.shapes.extraLargeIncreased
    ListItem(
        onClick = { onRequiredChange(!content.required) },
        // On the list item's own node, which merges the row: one control with a switch's role and state.
        modifier = modifier
            .fillMaxWidth()
            .semantics {
                role = Role.Switch
                toggleableState = ToggleableState(content.required)
                this.stateDescription = stateDescription
            }
            .focusRing(visible = focused, shape = shape, color = colors.onSurface)
            .heightIn(min = sizes.minHeight),
        enabled = enabled,
        trailingContent = {
            Switch(
                checked = content.required,
                onCheckedChange = null,
                modifier = Modifier.testTag(METRIC_SWITCH_TAG),
                enabled = enabled,
            )
        },
        supportingContent = { SwitchRowLine(content) },
        verticalAlignment = Alignment.CenterVertically,
        shapes = ListItemDefaults.shapes(
            shape = shape,
            selectedShape = shape,
            pressedShape = shape,
            focusedShape = shape,
            hoveredShape = shape,
            draggedShape = shape,
        ),
        colors = ListItemDefaults.colors(
            containerColor = Color.Transparent,
            contentColor = colors.onSurface,
            supportingContentColor = colors.onSurfaceVariant,
        ),
        contentPadding = sizes.padding,
        interactionSource = interaction,
    ) {
        AppText(text = content.title, style = AppTheme.typography.titleMedium)
    }
}

/** The type icon, which only decorates, and the type line. */
@Composable
private fun SwitchRowLine(content: AppMetricRowContent) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.x1),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIcon(content.typeIcon, contentDescription = null, size = AppIconSize.Small)
        AppText(text = content.line, style = AppTheme.typography.bodyMedium)
    }
}

/** One row on and one off. */
@Preview
@Composable
private fun AppMetricSwitchRowPreview(@PreviewParameter(PreviewConfigProvider::class) config: PreviewConfig) {
    AppPreview(config) {
        val strings = currentDesignSystemStrings()
        Column {
            listOf(true, false).forEach { required ->
                AppMetricSwitchRow(
                    content = AppMetricRowContent(
                        title = strings.sampleRowTitle,
                        line = strings.sampleRowLine,
                        typeIcon = AppIcons.Scale,
                        requiredLabel = strings.sampleRowTitle,
                        required = required,
                    ),
                    onRequiredChange = {},
                    stateDescription = strings.sampleRowLine,
                )
            }
        }
    }
}
