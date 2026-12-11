package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import flaremap.core.designsystem.generated.resources.Res
import flaremap.core.designsystem.generated.resources.preview_row_line
import flaremap.core.designsystem.generated.resources.preview_row_title
import flaremap.core.designsystem.generated.resources.preview_row_title_second
import org.jetbrains.compose.resources.stringResource

/** Test tag on a radio row's radio. */
internal const val RADIO_TAG = "AppRadioRow.radio"

/** A radio row's minimum height at Default density (`DESIGN_SYSTEM.md` section 11). */
internal val RadioRowMinHeight = 64.dp

/** A radio row's minimum height at Compact density, with one line and with a helper line (S117). */
internal val CompactRadioRowMinHeight = 44.dp
internal val CompactRadioRowWithHelperMinHeight = 52.dp

/**
 * One choice of a group (`DESIGN_SYSTEM.md` section 11, radio row; design review 16-b11): Material's single-selection
 * `ListItem` (UI-17) with Material's `RadioButton` at the start, the [label] in `bodyLarge` and an optional [helper]
 * line under it in `bodyMedium` and `onSurfaceVariant`. The whole row is the control, at least 64dp high (44dp, or
 * 52dp with a helper line, at Compact density; S117) and growing with its text (UI-15). The radio's dot shows the
 * choice, so it is never colour alone (A11Y-04); the row itself takes no tint (S118).
 *
 * Screen readers read a radio button named by the label and helper, with its selected state (A11Y-03); put the rows
 * of one choice in [AppRadioGroup] so they are read as a group. Choosing a row calls [onClick]; the caller keeps the
 * choice. Keyboard focus draws the focus ring around the row.
 *
 * The radio is Material's: a 20dp ring with a 2dp line and a 10dp dot, 2dp inside a 24dp box. Section 11 gives a
 * 24dp ring and a 12dp dot; `RadioButton` has a fixed size and no parameter for it (UI-17 gap, `UNVERIFIED.md` DR18c).
 * Its dot grows on the motion scheme's fast spatial spring, so with reduced motion it is full at once (A11Y-06).
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
public fun AppRadioRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    helper: String? = null,
) {
    val colors = AppTheme.colors
    val sizes = radioRowSizes(hasHelper = helper != null)
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val shape = AppTheme.shapes.extraLargeIncreased
    ListItem(
        selected = selected,
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .focusRing(visible = focused, shape = shape, color = colors.onSurface)
            .heightIn(min = sizes.minHeight),
        leadingContent = {
            Box(Modifier.padding(end = sizes.besideGap)) {
                // No click handler of its own: the row chooses, so the radio is not a second control.
                RadioButton(
                    selected = selected,
                    onClick = null,
                    modifier = Modifier.testTag(RADIO_TAG),
                    colors = RadioButtonDefaults.colors(
                        selectedColor = colors.primary,
                        unselectedColor = colors.onSurfaceVariant,
                    ),
                )
            }
        },
        supportingContent = helper?.let { line ->
            { AppText(text = line, style = AppTheme.typography.bodyMedium) }
        },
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
            selectedContainerColor = Color.Transparent,
            selectedContentColor = colors.onSurface,
            selectedSupportingContentColor = colors.onSurfaceVariant,
        ),
        contentPadding = sizes.padding,
        interactionSource = interaction,
    ) {
        AppText(text = label, style = AppTheme.typography.bodyLarge)
    }
}

/**
 * The rows of one choice, [content], stacked and read by screen readers as one group (A11Y-03): a column marked as a
 * selectable group, as Material's single-selection list expects.
 */
@Composable
public fun AppRadioGroup(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(modifier.selectableGroup()) { content() }
}

/** A radio row's density-dependent sizes, as the list row's (`DESIGN_SYSTEM.md` section 6.1; S117). */
private class RadioRowSizes(val minHeight: Dp, val besideGap: Dp, val padding: PaddingValues)

@Composable
private fun radioRowSizes(hasHelper: Boolean): RadioRowSizes {
    val spacing = AppTheme.spacing
    if (AppTheme.density != AppDensity.Compact) {
        // Material puts 12dp after the radio; 4 more makes 16, as beside the list row's circle.
        return RadioRowSizes(
            minHeight = RadioRowMinHeight,
            besideGap = spacing.x1,
            padding = PaddingValues(horizontal = spacing.x4, vertical = spacing.x2),
        )
    }
    return RadioRowSizes(
        minHeight = if (hasHelper) CompactRadioRowWithHelperMinHeight else CompactRadioRowMinHeight,
        besideGap = 0.dp,
        padding = PaddingValues(horizontal = spacing.x3, vertical = spacing.x1Half),
    )
}

/** A group of three rows, the first with a helper line and chosen. */
@Preview
@Composable
private fun AppRadioRowPreview(@PreviewParameter(PreviewConfigProvider::class) config: PreviewConfig) {
    AppPreview(config) {
        AppRadioGroup {
            AppRadioRow(
                label = stringResource(Res.string.preview_row_title),
                selected = true,
                onClick = {},
                helper = stringResource(Res.string.preview_row_line),
            )
            AppRadioRow(stringResource(Res.string.preview_row_title_second), selected = false, onClick = {})
            AppRadioRow(stringResource(Res.string.preview_row_title), selected = false, onClick = {})
        }
    }
}
