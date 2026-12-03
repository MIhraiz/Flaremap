package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp
import flaremap.core.designsystem.generated.resources.Res
import flaremap.core.designsystem.generated.resources.preview_updating
import org.jetbrains.compose.resources.stringResource

/** The pill's minimum height at both densities (proof slice review a6); it grows with its label at 200% (UI-15). */
private val UpdatingPillMinHeight = 32.dp

/**
 * The updating pill (`DESIGN_SYSTEM.md` section 11; proof slice design, c7): shown under the top bar while content
 * stays visible and a refresh runs. A `surfaceContainerHighest` pill with `full` corners holding a silent 20dp
 * progress indicator, then [label] (such as "Updating") in `labelMedium` `onSurface`; 8dp before the indicator,
 * 6dp between it and the label, 12dp after the label. The pill is one node that carries [label] and is marked as a
 * polite live region, so a screen reader can announce the status without taking focus (A11Y-03); the announcement
 * itself is unverified. Where it sits is the screen's layout.
 */
@Composable
public fun AppUpdatingPill(label: String, modifier: Modifier = Modifier) {
    val spacing = AppTheme.spacing
    CompositionLocalProvider(LocalContentColor provides AppTheme.colors.onSurface) {
        Row(
            modifier = modifier
                .heightIn(min = UpdatingPillMinHeight)
                .clip(AppTheme.shapes.full)
                .background(AppTheme.colors.surfaceContainerHighest)
                .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }
                .padding(start = spacing.x2, end = spacing.x3),
            horizontalArrangement = Arrangement.spacedBy(spacing.x1Half),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppProgressIndicator(contentDescription = null, size = AppProgressIndicatorSize.Small)
            AppText(text = label, style = AppTheme.typography.labelMedium)
        }
    }
}

/** The pill with its label, in every preview variant. */
@Preview
@Composable
private fun AppUpdatingPillPreview(@PreviewParameter(PreviewConfigProvider::class) config: PreviewConfig) {
    AppPreview(config) {
        AppUpdatingPill(stringResource(Res.string.preview_updating), Modifier.padding(AppTheme.spacing.x4))
    }
}
