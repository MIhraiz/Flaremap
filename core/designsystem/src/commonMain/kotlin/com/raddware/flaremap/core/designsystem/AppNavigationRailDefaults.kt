package com.raddware.flaremap.core.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.unit.Dp

/**
 * What the shell's rails take at the start of a wider window (`DESIGN_SYSTEM.md` section 9.3; S120). The floating rail
 * sits [EdgeOffset] from the leading edge, so its content begins [EdgeOffset] past its trailing edge; the docked rail
 * is full height and its content begins at its trailing edge.
 */
public object AppNavigationRailDefaults {
    /** The gap from the window's leading and top edges to the floating rail, and from the rail to the content. */
    public val EdgeOffset: Dp
        @Composable
        @ReadOnlyComposable
        get() = AppTheme.spacing.x4

    /** The space from the window's start edge to the content beside the floating rail. */
    public val FloatingStartInset: Dp
        @Composable
        @ReadOnlyComposable
        get() {
            val width = if (AppTheme.density == AppDensity.Compact) CompactFloatingRailWidth else FloatingRailWidth
            return EdgeOffset + width + EdgeOffset
        }

    /** The space from the window's start edge to the content beside the docked rail. */
    public val DockedStartInset: Dp
        @Composable
        @ReadOnlyComposable
        get() = if (AppTheme.density == AppDensity.Compact) CompactDockedRailWidth else DockedRailWidth
}
