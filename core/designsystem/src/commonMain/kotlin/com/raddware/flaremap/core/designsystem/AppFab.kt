package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import flaremap.core.designsystem.generated.resources.Res
import flaremap.core.designsystem.generated.resources.preview_log
import flaremap.core.designsystem.generated.resources.preview_quick_log
import org.jetbrains.compose.resources.stringResource

/** Material's level 3 elevation (`DESIGN_SYSTEM.md` section 6): the shadow of a FAB beside the pill. */
private val FabShadow = 6.dp

/** The quick-log button's size at Default and at Compact density (sections 6 and 6.1). */
private val FabSize = 64.dp
private val CompactFabSize = 48.dp

/** The extended FAB's height at Default and at Compact density (sections 6 and 6.1). */
private val ExtendedFabHeight = 56.dp
private val CompactExtendedFabHeight = 40.dp

/**
 * The quick-log button (`DESIGN_SYSTEM.md` sections 6, 6.1 and 9.1; design review 03-b2): Material's
 * `FloatingActionButton` (UI-17), a 64dp square with `largeIncreased` corners and `ic_add` in `onPrimary` on `primary`,
 * at Compact density 48dp with `large` corners. [label] is what screen readers read (A11Y-03), and at Compact density
 * also its tooltip, like every icon-only button; [tooltip] replaces the tooltip text where it names a shortcut. The
 * shadow is Material's level 3, whatever the state (interaction changes the state layer, not the shadow); [shadow] is
 * false for a button inside a rail, which has none.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
public fun AppFab(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tooltip: String? = null,
    shadow: Boolean = true,
) {
    val compact = AppTheme.density == AppDensity.Compact
    val button: @Composable () -> Unit = {
        FloatingActionButton(
            onClick = onClick,
            modifier = modifier
                .size(if (compact) CompactFabSize else FabSize)
                .semantics { contentDescription = label },
            shape = if (compact) AppTheme.shapes.large else AppTheme.shapes.largeIncreased,
            containerColor = AppTheme.colors.primary,
            contentColor = AppTheme.colors.onPrimary,
            elevation = fabElevation(shadow),
        ) {
            AppIcon(AppIcons.Add, contentDescription = null)
        }
    }
    if (compact) AppTooltip(text = tooltip ?: label, content = button) else button()
}

/**
 * The extended quick-log button, at the top of the docked rail (`DESIGN_SYSTEM.md` sections 6, 6.1 and 9.3;
 * design review 03-b2): Material's `ExtendedFloatingActionButton` (UI-17) with `ic_add` and [text] in `labelLarge`,
 * 56dp high with `largeIncreased` corners at Default and 40dp with `medium` corners at Compact density. Its spoken
 * label is [label], which is "Quick log" where the text is the shorter "Log". [shadow] is false inside a rail. Its
 * text is visible, so it has no tooltip.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
public fun AppExtendedFab(
    text: String,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shadow: Boolean = true,
) {
    val compact = AppTheme.density == AppDensity.Compact
    val height: Dp = if (compact) CompactExtendedFabHeight else ExtendedFabHeight
    ExtendedFloatingActionButton(
        text = { AppText(text = text, style = AppTheme.typography.labelLarge) },
        icon = { AppIcon(AppIcons.Add, contentDescription = null) },
        onClick = onClick,
        // Material's own minimum height comes after this one and gives way to it.
        modifier = modifier.heightIn(min = height).semantics { contentDescription = label },
        shape = if (compact) AppTheme.shapes.medium else AppTheme.shapes.largeIncreased,
        containerColor = AppTheme.colors.primary,
        contentColor = AppTheme.colors.onPrimary,
        elevation = fabElevation(shadow),
    )
}

@Composable
private fun fabElevation(shadow: Boolean) = if (shadow) {
    FloatingActionButtonDefaults.elevation(FabShadow, FabShadow, FabShadow, FabShadow)
} else {
    FloatingActionButtonDefaults.elevation(0.dp, 0.dp, 0.dp, 0.dp)
}

/** The quick-log button and the extended one. */
@Preview
@Composable
private fun AppFabPreview(@PreviewParameter(PreviewConfigProvider::class) config: PreviewConfig) {
    AppPreview(config) {
        Row(
            modifier = Modifier.padding(AppTheme.spacing.x4),
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.x4),
        ) {
            AppFab(label = stringResource(Res.string.preview_quick_log), onClick = {})
            AppExtendedFab(
                text = stringResource(Res.string.preview_log),
                label = stringResource(Res.string.preview_quick_log),
                onClick = {},
            )
        }
    }
}
