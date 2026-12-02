package com.raddware.flaremap.core.designsystem

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp

/**
 * The desktop window's sizes (`DESIGN_SYSTEM.md` section 10; owner, 2026-12-02). Only the desktop shell reads
 * them; layout still follows the window size class, never the platform (UI-09). The `usableWidth` and
 * `usableHeight` arguments are the screen's usable area without the taskbar, in AWT user-space units, which are dp.
 */
public object AppWindowDefaults {
    /** The size a desktop window opens at, when the screen has room. */
    public val InitialSize: DpSize = DpSize(1280.dp, 800.dp)

    /** The smallest size a desktop window can be dragged to, when the screen has room. */
    public val MinimumSize: DpSize = DpSize(400.dp, 600.dp)

    /**
     * The size to open at: [InitialSize], shrunk to the usable area so the title bar stays on screen. It is never
     * below [minimumWithin] of the same area.
     */
    public fun initialSizeWithin(usableWidth: Int, usableHeight: Int): DpSize = DpSize(
        width = InitialSize.width.value.coerceAtMost(usableWidth.toFloat()).dp,
        height = InitialSize.height.value.coerceAtMost(usableHeight.toFloat()).dp,
    )

    /**
     * The minimum window size in dp: [MinimumSize], capped to the usable area so it never reaches under the
     * taskbar.
     */
    public fun minimumWithin(usableWidth: Int, usableHeight: Int): IntSize = IntSize(
        width = MinimumSize.width.value.toInt().coerceAtMost(usableWidth),
        height = MinimumSize.height.value.toInt().coerceAtMost(usableHeight),
    )
}
