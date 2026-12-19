package com.raddware.flaremap.core.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Gives [content] the space the shell's floating pill takes at the bottom, which `AppTheme.shellBottomInset` reads
 * (`DESIGN_SYSTEM.md` section 9.1: scrolling content gets bottom padding equal to the pill height plus its offsets, so
 * the last item is never covered). It is on top of the system bars' own inset. The shell gives 0 where there is no
 * pill, and so does a screen that is not under a shell. [start] is the same for a rail on a wider window: the space
 * from the window's start edge to where the content begins (`AppTheme.shellStartInset`; S120), mirrored in
 * right-to-left.
 */
@Composable
public fun AppShellInsetProvider(
    bottom: Dp,
    start: Dp = AppNavigationPillDefaults.None,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalShellBottomInset provides bottom,
        LocalShellStartInset provides start,
        content = content,
    )
}

/**
 * Gives [content] no start inset. A scene wraps a supporting pane and a sheet or dialog's content in it, and both
 * panes of a list and its detail, which the scene itself puts beside the rail (S990): the rail's width is taken once,
 * and a pane or a form in a window of its own would otherwise add it again (S128).
 */
@Composable
internal fun WithoutShellStartInset(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalShellStartInset provides 0.dp, content = content)
}
