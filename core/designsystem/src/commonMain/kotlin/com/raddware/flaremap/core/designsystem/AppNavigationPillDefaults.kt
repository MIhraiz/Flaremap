package com.raddware.flaremap.core.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * What the floating navigation pill takes at the bottom of a compact window (`DESIGN_SYSTEM.md` section 9.1): it is
 * [Height] high (at both densities) and sits [BottomOffset] above the system navigation inset.
 */
public object AppNavigationPillDefaults {
    /** The space when no pill shows. */
    public val None: Dp = 0.dp

    /** The pill's height; the quick-log button is no taller. */
    public val Height: Dp = 64.dp

    /** The gap between the system navigation inset and the pill. */
    public val BottomOffset: Dp
        @Composable
        @ReadOnlyComposable
        get() = AppTheme.spacing.x3

    /** The space from the system navigation inset to the top of the pill. */
    public val Clearance: Dp
        @Composable
        @ReadOnlyComposable
        get() = Height + BottomOffset
}
