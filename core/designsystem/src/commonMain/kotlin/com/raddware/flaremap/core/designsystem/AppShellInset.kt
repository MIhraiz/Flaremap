package com.raddware.flaremap.core.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.Dp

/**
 * Gives [content] the space the shell's floating pill takes at the bottom, which `AppTheme.shellBottomInset` reads
 * (`DESIGN_SYSTEM.md` section 9.1: scrolling content gets bottom padding equal to the pill height plus its offsets, so
 * the last item is never covered). It is on top of the system bars' own inset. The shell gives 0 where there is no
 * pill, and so does a screen that is not under a shell.
 */
@Composable
public fun AppShellInsetProvider(bottom: Dp, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalShellBottomInset provides bottom, content = content)
}
