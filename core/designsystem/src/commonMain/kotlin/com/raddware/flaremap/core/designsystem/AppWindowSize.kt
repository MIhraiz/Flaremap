package com.raddware.flaremap.core.designsystem

import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.window.core.layout.WindowSizeClass

/**
 * The window's width class (`DESIGN_SYSTEM.md` sections 9.3 and 10): compact under 600dp, medium to 839dp,
 * expanded to 1199dp, large from 1200dp. Layout adapts from this, never from the device or the platform (UI-09).
 */
public enum class AppWindowSize { Compact, Medium, Expanded, Large }

/**
 * Reads the current window's size. The `:composeApp` root calls it once and hands the result to
 * [AppWindowSizeProvider]; everything below reads `AppTheme.windowSize` (UI-09, ADR 0004).
 */
@Composable
public fun currentAppWindowSize(): AppWindowSize = appWindowSizeOf(currentWindowAdaptiveInfoV2().windowSizeClass)

/** Gives [content] the window size it reads through `AppTheme.windowSize`, `screenMargin` and `cardGap`. */
@Composable
public fun AppWindowSizeProvider(windowSize: AppWindowSize, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalAppWindowSize provides windowSize, content = content)
}

internal fun appWindowSizeOf(sizeClass: WindowSizeClass): AppWindowSize = when {
    sizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_LARGE_LOWER_BOUND) -> AppWindowSize.Large
    sizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_EXPANDED_LOWER_BOUND) -> AppWindowSize.Expanded
    sizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND) -> AppWindowSize.Medium
    else -> AppWindowSize.Compact
}
