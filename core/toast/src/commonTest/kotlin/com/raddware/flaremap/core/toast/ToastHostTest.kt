package com.raddware.flaremap.core.toast

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.AccessibilityManager
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.filterToOne
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.localization.AppLanguage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TestTimeSource

/** Two senders' texts the tests find on screen, as a message or as an action's label. */
private val FIRST = TestText("Entry saved", "تم حفظ الإدخال")
private val SECOND = TestText("Try again", "حاول مجددًا")

/** Four messages for a full stack and one waiting, the oldest first. */
private val STACK = listOf(
    TestText("Entry saved", "تم حفظ الإدخال"),
    TestText("Entry moved", "نُقل الإدخال"),
    TestText("Entry copied", "نُسخ الإدخال"),
    TestText("Entry shared", "شورك الإدخال"),
)

private val FIRST_TEXT = FIRST.english
private val SECOND_TEXT = SECOND.english
private val DISMISS = EnglishToastStrings.dismiss
private val UNDO = EnglishToastStrings.undo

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

    private fun ComposeUiTest.isSaid(text: String) =
        onAllNodes(hasContentDescription(text)).fetchSemanticsNodes().isNotEmpty()

    /** The message, the action, the close button and the spoken kind of an Error with an action, all in [language]. */
    private fun ComposeUiTest.assertTexts(language: AppLanguage) {
        val other = AppLanguage.entries.single { it != language }
        assertTrue(isShown(FIRST.resolve(language)), "message in $language")
        assertTrue(isShown(SECOND.resolve(language)), "action in $language")
        assertTrue(isSaid(toastStrings(language).dismiss), "close button in $language")
        assertTrue(isSaid(toastStrings(language).problem), "spoken kind in $language")
        assertTrue(!isShown(FIRST.resolve(other)), "no message in $other")
        assertTrue(!isShown(SECOND.resolve(other)), "no action in $other")
        assertTrue(!isSaid(toastStrings(other).dismiss), "no close button in $other")
        assertTrue(!isSaid(toastStrings(other).problem), "no spoken kind in $other")
    }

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

        assertTrue(onAllNodes(hasContentDescription(EnglishToastStrings.problem)).fetchSemanticsNodes().isNotEmpty())
    }

    @Test
    fun theSelectorGivesEachLanguageItsOwnObject() {
        assertSame(EnglishToastStrings, toastStrings(AppLanguage.English))
        assertSame(ArabicToastStrings, toastStrings(AppLanguage.Arabic))
    }

    /** ADR 0011 amendment: the host resolves every text when it draws, so a toast on screen follows the language. */
    @Test
    fun aShownToastChangesLanguageWithTheApp() = runComposeUiTest {
        var language by mutableStateOf(AppLanguage.English)
        setContent { AppTheme(language = language) { ToastHost(center) } }
        center.show(Toast.Error(FIRST, ToastAction(SECOND) {}))
        waitForIdle()
        assertTexts(AppLanguage.English)

        language = AppLanguage.Arabic
        waitForIdle()
        assertTexts(AppLanguage.Arabic)

        language = AppLanguage.English
        waitForIdle()
        assertTexts(AppLanguage.English)
    }

    @Test
    fun anUndoOfferChangesLanguageWithTheApp() = runComposeUiTest {
        var language by mutableStateOf(AppLanguage.Arabic)
        setContent { AppTheme(language = language) { ToastHost(center) } }
        center.show(Toast.Undo(SECOND, {}))
        waitForIdle()
        assertTrue(isShown(ArabicToastStrings.undo) && isShown(SECOND.arabic))
        assertTrue(!isShown(EnglishToastStrings.undo))

        language = AppLanguage.English
        waitForIdle()

        assertTrue(isShown(EnglishToastStrings.undo) && isShown(SECOND.english))
        assertTrue(!isShown(ArabicToastStrings.undo))
    }

    /** A language change redraws the toast but does not give it a new time on screen. */
    @Test
    fun aLanguageChangeKeepsTheToastsTime() = runComposeUiTest {
        var language by mutableStateOf(AppLanguage.English)
        setContent { AppTheme(language = language) { ToastHost(center) } }
        center.show(Toast.Info(FIRST))
        waitForIdle()

        pass(3.seconds)
        language = AppLanguage.Arabic
        waitForIdle()
        assertTrue(isShown(FIRST.arabic))
        pass(2.seconds)

        waitUntil { !isShown(FIRST.arabic) }
    }

    // ADR 0011, "toasts stack": the host draws the stack and reports room after every layout (rules 10 to 15).

    /** Rules 10 and 11: the host reports room after each layout, so three show, the newest on top, and a 4th waits. */
    @Test
    fun threeToastsStackWithTheNewestOnTopAndAFourthWaits() = runComposeUiTest {
        host()
        val handles = STACK.map { center.show(Toast.Error(it)) }
        waitForIdle()

        assertEquals(List(3) { ToastStatus.Showing } + ToastStatus.Waiting, handles.map { it.status })
        val tops = STACK.take(3).map { onNodeWithText(it.english).getBoundsInRoot() }
        assertTrue(tops[2].bottom < tops[1].top && tops[1].bottom < tops[0].top, "newest on top: $tops")
        assertTrue(!isShown(STACK[3].english), "a waiting toast is not on screen")
    }

    /** Rules 3 and 10: when one ends, the host's report on the new stack brings the waiting toast forward, on top. */
    @Test
    fun aWaitingToastComesForwardOnTopWhenOneEnds() = runComposeUiTest {
        host()
        val handles = STACK.map { center.show(Toast.Error(it)) }
        waitForIdle()

        handles[1].dismiss()
        waitForIdle()

        assertEquals(ToastStatus.Showing, handles[3].status)
        val newest = onNodeWithText(STACK[3].english).getBoundsInRoot()
        val previous = onNodeWithText(STACK[2].english).getBoundsInRoot()
        assertTrue(newest.bottom < previous.top, "the toast that came forward is on top")
    }

    /** Rule 15: each toast is its own polite live region; closing up keeps the others' nodes, so none is read again. */
    @Test
    fun eachToastIsItsOwnLiveRegionAndClosingUpKeepsTheOthers() = runComposeUiTest {
        host()
        val handles = STACK.take(3).map { center.show(Toast.Error(it)) }
        waitForIdle()
        val liveRegions = onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion))
        assertEquals(3, liveRegions.fetchSemanticsNodes().size)
        val others = listOf(STACK[0], STACK[2])
        val nodes = others.map { onNodeWithText(it.english).fetchSemanticsNode().id }

        handles[1].dismiss()
        waitForIdle()

        assertEquals(nodes, others.map { onNodeWithText(it.english).fetchSemanticsNode().id })
    }

    /** Escape in a stack: it closes the toast whose control has focus, and only that one. */
    @Test
    fun escapeOnTheMiddleToastsControlEndsThatToastOnly() = runComposeUiTest {
        host()
        val handles = STACK.take(3).map { center.show(Toast.Error(it)) }
        waitForIdle()
        val closes = onAllNodesWithContentDescription(DISMISS)
        val middle = closes.fetchSemanticsNodes().sortedBy { it.boundsInRoot.top }[1].id
        val middleClose = closes.filterToOne(SemanticsMatcher("node $middle") { it.id == middle })

        middleClose.requestFocus().performKeyInput { pressKey(Key.Escape) }
        waitForIdle()

        assertEquals(ToastStatus.Showing, handles[0].status)
        assertEquals(ToastStatus.Ended, handles[1].status)
        assertEquals(ToastStatus.Showing, handles[2].status)
        assertTrue(!isShown(STACK[1].english))
    }

    /** Rule 5 (S605): hovering one toast pauses its timer only; the one under it still times out. */
    @Test
    fun hoveringOneToastPausesItsTimerOnly() = runComposeUiTest {
        host()
        val older = center.show(Toast.Info(FIRST))
        val newer = center.show(Toast.Info(SECOND))
        waitForIdle()
        assertEquals(ToastStatus.Showing, newer.status)

        onNodeWithText(SECOND_TEXT, useUnmergedTree = true).performMouseInput { moveTo(center) }
        waitForIdle()
        pass(5.seconds)

        assertEquals(ToastStatus.Ended, older.status)
        assertEquals(ToastStatus.Showing, newer.status)
    }

    @Test
    fun aFourthToastShowsWhenTheFirstTimesOut() = runComposeUiTest {
        host()
        val handles = STACK.map { center.show(Toast.Info(it)) }
        waitForIdle()
        assertEquals(ToastStatus.Waiting, handles[3].status)

        pass(5.seconds)
        waitUntil { isShown(STACK[3].english) }

        assertEquals(ToastStatus.Showing, handles[3].status)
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
