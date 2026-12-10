package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.NavigationItemColors
import androidx.compose.material3.WideNavigationRail
import androidx.compose.material3.WideNavigationRailDefaults
import androidx.compose.material3.WideNavigationRailItem
import androidx.compose.material3.WideNavigationRailItemDefaults
import androidx.compose.material3.WideNavigationRailValue
import androidx.compose.material3.rememberWideNavigationRailState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp
import flaremap.core.designsystem.generated.resources.Res
import flaremap.core.designsystem.generated.resources.preview_log
import flaremap.core.designsystem.generated.resources.preview_nav_illnesses
import flaremap.core.designsystem.generated.resources.preview_nav_insights
import flaremap.core.designsystem.generated.resources.preview_nav_today
import flaremap.core.designsystem.generated.resources.preview_quick_log
import org.jetbrains.compose.resources.stringResource

/** At Compact density a rail drops its labels from this font scale and names its items in tooltips (section 6.1). */
private const val RAIL_ICONS_ONLY_FROM_FONT_SCALE = 1.5f

/** The height the preview gives a rail. */
private val PreviewHeight = 480.dp

/** Material's level 3 elevation (`DESIGN_SYSTEM.md` section 6): the floating rail floats over scrolling content. */
private val RailShadow = 6.dp

/** The rails' widths at Default and Compact density (`DESIGN_SYSTEM.md` sections 9.3 and 6.1). */
internal val FloatingRailWidth = 80.dp
internal val CompactFloatingRailWidth = 72.dp
internal val DockedRailWidth = 220.dp
internal val CompactDockedRailWidth = 200.dp

/** The active indicator of the floating rail at Default and Compact density (section 9.3 and 6.1). */
private val IndicatorWidth = 56.dp
private val CompactIndicatorWidth = 48.dp
private val IndicatorHeight = 32.dp
private val CompactIndicatorHeight = 28.dp

/** The docked rail's items at Default and at Compact density (section 9.3 and 6.1). */
private val DockedItemHeight = 56.dp
private val CompactDockedItemHeight = 36.dp

/**
 * The floating rail of medium and expanded windows (`DESIGN_SYSTEM.md` sections 6, 6.1 and 9.3; design review 03-b1):
 * Material's `WideNavigationRail` (UI-17), collapsed, 80dp wide with `extraLargeIncreased` (32dp) corners in
 * `surfaceContainerHighest` and Material's level 3 shadow. Each item is its icon, filled when selected, in a 56 x 32
 * `primaryContainer` indicator when selected, with its label in `labelMedium` beneath. [quickLog], an [AppFab] without
 * a shadow, is on top. At Compact density the rail is 72dp wide (owner, 2026-12-07: Material keeps 20dp beside an
 * item) with a 48 x 28 indicator and `labelSmall` labels, and from 150% text it drops its labels and each item has a
 * tooltip.
 *
 * The rail takes the height it is given; where it sits, 16dp from the leading and top edges, is the host's.
 */
@Composable
public fun AppFloatingRail(
    items: List<AppNavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    quickLog: (@Composable () -> Unit)? = null,
) {
    val compact = AppTheme.density == AppDensity.Compact
    val shape = AppTheme.shapes.extraLargeIncreased
    RailLayout(
        nav = RailNav(items, selectedIndex, onSelect),
        style = RailStyle(docked = false, shape = shape, containerColor = AppTheme.colors.surfaceContainerHighest),
        modifier = modifier
            .width(if (compact) CompactFloatingRailWidth else FloatingRailWidth)
            .shadow(RailShadow, shape),
        quickLog = quickLog,
    )
}

/**
 * The docked rail of large windows, 1200dp and up
 * (`DESIGN_SYSTEM.md` sections 6, 6.1 and 9.3; design review 03-b1): the
 * same Material `WideNavigationRail`, expanded, 220dp wide (Compact 200) and as high as it is given, with square edges,
 * no shadow, and items 56dp high (Compact 36, in a 40dp target) with the icon and a `labelLarge` label beside it, the
 * selected one in a `primaryContainer` pill. [quickLog], an [AppExtendedFab] without a shadow, is on top.
 */
@Composable
public fun AppDockedRail(
    items: List<AppNavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    quickLog: (@Composable () -> Unit)? = null,
) {
    val compact = AppTheme.density == AppDensity.Compact
    RailLayout(
        nav = RailNav(items, selectedIndex, onSelect),
        style = RailStyle(docked = true, shape = RectangleShape, containerColor = AppTheme.colors.surfaceContainer),
        modifier = modifier.width(if (compact) CompactDockedRailWidth else DockedRailWidth),
        quickLog = quickLog,
    )
}

/** The destinations of a rail, the selected one and what selecting does. */
private class RailNav(val items: List<AppNavItem>, val selectedIndex: Int, val onSelect: (Int) -> Unit)

/** What sets the docked rail apart from the floating one: its mode, its shape and its container. */
private class RailStyle(val docked: Boolean, val shape: Shape, val containerColor: Color)

