package com.raddware.flaremap

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.WindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.IntSize
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.navigation3.runtime.NavKey
import com.raddware.flaremap.core.designsystem.AppPaneRole
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.designsystem.AppWindowSizeProvider
import com.raddware.flaremap.core.designsystem.currentAppWindowSize
import com.raddware.flaremap.core.navigation.NavigationSnapshot
import com.raddware.flaremap.core.navigation.Navigator
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val TWO_PANES_DP = 1000
private const val HEIGHT_DP = 800

/**
 * L6 (proof slice `REVIEW.md`; ADR 0004, 2026-12-04 amendment): on two panes Escape closes the open detail wherever
 * focus is in the scene, through the back event, so `NavDisplay` goes back as for any back. A focused control that
 * uses Escape itself gets it first.
 */
@OptIn(ExperimentalTestApi::class)
class AppNavHostEscapeTest {
    private val navigator = EscapeNavigator()

    /** Each pop the host asked for, as the top it named and the size of the list it read (NAV-06). */
    private val named = mutableListOf<Pair<NavKey, Int>>()

    /** Every key event that reaches the outside of the host, which is where the desktop's built-in back route is. */
    private val reachedOutside = mutableListOf<KeyEvent>()

    /** NAV-06: the host's pop names the entry it read on top, so a second back queued before it runs pops nothing. */
    @Test
    fun theHostsPopNamesTheTopItRead() = runComposeUiTest {
        show(EscapeList, EscapeDetail)

        onNodeWithTag(DETAIL).requestFocus().performKeyInput { pressKey(Key.Escape) }
        waitForIdle()

        assertEquals(listOf<Pair<NavKey, Int>>(EscapeDetail to 3), named)
    }

    @Test
    fun escapeInTheDetailClosesIt() = runComposeUiTest {
        show(EscapeList, EscapeDetail)

        onNodeWithTag(DETAIL).requestFocus().performKeyInput { pressKey(Key.Escape) }
        waitForIdle()

        assertEquals(listOf(EscapeRoot, EscapeList), navigator.backStack.toList())
        onNodeWithTag(DETAIL).assertDoesNotExist()
    }

    @Test
    fun escapeInTheListClosesTheDetailBesideIt() = runComposeUiTest {
        show(EscapeList, EscapeDetail)

        onNodeWithTag(LIST).requestFocus().performKeyInput { pressKey(Key.Escape) }
        waitForIdle()

        assertEquals(listOf(EscapeRoot, EscapeList), navigator.backStack.toList())
    }

    @Test
    fun aFocusedControlThatUsesEscapeKeepsTheDetailOpen() = runComposeUiTest {
        show(EscapeList, EscapeDetail)

        onNodeWithTag(ESCAPE_EATER).requestFocus().performKeyInput { pressKey(Key.Escape) }
        waitForIdle()

        assertEquals(listOf(EscapeRoot, EscapeList, EscapeDetail), navigator.backStack.toList())
    }

    @Test
    fun withNoDetailOpenTheSceneLeavesEscapeAlone() = runComposeUiTest {
        show(EscapeList)

        onNodeWithTag(LIST).requestFocus().performKeyInput { pressKey(Key.Escape) }
        waitForIdle()

        assertEquals(listOf(EscapeRoot, EscapeList), navigator.backStack.toList())
    }

    @Test
    fun theEscapeTheSceneUsesNeverReachesOutsideIt() = runComposeUiTest {
        // On desktop, an Escape nothing used goes to Compose's own back route after the window's key listeners
        // (ADR 0004, 2026-12-04 amendment). The scene consumes the one it uses, so that route cannot go back again.
        show(EscapeList, EscapeDetail)

        onNodeWithTag(LIST).requestFocus().performKeyInput { pressKey(Key.Escape) }
        waitForIdle()

        assertEquals(listOf(EscapeRoot, EscapeList), navigator.backStack.toList())
        assertEquals(emptyList(), reachedOutside.filter(::isEscapeDown), "The used Escape reached the outside")
    }

