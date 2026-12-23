package com.raddware.flaremap

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.KeyInjectionScope
import androidx.compose.ui.test.assertAll
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.navigation3.runtime.NavKey
import com.raddware.flaremap.feature.checkin.api.CheckInRoute
import com.raddware.flaremap.feature.illnesses.api.IllnessesRoute
import com.raddware.flaremap.feature.insights.api.InsightsRoute
import org.koin.core.Koin
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The window's shortcut handler, [handleShellShortcut], on the real graph (plan S6). The desktop entry gives it to its
 * window as the preview key handler, which a test host does not have. A focusable box beside the app stands for the
 * window: the keys go to it, so none of the app's screens holds the focus, as at the window.
 */
@OptIn(ExperimentalTestApi::class)
class DesktopShortcutsTest {
    private lateinit var koin: Koin

    /** Each key press the window handler saw, and whether it used it. */
    private val used = mutableListOf<Pair<Key, Boolean>>()

    @BeforeTest
    fun start() {
        koin = startTestApp()
    }

    @AfterTest
    fun stop() {
        stopTestApp()
    }

    private fun withApp(block: ComposeUiTest.() -> Unit) = runComposeUiTest {
        val owner = object : ViewModelStoreOwner {
            override val viewModelStore = ViewModelStore()
        }
        val focus = FocusRequester()
        koin.seedPerson()
        koin = restartTestApp()
        setContent {
            CompositionLocalProvider(LocalViewModelStoreOwner provides owner) {
                Column(Modifier.fillMaxSize()) {
                    val window = Modifier.onPreviewKeyEvent { event ->
                        handleShellShortcut(event).also { handled ->
                            if (event.type == KeyEventType.KeyDown) used += event.key to handled
                        }
                    }
                    Box(window.focusRequester(focus).focusable().testTag(WINDOW))
                    App()
                }
            }
        }
        untilReady()
        runOnIdle { focus.requestFocus() }
        block()
    }

    private val windowFocus = FocusRequester()

    private fun withWrappedApp(block: ComposeUiTest.() -> Unit) = runComposeUiTest {
        koin.seedPerson()
        koin = restartTestApp()
        val owner = object : ViewModelStoreOwner {
            override val viewModelStore = ViewModelStore()
        }
        setContent {
            CompositionLocalProvider(LocalViewModelStoreOwner provides owner) {
                Box(Modifier.onPreviewKeyEvent { event -> handleShellShortcut(event) }) {
                    Column {
                        Box(Modifier.focusRequester(windowFocus).focusable().testTag(WINDOW))
                        App()
                    }
                }
            }
        }
        untilReady()
        block()
    }

    /** The app's first frame waits for the start-up read of the settings and of the start. */
    private fun ComposeUiTest.untilReady() {
        waitUntil(timeoutMillis = WAIT_MILLIS) { koin.isAppShown() }
    }

    private fun KeyInjectionScope.pressWith(key: Key) {
        keyDown(Key.CtrlLeft)
        keyDown(key)
        keyUp(key)
        keyUp(Key.CtrlLeft)
    }

    private fun ComposeUiTest.press(key: Key, held: List<Key> = emptyList()) {
        onNodeWithTag(WINDOW).performKeyInput {
            held.forEach { keyDown(it) }
            keyDown(key)
            keyUp(key)
            held.reversed().forEach { keyUp(it) }
        }
    }

    private fun ComposeUiTest.untilDestination(root: NavKey) {
        val navigator = koin.get<AppNavigator>()
        waitUntil(timeoutMillis = WAIT_MILLIS) { navigator.activeDestination.value == root }
    }

    @Test
    fun theHandlerUsesAShortcutAndLeavesEveryOtherKeyAlone() = withApp {
        press(Key.Two, listOf(Key.CtrlLeft))
        press(Key.Four, listOf(Key.CtrlLeft))
        press(Key.Two)
        press(Key.Two, listOf(Key.CtrlLeft, Key.AltLeft))

        val digits = used.filter { (key, _) -> key == Key.Two || key == Key.Four }
        assertEquals(listOf(Key.Two to true, Key.Four to false, Key.Two to false, Key.Two to false), digits)
    }