/** How one item looks: its mode, whether its label shows and in which style, its colours and its indicator. */
private class RailItemLook(
    val docked: Boolean,
    val showLabel: Boolean,
    val labelStyle: TextStyle,
    val colors: NavigationItemColors,
    val indicatorPadding: PaddingValues,
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun RailLayout(
    nav: RailNav,
    style: RailStyle,
    modifier: Modifier = Modifier,
    quickLog: (@Composable () -> Unit)? = null,
) {
    val docked = style.docked
    val compact = AppTheme.density == AppDensity.Compact
    val iconsOnly = !docked && compact && LocalDensity.current.fontScale >= RAIL_ICONS_ONLY_FROM_FONT_SCALE
    val colors = AppTheme.colors
    val itemColors = WideNavigationRailItemDefaults.colors(
        selectedIconColor = colors.onPrimaryContainer,
        selectedTextColor = colors.onSurface,
        selectedIndicatorColor = colors.primaryContainer,
        unselectedIconColor = colors.onSurfaceVariant,
        unselectedTextColor = colors.onSurfaceVariant,
    )
    val iconSize = AppIconSize.Default.current
    val collapsedPadding = PaddingValues(
        horizontal = ((if (compact) CompactIndicatorWidth else IndicatorWidth) - iconSize) / 2,
        vertical = ((if (compact) CompactIndicatorHeight else IndicatorHeight) - iconSize) / 2,
    )
    val expandedPadding = PaddingValues(
        horizontal = AppTheme.spacing.x4,
        vertical = ((if (compact) CompactDockedItemHeight else DockedItemHeight) - iconSize) / 2,
    )
    val labelStyle = when {
        docked -> AppTheme.typography.labelLarge
        compact -> AppTheme.typography.labelSmall
        else -> AppTheme.typography.labelMedium
    }
    WideNavigationRail(
        modifier = modifier,
        state = rememberWideNavigationRailState(
            initialValue = if (docked) WideNavigationRailValue.Expanded else WideNavigationRailValue.Collapsed,
        ),
        shape = style.shape,
        colors = WideNavigationRailDefaults.colors(
            containerColor = style.containerColor,
            contentColor = colors.onSurface,
        ),
        header = quickLog,
        windowInsets = WindowInsets(0.dp),
        arrangement = Arrangement.Top,
    ) {
        nav.items.forEachIndexed { index, item ->
            RailItem(
                item = item,
                selected = index == nav.selectedIndex,
                onClick = { nav.onSelect(index) },
                look = RailItemLook(
                    docked = docked,
                    showLabel = !iconsOnly,
                    labelStyle = labelStyle,
                    colors = itemColors,
                    indicatorPadding = WideNavigationRailItemDefaults.indicatorPadding(
                        railExpanded = docked,
                        collapsedPadding = collapsedPadding,
                        expandedPadding = expandedPadding,
                    ),
                ),
            )
        }
    }
}

/** One item of a rail: its icon, and its label unless [showLabel] is false, when its tooltip and spoken name stay. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun RailItem(item: AppNavItem, selected: Boolean, onClick: () -> Unit, look: RailItemLook) {
    val showLabel = look.showLabel
    val entry: @Composable () -> Unit = {
        WideNavigationRailItem(
            selected = selected,
            onClick = onClick,
            icon = {
                AppIcon(
                    if (selected) item.selectedIcon else item.icon,
                    contentDescription = if (showLabel) null else item.label,
                )
            },
            label = if (showLabel) {
                { AppText(text = item.label, style = look.labelStyle) }
            } else {
                null
            },
            railExpanded = look.docked,
            colors = look.colors,
            indicatorPadding = look.indicatorPadding,
        )
    }
    // An item whose label shows needs no tooltip; one without its label is named by it (DS 6.1, S60).
    if (showLabel) {
        entry()
    } else {
        AppTooltip(text = item.tooltip ?: item.label, content = entry)
    }
}

/** Three destinations and the quick-log button, in the floating rail and in the docked one. */
@Preview
@Composable
private fun AppNavigationRailPreview(@PreviewParameter(PreviewConfigProvider::class) config: PreviewConfig) {
    AppPreview(config) {
        val items = listOf(
            AppNavItem(stringResource(Res.string.preview_nav_today), AppIcons.Today, AppIcons.TodayFilled),
            AppNavItem(stringResource(Res.string.preview_nav_illnesses), AppIcons.Illnesses, AppIcons.IllnessesFilled),
            AppNavItem(stringResource(Res.string.preview_nav_insights), AppIcons.Insights, AppIcons.InsightsFilled),
        )
        Row(
            Modifier.height(PreviewHeight).padding(AppTheme.spacing.x4),
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.x4),
        ) {
            AppFloatingRail(
                items = items,
                selectedIndex = 0,
                onSelect = {},
                quickLog = {
                    AppFab(label = stringResource(Res.string.preview_quick_log), onClick = {}, shadow = false)
                },
            )
            AppDockedRail(
                items = items,
                selectedIndex = 1,
                onSelect = {},
                quickLog = {
                    AppExtendedFab(
                        text = stringResource(Res.string.preview_log),
                        label = stringResource(Res.string.preview_quick_log),
                        onClick = {},
                        shadow = false,
                    )
                },
            )
        }
    }
}
