package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter

/**
 * One metric type of the metric editor (illness profiles design, `HANDOFF.md` section 2): a tile with the type's
 * [icon], its [label] and, when it is the chosen one, `ic_check` at the end. Its frame (`metric-*`) is not in the
 * repository, so it takes the shape option's measures ([AppIdentityShapeOption]; S854): at least 56dp high (40dp at
 * Compact density), `large` corners on `surfaceContainerHigh`, and a 3dp `primary` ring with the label in bold when
 * chosen. With the check, the choice is never colour alone (A11Y-04).
 *
 * It is Material's selectable `Surface` (UI-17), whole, with its own press and hover. Screen readers read a radio
 * button named [label] with its selected state (A11Y-03); put the options of one choice in [AppRadioGroup]. Choosing
 * one calls [onClick]; the caller keeps the choice. The label wraps and the tile grows with it at 200% text (UI-15);
 * give the tiles of a row the same height. Keyboard focus draws the focus ring around the tile.
 */
@Composable
public fun AppMetricTypeOption(
    icon: AppIconSource,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    val spacing = AppTheme.spacing
    val compact = AppTheme.density == AppDensity.Compact
    val shape = AppTheme.shapes.large
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    Surface(
        selected = selected,
        onClick = onClick,
        modifier = modifier
            .semantics { role = Role.RadioButton }
            .focusRing(visible = focused, shape = shape, color = colors.onSurface)
            .heightIn(min = if (compact) CompactShapeOptionTileSize else ShapeOptionTileSize),
        shape = shape,
        color = colors.surfaceContainerHigh,
        contentColor = colors.onSurface,
        border = if (selected) BorderStroke(ShapeOptionRingWidth, colors.primary) else null,
        interactionSource = interaction,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = spacing.x3, vertical = spacing.x2),
            horizontalArrangement = Arrangement.spacedBy(spacing.x2),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppIcon(icon, contentDescription = null)
            AppText(
                text = label,
                modifier = Modifier.weight(1f),
                style = AppTheme.typography.bodyMedium.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                ),
            )
            if (selected) AppIcon(AppIcons.Check, contentDescription = null, size = AppIconSize.Small)
        }
    }
}

/** Two types side by side, the first chosen. */
@Preview
@Composable
private fun AppMetricTypeOptionPreview(@PreviewParameter(PreviewConfigProvider::class) config: PreviewConfig) {
    AppPreview(config) {
        val strings = currentDesignSystemStrings()
        AppRadioGroup {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.x2),
            ) {
                listOf(AppIcons.Scale, AppIcons.Count).forEachIndexed { index, icon ->
                    AppMetricTypeOption(
                        icon = icon,
                        label = strings.sampleRowTitle,
                        selected = index == 0,
                        onClick = {},
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}
