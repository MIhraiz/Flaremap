package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp
import flaremap.core.designsystem.generated.resources.Res
import flaremap.core.designsystem.generated.resources.preview_row_title
import flaremap.core.designsystem.generated.resources.preview_row_title_second
import org.jetbrains.compose.resources.stringResource

/** Test tag on a template row's check. */
internal const val TEMPLATE_CHECK_TAG = "AppTemplateRow.check"

/** A template row's minimum height at Default and at Compact density (design review 07-b7; S141). */
internal val TemplateRowMinHeight = 56.dp
internal val CompactTemplateRowMinHeight = 44.dp

/**
 * One choice of several on the first onboarding step (`DESIGN_SYSTEM.md` section 11, onboarding template row; design
 * review 07-b7): Material's checkable `ListItem` (UI-17) with the [label] in `bodyLarge`, at least 56dp high (44dp at
 * Compact density, S141) with `large` corners, growing with its text (UI-15). A row on its own is on
 * `surfaceContainer` (S140); a chosen row is on `primaryContainer` with `ic_check` at the end, so the choice is never
 * colour alone (A11Y-04). The fill cross-fades on the motion scheme's effects spring, which reduced motion keeps as
 * a fade; nothing moves (A11Y-06).
 *
 * Screen readers read a checkbox named by the label, with its checked state (A11Y-03). Choosing a row calls
 * [onCheckedChange] with the new state; the caller keeps the choice. Keyboard focus draws the focus ring around the
 * row.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
public fun AppTemplateRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    val spacing = AppTheme.spacing
    val compact = AppTheme.density == AppDensity.Compact
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val shape = AppTheme.shapes.large
    ListItem(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier
            .fillMaxWidth()
            .focusRing(visible = focused, shape = shape, color = colors.onSurface)
            .heightIn(min = if (compact) CompactTemplateRowMinHeight else TemplateRowMinHeight),
        trailingContent = if (checked) templateCheck() else null,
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
            containerColor = colors.surfaceContainer,
            contentColor = colors.onSurface,
            trailingContentColor = colors.onPrimaryContainer,
            selectedContainerColor = colors.primaryContainer,
            selectedContentColor = colors.onPrimaryContainer,
            selectedTrailingContentColor = colors.onPrimaryContainer,
        ),
        contentPadding = if (compact) {
            PaddingValues(horizontal = spacing.x3, vertical = spacing.x1Half)
        } else {
            PaddingValues(horizontal = spacing.x4, vertical = spacing.x2)
        },
        interactionSource = interaction,
    ) {
        AppText(text = label, style = AppTheme.typography.bodyLarge)
    }
}

private fun templateCheck(): @Composable () -> Unit = {
    // Decorative: the row's checked state is what screen readers read.
    AppIcon(AppIcons.Check, contentDescription = null, modifier = Modifier.testTag(TEMPLATE_CHECK_TAG))
}

/** Three rows, the first chosen. */
@Preview
@Composable
private fun AppTemplateRowPreview(@PreviewParameter(PreviewConfigProvider::class) config: PreviewConfig) {
    AppPreview(config) {
        Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.x2)) {
            AppTemplateRow(stringResource(Res.string.preview_row_title), checked = true, onCheckedChange = {})
            AppTemplateRow(stringResource(Res.string.preview_row_title_second), checked = false, onCheckedChange = {})
            AppTemplateRow(stringResource(Res.string.preview_row_title), checked = false, onCheckedChange = {})
        }
    }
}
