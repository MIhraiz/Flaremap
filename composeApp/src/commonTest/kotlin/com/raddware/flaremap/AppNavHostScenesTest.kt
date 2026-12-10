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
import com.raddware.flaremap.core.designsystem.AppWindowSizeProvider
import com.raddware.flaremap.core.designsystem.currentAppWindowSize
import com.raddware.flaremap.core.designsystem.isListBesideDetail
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

    @Test
    fun aListWithNoDetailOpenHasItsPlaceholderBesideIt() = runComposeUiTest {
        val navigator = show(widthDp = WIDE_DP)

        onNodeWithTag(PLACEHOLDER).assertDoesNotExist()
        navigator.goBack()
        waitForIdle()
        onNodeWithTag(PLACEHOLDER).assertIsDisplayed()
        onNodeWithTag(LIST).assertIsDisplayed()

        navigator.navigate(DetailRoute)
        waitForIdle()
        onNodeWithTag(PLACEHOLDER).assertDoesNotExist()
    }

    @Test
    fun aCompactWindowShowsNoPlaceholder() = runComposeUiTest {
        val navigator = show(widthDp = COMPACT_DP)
        navigator.goBack()
        waitForIdle()

        onNodeWithTag(LIST).assertIsDisplayed()
        onNodeWithTag(PLACEHOLDER).assertDoesNotExist()
    }

    @Test
    fun aListBesideTheDetailPaneKnowsItWithOrWithoutADetail() = runComposeUiTest {
        val navigator = show(widthDp = WIDE_DP)

        onNodeWithTag(LIST).assertTextEquals("beside: true")
        navigator.goBack()
        waitForIdle()
        onNodeWithTag(LIST).assertTextEquals("beside: true")
    }

    @Test
    fun aListInACompactWindowIsNotBesideADetail() = runComposeUiTest {
        val navigator = show(widthDp = COMPACT_DP)
        navigator.goBack()
        waitForIdle()

        onNodeWithTag(LIST).assertTextEquals("beside: false")
    }

    @Test
    fun aListInAMediumWindowIsNotBesideADetail() = runComposeUiTest {
        // One pane up to 839dp (DESIGN_SYSTEM.md section 10).
        val navigator = show(widthDp = MEDIUM_DP)
        navigator.goBack()
        waitForIdle()

        onNodeWithTag(LIST).assertTextEquals("beside: false")
    }

    @Test
    fun theDetailBesideTheListIsNotTheList() = runComposeUiTest {
        show(widthDp = WIDE_DP, detailReadsBeside = true)

        onNodeWithTag(DETAIL).assertTextEquals("beside: false")
    }

    private fun ComposeUiTest.show(widthDp: Int, detailReadsBeside: Boolean = false): TwoRouteNavigator {
        val navigator = TwoRouteNavigator()
        val owner = object : ViewModelStoreOwner {
            override val viewModelStore = ViewModelStore()
        }
        val window = FixedWindow(widthDp, density.density)
        setContent {
            CompositionLocalProvider(LocalViewModelStoreOwner provides owner, LocalWindowInfo provides window) {
                AppWindowSizeProvider(currentAppWindowSize()) {
                    AppNavHost(navigator = navigator) {
                        val placeholder = AppPaneRole.list { BasicText("Pick an item", Modifier.testTag(PLACEHOLDER)) }
                        entry<ListRoute>(metadata = placeholder) {
                            BasicText("beside: ${isListBesideDetail()}", Modifier.testTag(LIST))
                        }
                        entry<DetailRoute>(metadata = AppPaneRole.detail()) {
                            val beside = "beside: ${isListBesideDetail()}"
                            BasicText(
                                if (detailReadsBeside) beside else AppTheme.windowSize.name,
                                Modifier.testTag(DETAIL),
                            )
                        }
                    }
                }
            }
        }
        return navigator
    }

    private companion object {
        const val LIST = "list"
        const val DETAIL = "detail"
        const val PLACEHOLDER = "placeholder"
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

    override fun snapshot(): NavigationSnapshot = NavigationSnapshot(listOf(stack.toList()))

    override fun restore(snapshot: NavigationSnapshot) {
        stack.clear()
        stack.addAll(snapshot.stacks.flatten())
    }
}

/** A window of [widthDp] by [HEIGHT_DP], in pixels at the test's density. */
private class FixedWindow(widthDp: Int, density: Float) : WindowInfo {
    override val isWindowFocused: Boolean = true
    override val containerSize: IntSize = IntSize((widthDp * density).toInt(), (HEIGHT_DP * density).toInt())
}
