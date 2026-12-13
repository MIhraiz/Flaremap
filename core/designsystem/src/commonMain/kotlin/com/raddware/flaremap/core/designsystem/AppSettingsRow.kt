package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp
import com.raddware.flaremap.core.localization.AppLanguage

/** Test tag on the disc behind a settings row's icon. */
internal const val SETTINGS_DISC_TAG = "AppSettingsRow.disc"

/** The disc behind a settings row's icon, at Default and at Compact density (settings design, `HANDOFF.md` part 2). */
private val DiscSize = 40.dp
private val CompactDiscSize = 28.dp

/**
 * What a settings row says: its [title], the [icon] in the disc before it and, for a row that opens something, the
 * current [value] before the forward icon (settings design, `HANDOFF.md` part 2).
 */
public class AppSettingsRowContent(
    public val title: String,
    public val icon: AppIconSource,
    public val value: String? = null,
)

/**
 * A settings list row: [AppListRow] led by an icon in a `surfaceContainerHigh` disc (40dp, 28dp at Compact density),
 * with the current value in `bodyMedium` before `ic_forward`. The disc only decorates, because the title says it. When
 * [selected] the disc is a light tint of `onPrimaryContainer` over the `primaryContainer` pill, as the letter mark is.
 */
@Composable
public fun IconAppListRow(
    content: AppSettingsRowContent,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
) {
    ListRow(ListRowText(content.title, line = null, value = content.value), selected, onClick, modifier) {
        IconDisc(content.icon, selected)
    }
}

/**
 * A settings row with a switch and no screen of its own (settings design, `HANDOFF.md` part 2, Haptics): the icon disc,
 * the [label] in `titleMedium`, then Material's `Switch` at the end. Built on Material's toggleable `ListItem` (UI-17),
 * whose checkbox role is replaced by the switch role, so the whole row is one control with the switch role and its on
 * or off state (A11Y-03), at least 64dp high (44dp at Compact density) and growing with its label (UI-15). Keyboard
 * focus draws the focus ring around the row.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
public fun IconAppSwitchRow(
    icon: AppIconSource,
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val shape = AppTheme.shapes.extraLargeIncreased
    val spacing = AppTheme.spacing
    val compact = AppTheme.density == AppDensity.Compact
    ListItem(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier
            .fillMaxWidth()
            .focusRing(visible = focused, shape = shape, color = colors.onSurface)
            .heightIn(min = if (compact) CompactSwitchRowMinHeight else SwitchRowMinHeight)
            .semantics { role = Role.Switch },
        leadingContent = { Box(Modifier.padding(end = if (compact) 0.dp else spacing.x1)) { IconDisc(icon, false) } },
        // No handler of its own: the row toggles, so the switch is not a second control.
        trailingContent = { Switch(checked = checked, onCheckedChange = null) },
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
            selectedContainerColor = Color.Transparent,
            selectedContentColor = colors.onSurface,
            trailingContentColor = colors.onSurfaceVariant,
        ),
        contentPadding = PaddingValues(horizontal = if (compact) spacing.x3 else spacing.x4, vertical = spacing.x1Half),
        interactionSource = interaction,
    ) {
        AppText(text = label, style = AppTheme.typography.titleMedium)
    }
}

/** A switch row's minimum height at Default density and at Compact (as the list row's, section 6.1). */
private val SwitchRowMinHeight = 64.dp
private val CompactSwitchRowMinHeight = 44.dp

/** The disc: Material's `Surface` in a circle holding the icon, which only decorates. */
@Composable
private fun IconDisc(icon: AppIconSource, selected: Boolean) {
    val colors = AppTheme.colors
    val size = if (AppTheme.density == AppDensity.Compact) CompactDiscSize else DiscSize
    val tint = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant
    val fill = if (selected) {
        colors.onPrimaryContainer.copy(alpha = SELECTED_MARK_ALPHA)
    } else {
        colors.surfaceContainerHigh
    }
    Surface(modifier = Modifier.size(size).testTag(SETTINGS_DISC_TAG), shape = CircleShape, color = fill) {
        Box(contentAlignment = Alignment.Center) {
            AppIcon(icon, contentDescription = null, tint = tint)
        }
    }
}

/** What the settings row preview shows. */
internal enum class SettingsRowPreviewState { Rows, SwitchRows }

internal class SettingsRowPreviewProvider : ThemedPreviewParameterProvider<SettingsRowPreviewState>() {
    override fun parameters(language: AppLanguage): Set<SettingsRowPreviewState> =
        SettingsRowPreviewState.entries.toSet()
}

@Preview
@Composable
private fun AppSettingsRowPreview(
    @PreviewParameter(SettingsRowPreviewProvider::class) parameter: ThemedPreviewParameter<SettingsRowPreviewState>,
) {
    AppPreview(parameter.config) {
        val strings = currentDesignSystemStrings()
        Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.x1)) {
            when (parameter.value) {
                SettingsRowPreviewState.Rows -> {
                    IconAppListRow(
                        AppSettingsRowContent(strings.sampleRowTitle, AppIcons.Theme, strings.sampleRowLine),
                        onClick = {},
                        selected = true,
                    )
                    IconAppListRow(AppSettingsRowContent(strings.sampleRowTitleSecond, AppIcons.Info), onClick = {})
                }

                SettingsRowPreviewState.SwitchRows -> {
                    IconAppSwitchRow(AppIcons.Haptics, strings.sampleRowTitle, checked = true, onCheckedChange = {})
                    IconAppSwitchRow(
                        AppIcons.Haptics,
                        strings.sampleRowTitleSecond,
                        checked = false,
                        onCheckedChange = {},
                    )
                }
            }
        }
    }
}
