package com.raddware.flaremap

import androidx.compose.ui.input.key.KeyEvent
import org.koin.mp.KoinPlatform

/**
 * The desktop window's key handler for the shortcuts of [shellIntentFor] (plan S6; design review 03-b12): returns
 * `true`, and so uses the press up, when [event] is one, and sends its intent to the shell Store. The desktop entry
 * gives it to its window as the preview key handler, so it works wherever the keyboard focus is, also with none, and
 * the app's own tab order gains no stop. Only the desktop entry calls it, after it has started Koin.
 */
public fun handleShellShortcut(event: KeyEvent): Boolean {
    val intent = shellIntentFor(event) ?: return false
    KoinPlatform.getKoin().get<ShellStore>().dispatch(intent)
    return true
}
