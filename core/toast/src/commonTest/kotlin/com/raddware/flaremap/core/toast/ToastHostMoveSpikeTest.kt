package com.raddware.flaremap.core.toast

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import com.raddware.flaremap.core.designsystem.AppTheme
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TestTimeSource

private val MESSAGE = TestText("Entry saved", "تم حفظ الإدخال")
private val ACTION = TestText("Open", "افتح")

/**
 * The spike of ADR 0011's layer amendment, decision 4 (S650): the one host moving from one parent to another, as it
 * will between the window and a modal, keeps each toast's timer and releases a pause the leaving host reported. Time
 * is the test's, one clock for the store and the composition (TEST-02, KT-05).
 */
class ToastHostMoveSpikeTest {
    private val time = TestTimeSource()
    private val center = ToastCenter(time.markNow())
    private var moved by mutableStateOf(false)

    /** The host in the window, or, once [moved], in another parent, as a modal would draw it. */
    private fun ComposeUiTest.host() = setContent {
        CompositionLocalProvider(LocalAccessibilityManager provides null) {
            AppTheme {
                if (moved) Box(Modifier.fillMaxSize()) { ToastHost(center) } else ToastHost(center)
            }
        }
    }

    private fun ComposeUiTest.pass(duration: Duration) {
        time += duration
        mainClock.advanceTimeBy(duration.inWholeMilliseconds)
        waitForIdle()
    }

    private fun ComposeUiTest.isShown(text: String) = onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty()

    @Test
    fun aToastKeepsItsTimerWhenTheHostMoves() = runComposeUiTest {
        host()
        center.show(Toast.Info(MESSAGE))
        waitForIdle()

        pass(3.seconds)
        moved = true
        waitForIdle()
        assertTrue(isShown(MESSAGE.english), "Moving did not end it")
        pass(2.seconds)
        mainClock.advanceTimeBy(1_000)
        waitUntil { !isShown(MESSAGE.english) }
    }

    @Test
    fun aFocusPauseTheLeavingHostReportedIsReleased() = runComposeUiTest {
        host()
        center.show(Toast.Info(MESSAGE, ToastAction(ACTION) {}))
        waitForIdle()

        onNodeWithText(ACTION.english).requestFocus()
        pass(20.seconds)
        assertTrue(isShown(MESSAGE.english), "Paused while focused")
        moved = true
        waitForIdle()
        pass(11.seconds)
        mainClock.advanceTimeBy(1_000)
        waitUntil { !isShown(MESSAGE.english) }
    }
}
