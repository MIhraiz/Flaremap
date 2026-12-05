package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp
import flaremap.core.designsystem.generated.resources.Res
import flaremap.core.designsystem.generated.resources.preview_row_title
import flaremap.core.designsystem.generated.resources.preview_row_title_second
import org.jetbrains.compose.resources.stringResource

/** A divider's thickness, as the crash-record frame draws it. */
private val DividerThickness = 1.dp

/**
 * A horizontal divider (`DESIGN_SYSTEM.md` sections 3 and 11): Material's `HorizontalDivider` (UI-17), 1dp of
 * `outlineVariant` across the whole width it is given, with no inset of its own, as the crash-record frame draws it
 * between two records (`proof-banner-count-details-light-desktop.png`). It only decorates, so screen readers skip it.
 */
@Composable
public fun AppDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(modifier = modifier, thickness = DividerThickness, color = AppTheme.colors.outlineVariant)
}

/** The divider between two lines of text, in every preview variant. */
@Preview
@Composable
private fun AppDividerPreview(@PreviewParameter(PreviewConfigProvider::class) config: PreviewConfig) {
    AppPreview(config) {
        Column(Modifier.padding(AppTheme.spacing.x4)) {
            AppText(stringResource(Res.string.preview_row_title))
            AppDivider(Modifier.padding(vertical = AppTheme.spacing.x3))
            AppText(stringResource(Res.string.preview_row_title_second))
        }
    }
}