    /**
     * The handler on a box around the app, as the window holds it. The focus is in a control of the first screen and
     * the key reaches the handler through it; the screen leaves, the control and its focus with it, and the keys still
     * work on the window, which a test host stands in for with a box that holds the focus.
     */
    @Test
    fun aShortcutWorksAfterTheScreenThatHadTheFocusHasLeft() = withWrappedApp {
        repeat(MAX_TABS) {
            if (onAllNodes(isFocused() and hasClickAction()).fetchSemanticsNodes().isEmpty()) {
                onNodeWithTag(WINDOW).performKeyInput {
                    keyDown(Key.Tab)
                    keyUp(Key.Tab)
                }
                waitForIdle()
            }
        }
        onAllNodes(isFocused() and hasClickAction())[0].performKeyInput { pressWith(Key.Two) }
        untilDestination(IllnessesRoute)
        waitForIdle()
        assertEquals(0, onAllNodes(isFocused() and hasClickAction()).fetchSemanticsNodes().size)

        runOnIdle { windowFocus.requestFocus() }
        onNodeWithTag(WINDOW).performKeyInput { pressWith(Key.Three) }
        untilDestination(InsightsRoute)
    }

    /** Nothing is focused, as when the window has just opened: the box beside the app stands for the window. */
    @Test
    fun aShortcutWorksWithNothingFocused() = withApp {
        press(Key.Two, listOf(Key.CtrlLeft))
        untilDestination(IllnessesRoute)
        press(Key.Three, listOf(Key.CtrlLeft))
        untilDestination(InsightsRoute)
        press(Key.N, listOf(Key.CtrlLeft))
        val navigator = koin.get<AppNavigator>()
        waitUntil(timeoutMillis = WAIT_MILLIS) { navigator.backStackFlow.value.lastOrNull() is CheckInRoute }

        assertEquals(1, navigator.backStackFlow.value.count { it is CheckInRoute })
    }

    /** The check-in's pane takes the focus as it opens, so the handler is around the app, as the window holds it. */
    @Test
    fun theQuickLogInTwoDestinationsKeepsTwoCheckIns() = withWrappedApp {
        val navigator = koin.get<AppNavigator>()
        runOnIdle { windowFocus.requestFocus() }
        press(Key.N, listOf(Key.CtrlLeft))
        waitUntil(timeoutMillis = WAIT_MILLIS) { navigator.backStackFlow.value.lastOrNull() is CheckInRoute }
        press(Key.Two, listOf(Key.CtrlLeft))
        untilDestination(IllnessesRoute)
        // The pane that had the focus has left with it, and the window holds the keys again.
        runOnIdle { windowFocus.requestFocus() }
        press(Key.N, listOf(Key.CtrlLeft))
        waitUntil(timeoutMillis = WAIT_MILLIS) { navigator.backStackFlow.value.count { it is CheckInRoute } == 2 }

        assertEquals(listOf(0, 1), navigator.backStackFlow.value.filterIsInstance<CheckInRoute>().map { it.opening })
        assertEquals(IllnessesRoute, navigator.activeDestination.value)
    }

    /** The root takes no focus of its own: Tab from the window's box goes to a control of the app only. */
    @Test
    fun tabNeverStopsOnAnythingThatIsNotAControl() = withApp {
        onRoot().performKeyInput {
            keyDown(Key.Tab)
            keyUp(Key.Tab)
        }
        waitForIdle()

        val focused = onAllNodes(isFocused()).fetchSemanticsNodes()
        assertTrue(focused.isNotEmpty())
        onAllNodes(isFocused() and !hasTestTag(WINDOW)).assertAll(hasClickAction() or hasSetTextAction())
    }

    private companion object {
        const val WINDOW = "window"
        const val WAIT_MILLIS = 5_000L
        const val MAX_TABS = 4
    }
}
