package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp

/** Test tag on a checkbox row's box. */
internal const val CHECKBOX_TAG = "AppCheckboxRow.checkbox"

/** Test tag on the circle a checkbox row's focus ring is drawn around. */
internal const val CHECKBOX_TARGET_TAG = "AppCheckboxRow.target"

/**
 * A tick box with its [label], such as the start error's "I understand everything will be deleted" in its
 * confirmation dialog (start-error draft, sections 8 and 9): Material's toggleable `ListItem` (UI-17) holding
 * Material's `Checkbox`, an 18dp box with a 2dp line, in the middle of a touch target (48dp, 40dp at Compact density),
 * then the label 4dp after it in `bodyMedium` and `onSurface`. The row has no padding of its own, so its box lines up
 * with its host's padding as drawn, and it is at least the touch target high and grows with its label (UI-15).
 *
 * The whole row is the control: screen readers read one checkbox named by the label, with its ticked state
 * (A11Y-03), and a tap anywhere on it calls [onCheckedChange]; the caller keeps the state. Ticked, the box is `primary`
 * with an `onPrimary` tick; unticked, its line is `outline`, 3:1 on the dialog's `surfaceContainerLow` (A11Y-02).
 * Keyboard focus draws the focus ring just inside the box's touch target, as drawn; Material's hover, press and focus
 * layer covers the whole row, in one shape whether ticked or not (S1092). Disabled, Material's 38% applies to the box
 * and the label. The tick is drawn on the motion scheme's default spatial spring, so with reduced motion it is there
 * at once (A11Y-06); the box's colour fades on the effects spring, which reduced motion keeps.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
public fun AppCheckboxRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = AppTheme.colors
    val target = AppTheme.spacing.minTouchTarget
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val shape = AppTheme.shapes.extraLargeIncreased
    ListItem(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier.fillMaxWidth().heightIn(min = target),
        enabled = enabled,
        colors = ListItemDefaults.colors(
            containerColor = Color.Transparent,
            contentColor = colors.onSurface,
            selectedContainerColor = Color.Transparent,
            selectedContentColor = colors.onSurface,
        ),
        shapes = ListItemDefaults.shapes(
            shape = shape,
            selectedShape = shape,
            pressedShape = shape,
            focusedShape = shape,
            hoveredShape = shape,
            draggedShape = shape,
        ),
        contentPadding = PaddingValues(0.dp),
        interactionSource = interaction,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(target), contentAlignment = Alignment.Center) {
                // The ring lies just inside the target's edge, as drawn: the circle is 4dp in from each side, and
                // the ring is drawn 2dp outside it, 2dp wide.
                Box(
                    Modifier
                        .size(target - FocusCircleInset * 2)
                        .testTag(CHECKBOX_TARGET_TAG)
                        .focusRing(visible = focused, shape = CircleShape, color = colors.onSurface),
                    contentAlignment = Alignment.Center,
                ) {
                    // No click handler of its own: the row ticks, so the box is not a second control.
                    Checkbox(
                        checked = checked,
                        onCheckedChange = null,
                        modifier = Modifier.testTag(CHECKBOX_TAG),
                        enabled = enabled,
                        colors = CheckboxDefaults.colors(
                            checkedColor = colors.primary,
                            uncheckedColor = colors.outline,
                            checkmarkColor = colors.onPrimary,
                        ),
                    )
                }
            }
            Spacer(Modifier.width(AppTheme.spacing.x1))
            AppText(text = label, modifier = Modifier.weight(1f), style = AppTheme.typography.bodyMedium)
        }
    }
}

/** Between the box's touch target and the circle its focus ring is drawn around. */
private val FocusCircleInset = 4.dp

/** A row unticked, ticked and disabled. */
@Preview
@Composable
private fun AppCheckboxRowPreview(@PreviewParameter(PreviewConfigProvider::class) config: PreviewConfig) {
    AppPreview(config) {
        val strings = currentDesignSystemStrings()
        Column {
            AppCheckboxRow(strings.sampleRowLine, checked = false, onCheckedChange = {})
            AppCheckboxRow(strings.sampleRowLine, checked = true, onCheckedChange = {})
            AppCheckboxRow(strings.sampleRowLine, checked = true, onCheckedChange = {}, enabled = false)
        }
    }
}
