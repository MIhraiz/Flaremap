package com.raddware.flaremap.core.toast

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import com.raddware.flaremap.core.designsystem.AppDialog
import com.raddware.flaremap.core.designsystem.AppMenu
import com.raddware.flaremap.core.designsystem.AppText
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.designsystem.AppToastLayer
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TestTimeSource

private val MESSAGE = TestText("Entry saved", "تم حفظ الإدخال")
private val ACTION = TestText("Open", "افتح")
private const val DIALOG_TITLE = "Edit entry"
private const val DIALOG_CLOSE = "Close"
private const val MENU_ROW = "Row"

/**
 * The window's [ToastHost] in the toast layer (ADR 0011, layer amendment, as accepted: option A′, S656): a dialog that
 * opens draws the same toasts, and their timers and pauses carry on as if it had not. Time is the test's, one clock for
 * the store and the composition (TEST-02, KT-05). Converted from `ToastHostMoveSpikeTest` (2026-12-17).
 */
class ToastLayerHostTest {
    private val time = TestTimeSource()
    private val center = ToastCenter(time.markNow())
    private var dialog by mutableStateOf(false)
    private var menu by mutableStateOf(false)

    /**
     * The window's host in the layer, with a dialog over the window once [dialog] is set, and a menu once [menu] is.
     */
    private fun ComposeUiTest.host() = setContent {
        CompositionLocalProvider(LocalAccessibilityManager provides null) {
            AppTheme {
                AppToastLayer {
                    if (dialog) AppDialog(DIALOG_TITLE, DIALOG_CLOSE, onDismissRequest = {}) {}
                    Box { AppMenu(expanded = menu, onDismissRequest = {}) { AppText(MENU_ROW) } }
                    ToastHost(center)
                }
            }
        }
    }

    private fun ComposeUiTest.pass(duration: Duration) {
        time += duration
        mainClock.advanceTimeBy(duration.inWholeMilliseconds)
        waitForIdle()
    }

    private fun ComposeUiTest.isShown(text: String) = onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty()

    /** A plain toast hides after 4 s: 3 s before the dialog opens and 1 s after, not 4 s more. */
    @Test
    fun aToastKeepsItsTimerWhenADialogShowsIt() = runComposeUiTest {
        host()
        center.show(Toast.Info(MESSAGE))
        waitForIdle()

        pass(3.seconds)
        dialog = true
        waitForIdle()
        assertTrue(isShown(MESSAGE.english), "Shown over the dialog")
        pass(1.seconds + 500.milliseconds)
        assertFalse(isShown(MESSAGE.english), "Its time was up")
    }

    /** A toast over a dialog holds no focus that would pause it (S664): its time runs while the dialog is open. */
    @Test
    fun aToastOverADialogStillTimesOutWhenFocusIsRequested() = runComposeUiTest {
        host()
        dialog = true
        waitForIdle()
        center.show(Toast.Info(MESSAGE, ToastAction(ACTION) {}))
        waitForIdle()

        onNodeWithText(ACTION.english).requestFocus()
        waitForIdle()
        pass(11.seconds)
        assertFalse(isShown(MESSAGE.english), "Its time ran")
    }

    /** A toast that kept focus in the window when a dialog opened over it times out again (rule 5). */
    @Test
    fun aFocusedToastTimesOutOnceADialogShowsIt() = runComposeUiTest {
        host()
        center.show(Toast.Info(MESSAGE, ToastAction(ACTION) {}))
        waitForIdle()

        onNodeWithText(ACTION.english).requestFocus()
        pass(20.seconds)
        assertTrue(isShown(MESSAGE.english), "Paused while focused")
        dialog = true
        waitForIdle()
        pass(11.seconds)
        assertFalse(isShown(MESSAGE.english), "Its time ran again")
    }

    /** A plain toast keeps its time when a menu shows it (ADR 0004, amendment of 2026-12-17, section 8). */
    @Test
    fun aToastKeepsItsTimerWhenAMenuShowsIt() = runComposeUiTest {
        host()
        center.show(Toast.Info(MESSAGE))
        waitForIdle()

        pass(3.seconds)
        menu = true
        waitForIdle()
        assertTrue(isShown(MESSAGE.english), "Shown over the menu")
        pass(1.seconds + 500.milliseconds)
        assertFalse(isShown(MESSAGE.english), "Its time was up")
    }

    /** A toast over a menu holds no focus that would pause it (S664, S720): its time runs while the menu is open. */
    @Test
    fun aToastOverAMenuStillTimesOutWhenFocusIsRequested() = runComposeUiTest {
        host()
        menu = true
        waitForIdle()
        center.show(Toast.Info(MESSAGE, ToastAction(ACTION) {}))
        waitForIdle()

        onNodeWithText(ACTION.english).requestFocus()
        waitForIdle()
        pass(11.seconds)
        assertFalse(isShown(MESSAGE.english), "Its time ran")
    }
}
