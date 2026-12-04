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
import com.raddware.flaremap.core.navigation.NavigationSnapshot
import com.raddware.flaremap.core.navigation.Navigator
import kotlin.test.Test
import kotlin.test.assertEquals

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

    /** Shows the root, then [routes] on top, at two panes. */
    private fun ComposeUiTest.show(vararg routes: NavKey) {
        routes.forEach(navigator::navigate)
        val owner = object : ViewModelStoreOwner {
            override val viewModelStore = ViewModelStore()
        }
        val window = TwoPaneWindow(density.density)
        setContent {
            AppTheme(darkTheme = false, reducedMotion = true) {
                CompositionLocalProvider(LocalViewModelStoreOwner provides owner, LocalWindowInfo provides window) {
                    AppNavHost(navigator = navigator) {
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
        waitForIdle()
    }

    private companion object {
        const val LIST = "list"
        const val DETAIL = "detail"
        const val ESCAPE_EATER = "escape-eater"
    }
}

/** A control that uses Escape itself, as a text field or a menu may. */
private fun eatsEscape(event: KeyEvent): Boolean = event.type == KeyEventType.KeyDown && event.key == Key.Escape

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

    override fun snapshot(): NavigationSnapshot = NavigationSnapshot(stack.toList())

    override fun restore(snapshot: NavigationSnapshot) {
        stack.clear()
        stack.addAll(snapshot.stack)
    }
}

/** A window wide enough for two panes, in pixels at the test's density. */
private class TwoPaneWindow(density: Float) : WindowInfo {
    override val isWindowFocused: Boolean = true
    override val containerSize: IntSize = IntSize((TWO_PANES_DP * density).toInt(), (HEIGHT_DP * density).toInt())
}
