package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * A screen's frame on the `surface` background (`DESIGN_SYSTEM.md` section 3.2). [content] receives the
 * padding that keeps it clear of the bars and the system insets.
 */
@Composable
public fun AppScaffold(
    modifier: Modifier = Modifier,
    topBar: @Composable () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
) {
    Scaffold(
        modifier = modifier,
        topBar = topBar,
        bottomBar = bottomBar,
        containerColor = AppTheme.colors.surface,
        contentColor = AppTheme.colors.onSurface,
        content = content,
    )
}
