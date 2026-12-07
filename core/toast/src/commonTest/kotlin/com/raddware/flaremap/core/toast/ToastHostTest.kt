package com.raddware.flaremap.core.toast

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.AccessibilityManager
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.v2.runComposeUiTest
import com.raddware.flaremap.core.designsystem.AppTheme
import flaremap.core.toast.generated.resources.Res
import flaremap.core.toast.generated.resources.toast_kind_offline
import flaremap.core.toast.generated.resources.toast_kind_warning
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TestTimeSource

/** Two messages whose text the tests find: "Attention" and "Offline". */
private val FIRST = Res.string.toast_kind_warning
private val SECOND = Res.string.toast_kind_offline

private const val FIRST_TEXT = "Attention"
private const val SECOND_TEXT = "Offline"
private const val DISMISS = "Dismiss"
private const val UNDO = "Undo"

/** The design system's test tag on an action's icon, which is decorative (the label says it) and has no description. */
private const val ACTION_ICON_TAG = "AppToast.actionIcon"

/**
 * The host with the store (17-b2, 17-b4, 17-b6, 17-b9; UI-11): time is the test's, one clock for the store and the
 * composition (TEST-02, KT-05).
 */
class ToastHostTest {
    private val time = TestTimeSource()
    private val center = ToastCenter(time.markNow())

    private fun ComposeUiTest.host(accessibility: AccessibilityManager? = null) = setContent {
        CompositionLocalProvider(LocalAccessibilityManager provides accessibility) { AppTheme { ToastHost(center) } }
    }

    /** One second of both clocks, so the store's time and the composition's agree. */
    private fun ComposeUiTest.pass(duration: Duration) {
        time += duration
        mainClock.advanceTimeBy(duration.inWholeMilliseconds)
        waitForIdle()
    }

    private fun ComposeUiTest.isShown(text: String) = onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty()

    @Test
    fun aPlainToastShowsItsMessageAndLeavesAfterFourSeconds() = runComposeUiTest {
        host()
        center.show(Toast.Info(FIRST))
        waitForIdle()

        assertTrue(isShown(FIRST_TEXT))
        pass(3.seconds)
        assertTrue(isShown(FIRST_TEXT), "still there after 3 s")
        pass(2.seconds)
        mainClock.advanceTimeBy(1_000)
        waitUntil { !isShown(FIRST_TEXT) }
    }

    @Test
    fun theTimerStartsWhenTheToastIsOnScreenNotWhenItIsSent() = runComposeUiTest {
        center.show(Toast.Info(FIRST))
        time += 30.seconds

        host()
        waitForIdle()

        assertTrue(isShown(FIRST_TEXT), "30 s of waiting did not use up its time")
        pass(5.seconds)
        waitUntil { !isShown(FIRST_TEXT) }
    }

    @Test
    fun anAccessibilityTimeoutLongerThanTheBaseTimeKeepsTheToastLonger() = runComposeUiTest {
        host(FakeAccessibility(30.seconds))
        center.show(Toast.Info(FIRST))
        waitForIdle()

        pass(10.seconds)
        assertTrue(isShown(FIRST_TEXT), "the user's 30 s wins over 4 s")
        pass(21.seconds)
        waitUntil { !isShown(FIRST_TEXT) }
    }

    @Test
    fun aShorterAccessibilityTimeoutNeverShortensIt() = runComposeUiTest {
        host(FakeAccessibility(1.seconds))
        center.show(Toast.Info(FIRST))
        waitForIdle()

        pass(2.seconds)

        assertTrue(isShown(FIRST_TEXT))
    }

    @Test
    fun hoveringPausesTheTimerAndLeavingStartsItAgain() = runComposeUiTest {
        host()
        center.show(Toast.Info(FIRST))
        waitForIdle()

        onNodeWithText(FIRST_TEXT, useUnmergedTree = true).performMouseInput { moveTo(center) }
        waitForIdle()
        pass(20.seconds)
        assertTrue(isShown(FIRST_TEXT), "paused while hovered")
        onNodeWithText(FIRST_TEXT, useUnmergedTree = true).performMouseInput { exit() }
        waitForIdle()
        pass(5.seconds)
        waitUntil { !isShown(FIRST_TEXT) }
    }

