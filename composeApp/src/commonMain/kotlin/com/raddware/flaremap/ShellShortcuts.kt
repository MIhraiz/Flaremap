package com.raddware.flaremap

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type

/**
 * The desktop shortcuts (`DESIGN_SYSTEM.md`, design review 03-b12): Ctrl or Cmd with 1, 2 and 3 for Today, Illnesses
 * and Insights, and with N for the quick log. A press with Alt or Shift as well is none of them, so an AltGr
 * layout's characters are left alone. The shell Store decides whether the intent is acted on: it ignores it while the
 * shell is hidden.
 */
internal fun shellIntentFor(event: KeyEvent): ShellIntent? {
    val isShortcut = event.type == KeyEventType.KeyDown &&
        (event.isCtrlPressed || event.isMetaPressed) &&
        !event.isAltPressed &&
        !event.isShiftPressed
    return if (isShortcut) {
        when (event.key) {
            Key.One -> ShellIntent.SelectDestination(ShellDestination.Today)
            Key.Two -> ShellIntent.SelectDestination(ShellDestination.Illnesses)
            Key.Three -> ShellIntent.SelectDestination(ShellDestination.Insights)
            Key.N -> ShellIntent.OpenQuickLog
            else -> null
        }
    } else {
        null
    }
}
