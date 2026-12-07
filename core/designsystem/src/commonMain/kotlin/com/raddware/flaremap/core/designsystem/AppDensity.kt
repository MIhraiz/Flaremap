package com.raddware.flaremap.core.designsystem

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The size profile (`DESIGN_SYSTEM.md` section 6.1; desktop density review c1): [Default] has the phone's sizes for
 * touch, [Compact] the desktop's for a pointer. The window root chooses it from the input type and the Display size
 * setting and passes it to [AppTheme]; it picks sizes only, never layout, and features never read it (UI-09).
 */
public enum class AppDensity {
    Default,
    Compact,
    ;

    /** The smallest touch target (A11Y-01; owner, 2026-12-02, desktop density review b2). */
    internal val minimumTarget: Dp
        get() = when (this) {
            Default -> 48.dp
            Compact -> 40.dp
        }

    /** The icon button's circle (section 6.1); its touch target is [minimumTarget], which is the larger at Compact. */
    internal val iconButtonSize: Dp
        get() = when (this) {
            Default -> 48.dp
            Compact -> 36.dp
        }
}
