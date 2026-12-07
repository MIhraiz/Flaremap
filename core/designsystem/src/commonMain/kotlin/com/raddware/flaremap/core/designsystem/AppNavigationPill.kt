package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.NavigationItemIconPosition
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.ShortNavigationBarItemDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp
import flaremap.core.designsystem.generated.resources.Res
import flaremap.core.designsystem.generated.resources.preview_nav_illnesses
import flaremap.core.designsystem.generated.resources.preview_nav_insights
import flaremap.core.designsystem.generated.resources.preview_nav_today
import flaremap.core.designsystem.generated.resources.preview_quick_log
import org.jetbrains.compose.resources.stringResource

/** From this font scale the pill shows icons only (`DESIGN_SYSTEM.md` section 9.1: at 200%). */
private const val PILL_ICONS_ONLY_FROM_FONT_SCALE = 2f

/** Material's level 3 elevation (`DESIGN_SYSTEM.md` section 6): the pill floats over scrolling content. */
private val PillShadow = 6.dp

/**
 * One destination of the navigation pill or a rail: its [label], the outline [icon] for when it is not selected, the
 * filled [selectedIcon] for when it is, and optionally the [tooltip] that names it with its shortcut on a desktop,
 * which replaces the label as the tooltip's text (`DESIGN_SYSTEM.md` section 6.1; design review 03-a4).
 */
@Immutable
public class AppNavItem(
    public val label: String,
    public val icon: AppIconSource,
    public val selectedIcon: AppIconSource,
    public val tooltip: String? = null,
)

/**
 * The navigation pill (`DESIGN_SYSTEM.md` sections 6, 6.1 and 9.1; design review 03-a5): Material's
 * `HorizontalFloatingToolbar` (UI-17), which the design system reuses for navigation, in `surfaceContainerHighest` with
 * `full` corners and Material's level 3 shadow, 64dp high at both densities (owner, 2026-12-07). Its items are
 * Material's `ShortNavigationBarItem` with the icon at the start (owner, 2026-12-07: "Material item, 40dp"). The
 * selected item shows its filled icon and its label in `labelLarge` in a `primaryContainer` indicator of Material's
 * shape, 40dp high (36 at Compact, where the icon is 20); the others show the icon only, in `onSurfaceVariant`. At 200%
 * font size every item is icon-only, the selected one still in its indicator, and every label stays in the semantics.
 * The pill is a tab list: each item is a tab with its selected state, named by its label (A11Y-03). Targets are at
 * least 48dp (40 at Compact; A11Y-01), and at Compact every item has its tooltip.
 *
 * [quickLog], when given, is placed 8dp after the pill, on the trailing side, so on the left in right-to-left layouts;
 * pass an [AppFab] there. Where the pair sits in the window, 12dp above the navigation inset, is the host's.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
public fun AppNavigationPill(
    items: List<AppNavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    quickLog: (@Composable () -> Unit)? = null,
) {
    val spacing = AppTheme.spacing
    val compact = AppTheme.density == AppDensity.Compact
    val iconsOnly = LocalDensity.current.fontScale >= PILL_ICONS_ONLY_FROM_FONT_SCALE
    // The pill is 8dp in from its items at Default and 4dp at Compact; Material keeps it at least 64 high.
    val inset = if (compact) spacing.x1 else spacing.x2
    Row(
        modifier,
        horizontalArrangement = Arrangement.spacedBy(spacing.x2),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HorizontalFloatingToolbar(
            expanded = true,
            // Material's own minimum height comes after this one and gives way to it.
            modifier = Modifier.heightIn(min = spacing.minTouchTarget + inset * 2),
            colors = FloatingToolbarDefaults.standardFloatingToolbarColors(
                toolbarContainerColor = AppTheme.colors.surfaceContainerHighest,
                toolbarContentColor = AppTheme.colors.onSurfaceVariant,
            ),
            contentPadding = PaddingValues(inset),
            shape = AppTheme.shapes.full,
            expandedShadowElevation = PillShadow,
            collapsedShadowElevation = PillShadow,
        ) {
            Row(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(spacing.x1)) {
                items.forEachIndexed { index, item ->
                    val selected = index == selectedIndex
                    val tab: @Composable () -> Unit = {
                        PillItem(item, selected, showLabel = selected && !iconsOnly, onClick = { onSelect(index) })
                    }
                    if (compact) AppTooltip(text = item.tooltip ?: item.label, content = tab) else tab()
                }
            }
        }
        quickLog?.invoke()
    }
}

/**
 * One tab of the pill: Material's `ShortNavigationBarItem` with the icon at its start (UI-17; owner, 2026-12-07,
 * "Material item, 40dp"). The selected item is a `primaryContainer` indicator, 40dp high (36 at Compact, where the icon
 * is 20), holding the filled icon and the label; the others show the icon only and are named by it.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PillItem(item: AppNavItem, selected: Boolean, showLabel: Boolean, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val colors = AppTheme.colors
    ShortNavigationBarItem(
        selected = selected,
        onClick = onClick,
        icon = {
            // Named by its label unless the label is drawn beside it, so a screen reader reads each tab once.
            AppIcon(
                if (selected) item.selectedIcon else item.icon,
                contentDescription = if (showLabel) null else item.label,
            )
        },
        label = if (showLabel) {
            { AppText(text = item.label, style = AppTheme.typography.labelLarge) }
        } else {
            null
        },
        modifier = Modifier.focusRing(visible = focused, shape = AppTheme.shapes.full, color = colors.onSurface),
        iconPosition = NavigationItemIconPosition.Start,
        colors = ShortNavigationBarItemDefaults.colors(
            selectedIconColor = colors.onPrimaryContainer,
            selectedTextColor = colors.onPrimaryContainer,
            selectedIndicatorColor = colors.primaryContainer,
            unselectedIconColor = colors.onSurfaceVariant,
            unselectedTextColor = colors.onSurfaceVariant,
        ),
        interactionSource = interaction,
    )
}

/** Three destinations with the first selected, and the quick-log button. */
@Preview
@Composable
private fun AppNavigationPillPreview(@PreviewParameter(PreviewConfigProvider::class) config: PreviewConfig) {
    AppPreview(config) {
        val items = listOf(
            AppNavItem(stringResource(Res.string.preview_nav_today), AppIcons.Today, AppIcons.TodayFilled),
            AppNavItem(stringResource(Res.string.preview_nav_illnesses), AppIcons.Illnesses, AppIcons.IllnessesFilled),
            AppNavItem(stringResource(Res.string.preview_nav_insights), AppIcons.Insights, AppIcons.InsightsFilled),
        )
        AppNavigationPill(
            items = items,
            selectedIndex = 0,
            onSelect = {},
            modifier = Modifier.padding(AppTheme.spacing.x4),
            quickLog = { AppFab(label = stringResource(Res.string.preview_quick_log), onClick = {}) },
        )
    }
}