    @Test
    fun anErrorStaysUntilItIsClosedAndNeverGetsATimeout() = runComposeUiTest {
        host()
        val handle = center.show(Toast.Error(FIRST))
        waitForIdle()

        pass(120.seconds)
        assertTrue(isShown(FIRST_TEXT))
        onNodeWithContentDescription(DISMISS).performClick()
        waitForIdle()

        assertEquals(ToastStatus.Ended, handle.status)
    }

    @Test
    fun theActionRunsOnceAndTheToastGoes() = runComposeUiTest {
        var ran = 0
        host()
        val handle = center.show(Toast.Error(FIRST, ToastAction(SECOND) { ran++ }))
        waitForIdle()

        onNodeWithText(SECOND_TEXT).performClick()
        waitForIdle()

        assertEquals(1, ran)
        assertEquals(ToastStatus.Ended, handle.status)
    }

    @Test
    fun aRetryActionShowsItsIconAndAPlainActionShowsNone() = runComposeUiTest {
        host()
        center.show(Toast.Error(FIRST, ToastAction(SECOND, ToastActionIcon.Retry) {}))
        waitForIdle()
        assertEquals(1, onAllNodesWithTag(ACTION_ICON_TAG, useUnmergedTree = true).fetchSemanticsNodes().size)

        onNodeWithText(SECOND_TEXT).performClick()
        waitForIdle()
        center.show(Toast.Error(FIRST, ToastAction(SECOND) {}))
        waitForIdle()

        assertTrue(onAllNodesWithTag(ACTION_ICON_TAG, useUnmergedTree = true).fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun closeEndsAToastWithoutRunningItsAction() = runComposeUiTest {
        var ran = 0
        host()
        center.show(Toast.Warning(FIRST, ToastAction(SECOND) { ran++ }))
        waitForIdle()

        onNodeWithContentDescription(DISMISS).performClick()
        waitForIdle()

        assertEquals(0, ran)
        assertTrue(!isShown(FIRST_TEXT))
    }

    @Test
    fun anUndoOfferStaysAndItsUndoRunsOnce() = runComposeUiTest {
        var undone = 0
        host()
        center.show(Toast.Undo(FIRST, { undone++ }))
        waitForIdle()

        pass(60.seconds)
        onNodeWithText(UNDO).performClick()
        waitForIdle()

        assertEquals(1, undone)
        assertTrue(!isShown(FIRST_TEXT))
    }

    @Test
    fun theUndoOfferEndsWhenThePersonSwitches() = runComposeUiTest {
        host()
        center.show(Toast.Undo(FIRST, {}))
        waitForIdle()

        center.endUndoOffer()
        waitForIdle()

        assertTrue(!isShown(FIRST_TEXT))
    }

    @Test
    fun anErrorToastIsReadWithItsKind() = runComposeUiTest {
        host()
        center.show(Toast.Error(SECOND))
        waitForIdle()

        assertTrue(onAllNodes(hasContentDescription("Problem")).fetchSemanticsNodes().isNotEmpty())
    }

    @Test
    fun aPlainToastShowsAboveAnOpenActionToast() = runComposeUiTest {
        host()
        center.show(Toast.Error(FIRST))
        center.show(Toast.Confirmation(SECOND))
        waitForIdle()

        val plain = onNodeWithText(SECOND_TEXT).getBoundsInRoot()
        val action = onNodeWithText(FIRST_TEXT).getBoundsInRoot()
        assertTrue(plain.bottom <= action.top, "plain $plain is above action $action")
    }

    @Test
    fun theNextToastShowsWhenTheFirstEnds() = runComposeUiTest {
        host()
        center.show(Toast.Info(FIRST))
        val second = center.show(Toast.Info(SECOND))
        waitForIdle()
        assertEquals(ToastStatus.Waiting, second.status)

        pass(5.seconds)
        waitUntil { isShown(SECOND_TEXT) }

        assertEquals(ToastStatus.Showing, second.status)
    }
}

/** An accessibility service asking for at least [timeout] on everything. */
private class FakeAccessibility(private val timeout: Duration) : AccessibilityManager {
    override fun calculateRecommendedTimeoutMillis(
        originalTimeoutMillis: Long,
        containsIcons: Boolean,
        containsText: Boolean,
        containsControls: Boolean,
    ): Long = timeout.inWholeMilliseconds
}
