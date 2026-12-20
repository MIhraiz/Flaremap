package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter

/**
 * A row that says how many there are of something (settings design, `HANDOFF.md` part 2, "What is stored"): [icon],
 * [title] in `titleMedium` and [count] in `titleLarge` at the end, whose tabular figures line up under each other.
 * [count] is already formatted. It is Material's `ListItem` (UI-17) without an action, so it has no role and screen
 * readers read the title, then the count, as one text (A11Y-03); the icon only decorates. Material's 56dp is its
 * minimum height at both densities, and it grows with its text (UI-15).
 */
@Composable
public fun AppCountRow(title: String, count: String, icon: AppIconSource, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    ListItem(
        headlineContent = { AppText(text = title, style = AppTheme.typography.titleMedium) },
        modifier = modifier,
        leadingContent = { AppIcon(icon, contentDescription = null, tint = colors.onSurfaceVariant) },
        trailingContent = {
            AppText(text = count, style = AppTheme.typography.titleLarge, color = colors.onSurface)
        },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent, contentColor = colors.onSurface),
    )
}

@Preview
@Composable
private fun AppCountRowPreview(@PreviewParameter(PreviewConfigProvider::class) config: PreviewConfig) {
    AppPreview(config) {
        val strings = currentDesignSystemStrings()
        Column {
            AppCountRow(strings.sampleRowTitle, "2,100", AppIcons.People)
            AppCountRow(strings.sampleRowTitleSecond, "7", AppIcons.Meal)
        }
    }
}
