package com.raddware.flaremap

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.KeyInjectionScope
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The key table of the desktop shortcuts (03-b12), through a key handler on a focused box. */
@OptIn(ExperimentalTestApi::class, ExperimentalComposeUiApi::class)
class ShellShortcutsTest {
    private val received = mutableListOf<ShellIntent>()

    /** Presses [key] with [held] down on a focused box, and returns what [shellIntentFor] made of it. */
    private fun pressed(key: Key, held: List<Key> = emptyList()): List<ShellIntent> {
        received.clear()
        runComposeUiTest {
            val focus = FocusRequester()
            setContent {
                val shortcuts = Modifier.fillMaxSize().onPreviewKeyEvent { event ->
                    shellIntentFor(event)?.let { received += it }
                    false
                }
                Box(shortcuts.focusRequester(focus).focusable().testTag(TAG))
            }
            runOnIdle { focus.requestFocus() }
            onNodeWithTag(TAG).performKeyInput { pressWith(held, key) }
        }
        return received.toList()
    }

    private fun KeyInjectionScope.pressWith(held: List<Key>, key: Key) {
        held.forEach(::keyDown)
        keyDown(key)
        keyUp(key)
        held.reversed().forEach(::keyUp)
    }

    @Test
    fun ctrlOrCmdWithOneTwoThreeSelectsTheDestinations() {
        for (modifier in listOf(Key.CtrlLeft, Key.CtrlRight, Key.MetaLeft, Key.MetaRight)) {
            assertEquals(
                listOf(ShellIntent.SelectDestination(ShellDestination.Today)),
                pressed(Key.One, listOf(modifier)),
            )
            assertEquals(
                listOf(ShellIntent.SelectDestination(ShellDestination.Illnesses)),
                pressed(Key.Two, listOf(modifier)),
            )
            assertEquals(
                listOf(ShellIntent.SelectDestination(ShellDestination.Insights)),
                pressed(Key.Three, listOf(modifier)),
            )
        }
    }

    @Test
    fun ctrlOrCmdWithNOpensTheQuickLog() {
        assertEquals(listOf<ShellIntent>(ShellIntent.OpenQuickLog), pressed(Key.N, listOf(Key.CtrlLeft)))
        assertEquals(listOf<ShellIntent>(ShellIntent.OpenQuickLog), pressed(Key.N, listOf(Key.MetaLeft)))
    }

    @Test
    fun otherPressesAreNotShortcuts() {
        assertEquals(emptyList(), pressed(Key.One))
        assertEquals(emptyList(), pressed(Key.N))
        assertEquals(emptyList(), pressed(Key.Four, listOf(Key.CtrlLeft)))
        assertEquals(emptyList(), pressed(Key.M, listOf(Key.CtrlLeft)))
        assertEquals(emptyList(), pressed(Key.One, listOf(Key.CtrlLeft, Key.AltLeft)))
        assertEquals(emptyList(), pressed(Key.N, listOf(Key.CtrlLeft, Key.ShiftLeft)))
        assertEquals(emptyList(), pressed(Key.Two, listOf(Key.AltLeft)))
    }

    private companion object {
        const val TAG = "shortcut-target"
    }
}
