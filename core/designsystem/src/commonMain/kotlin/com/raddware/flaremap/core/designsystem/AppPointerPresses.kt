package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput

/**
 * Whether a pointer is pressed anywhere in a window (S1180), for a control that must not move what is under a press
 * before its release: on desktop a press takes focus at once, and the duration fields that close when focus leaves
 * wait for the release, so the click that took the focus lands (S1181). [held] is read as Compose state.
 */
@Stable
internal class AppPointerPresses {
    /** Whether a pointer is down in the window; false again on its release or when the press is cancelled. */
    var held: Boolean by mutableStateOf(false)
}

/**
 * The [AppPointerPresses] of the window this is composed in, or null where no root provides one. [AppPointerPressRoot]
 * provides it at the window's root, and the shared sheet and dialog containers provide their own, as each is a window
 * of its own whose presses the root does not see (S1180).
 */
internal val LocalAppPointerPresses: ProvidableCompositionLocal<AppPointerPresses?> = staticCompositionLocalOf { null }

/**
 * Keeps [presses] up to date with every press inside this node, seen on the Initial pass, before any control inside
 * handles it, and never consumed. A press cancelled (Compose sends it as a release), or this node leaving, counts as a
 * release (S1182).
 */
internal fun Modifier.appPointerPresses(presses: AppPointerPresses): Modifier = pointerInput(presses) {
    try {
        awaitPointerEventScope {
            while (true) {
                presses.held = awaitPointerEvent(PointerEventPass.Initial).changes.any { it.pressed }
            }
        }
    } finally {
        // Compose sends a node that leaves mid-press a release first, so tests cannot tell this apart; it guards a
        // watch stopped without one.
        presses.held = false
    }
}

/**
 * The root of a window's content (S1180): [content] in a box that watches every press in it, with the window's
 * [AppPointerPresses] provided as [LocalAppPointerPresses]. Applied once, at the root of the app's window.
 */
@Composable
public fun AppPointerPressRoot(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val presses = remember { AppPointerPresses() }
    CompositionLocalProvider(LocalAppPointerPresses provides presses) {
        Box(modifier.appPointerPresses(presses)) { content() }
    }
}