    @Test
    fun escapeWhileADetailIsStillEnteringClosesIt() = runComposeUiTest {
        show(EscapeList, reducedMotion = false)
        onNodeWithTag(LIST).requestFocus()
        mainClock.autoAdvance = false

        navigator.navigate(EscapeDetail)
        repeat(FRAMES_INTO_MOTION) { mainClock.advanceTimeByFrame() }
        val entering = onNodeWithTag(DETAIL).getUnclippedBoundsInRoot().left.value
        assertTrue(entering > DETAIL_PANE_LEFT_DP, "The detail is still on its way in: $entering")
        onNodeWithTag(LIST).requestFocus().performKeyInput { pressKey(Key.Escape) }
        mainClock.autoAdvance = true
        waitForIdle()

        assertEquals(listOf(EscapeRoot, EscapeList), navigator.backStack.toList())
        onNodeWithTag(DETAIL).assertDoesNotExist()
    }

    /** Shows the root, then [routes] on top, at two panes, inside a recorder of the key events that leave the host. */
    private fun ComposeUiTest.show(vararg routes: NavKey, reducedMotion: Boolean = true) {
        routes.forEach(navigator::navigate)
        val owner = object : ViewModelStoreOwner {
            override val viewModelStore = ViewModelStore()
        }
        val window = TwoPaneWindow(density.density)
        setContent {
            AppTheme(darkTheme = false, reducedMotion = reducedMotion) {
                CompositionLocalProvider(LocalViewModelStoreOwner provides owner, LocalWindowInfo provides window) {
                    val recorder = Modifier.onKeyEvent { event ->
                        reachedOutside += event
                        false
                    }
                    AppWindowSizeProvider(currentAppWindowSize()) {
                        AppNavHost(
                            navigator = navigator,
                            goBackFrom = { route, size ->
                                named += route to size
                                navigator.goBackFrom(route, size)
                            },
                            modifier = recorder,
                        ) {
                            entry<EscapeRoot> { Box(Modifier.fillMaxSize()) }
                            entry<EscapeList>(metadata = AppPaneRole.list()) {
                                Box(Modifier.fillMaxSize().testTag(LIST).focusable())
                            }
                            entry<EscapeDetail>(metadata = AppPaneRole.detail()) {
                                Box(Modifier.fillMaxSize().testTag(DETAIL).focusable()) {
                                    Box(Modifier.testTag(ESCAPE_EATER).onKeyEvent(::eatsEscape).focusable())
                                }
                            }
                        }
                    }
                }
            }
        }
        waitForIdle()
    }

    private companion object {
        const val LIST = "list"
        const val DETAIL = "detail"
        const val ESCAPE_EATER = "escape-eater"
        const val FRAMES_INTO_MOTION = 3

        /** Where the detail pane starts in the test's 1024dp root (ADR 0004, 2026-12-04 amendment). */
        const val DETAIL_PANE_LEFT_DP = 352f
    }
}

private fun isEscapeDown(event: KeyEvent): Boolean = event.type == KeyEventType.KeyDown && event.key == Key.Escape

/** A control that uses Escape itself, as a text field or a menu may. */
private fun eatsEscape(event: KeyEvent): Boolean = isEscapeDown(event)

private data object EscapeRoot : NavKey

private data object EscapeList : NavKey

private data object EscapeDetail : NavKey

/** A back stack that starts at [EscapeRoot]. */
private class EscapeNavigator : Navigator {
    private val stack = mutableStateListOf<NavKey>(EscapeRoot)

    override val backStack: List<NavKey> get() = stack

    override val canGoBack: Boolean get() = stack.size > 1

    override fun navigate(route: NavKey) {
        stack += route
    }

    override fun goBack() {
        if (canGoBack) stack.removeAt(stack.lastIndex)
    }

    override fun snapshot(): NavigationSnapshot = NavigationSnapshot(listOf(stack.toList()))

    override fun restore(snapshot: NavigationSnapshot) {
        stack.clear()
        stack.addAll(snapshot.stacks.flatten())
    }
}

/** A window wide enough for two panes, in pixels at the test's density. */
private class TwoPaneWindow(density: Float) : WindowInfo {
    override val isWindowFocused: Boolean = true
    override val containerSize: IntSize = IntSize((TWO_PANES_DP * density).toInt(), (HEIGHT_DP * density).toInt())
}
