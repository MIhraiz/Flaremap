package com.raddware.flaremap

import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.WindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.onNodeWithTag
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

private const val WIDE_DP = 1000
private const val COMPACT_DP = 400
private const val MEDIUM_DP = 700
private const val HEIGHT_DP = 800

/** UI-09: the host reads the window once, gives it to every entry, and lays pane roles out as list and detail. */
class AppNavHostScenesTest {
    @Test
    fun aWideWindowShowsTheListBesideItsDetail() = runComposeUiTest {
        show(widthDp = WIDE_DP)

        onNodeWithTag(LIST).assertIsDisplayed()
        onNodeWithTag(DETAIL).assertIsDisplayed()
    }

    @Test
    fun aCompactWindowShowsOnlyTheDetail() = runComposeUiTest {
        show(widthDp = COMPACT_DP)

        onNodeWithTag(DETAIL).assertIsDisplayed()
        onNodeWithTag(LIST).assertDoesNotExist()
    }

    @Test
    fun aMediumWindowShowsOnlyTheDetail() = runComposeUiTest {
        // DESIGN_SYSTEM.md sections 9.3 and 10: one pane up to 839dp.
        show(widthDp = MEDIUM_DP)

        onNodeWithTag(DETAIL).assertIsDisplayed().assertTextEquals("Medium")
        onNodeWithTag(LIST).assertDoesNotExist()
    }

    @Test
    fun everyEntryReadsTheWindowSizeTheHostRead() = runComposeUiTest {
        show(widthDp = WIDE_DP)
        onNodeWithTag(DETAIL).assertTextEquals("Expanded")
    }

    @Test
    fun aCompactWindowIsCompactForTheEntries() = runComposeUiTest {
        show(widthDp = COMPACT_DP)
        onNodeWithTag(DETAIL).assertTextEquals("Compact")
    }

    private fun ComposeUiTest.show(widthDp: Int) {
        val navigator = TwoRouteNavigator()
        val owner = object : ViewModelStoreOwner {
            override val viewModelStore = ViewModelStore()
        }
        val window = FixedWindow(widthDp, density.density)
        setContent {
            CompositionLocalProvider(LocalViewModelStoreOwner provides owner, LocalWindowInfo provides window) {
                AppNavHost(navigator = navigator) {
                    entry<ListRoute>(metadata = AppPaneRole.list()) { BasicText("list", Modifier.testTag(LIST)) }
                    entry<DetailRoute>(metadata = AppPaneRole.detail()) {
                        BasicText(AppTheme.windowSize.name, Modifier.testTag(DETAIL))
                    }
                }
            }
        }
    }

    private companion object {
        const val LIST = "list"
        const val DETAIL = "detail"
    }
}

private data object ListRoute : NavKey

private data object DetailRoute : NavKey

/** A list with its detail open on top. */
private class TwoRouteNavigator : Navigator {
    private val stack = mutableStateListOf<NavKey>(ListRoute, DetailRoute)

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

/** A window of [widthDp] by [HEIGHT_DP], in pixels at the test's density. */
private class FixedWindow(widthDp: Int, density: Float) : WindowInfo {
    override val isWindowFocused: Boolean = true
    override val containerSize: IntSize = IntSize((widthDp * density).toInt(), (HEIGHT_DP * density).toInt())
}
