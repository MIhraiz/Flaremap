package com.raddware.flaremap

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.WindowInfo
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.IntSize
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.navigation3.runtime.NavKey
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.designsystem.AppWindowSizeProvider
import com.raddware.flaremap.core.designsystem.currentAppWindowSize
import com.raddware.flaremap.core.navigation.NavigationSnapshot
import com.raddware.flaremap.feature.demo.api.DemoListRoute
import com.raddware.flaremap.feature.demo.impl.demoEntries
import com.raddware.flaremap.feature.demodetail.api.DemoDetailRoute
import com.raddware.flaremap.feature.demodetail.impl.demoDetailEntries
import com.raddware.flaremap.feature.today.impl.todayEntries
import org.koin.core.Koin
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

private const val WIDE_DP = 1000
private const val COMPACT_DP = 400
private const val HEIGHT_DP = 800

/** Frames into a one-pane push with full motion: both the list and the detail are still drawn. */
private const val PUSH_FRAMES = 5

/**
 * The proof list's selected row on the app's own graph and entries (C34 step 20; ADR 0010, decision 1): on two panes
 * the pill names the item whose detail is open, which is the top route, through opening, Back and a restored stack;
 * on one pane there is no pill. The item the detail pane shows is the one named in its top bar's heading (step 21).
 */
class DemoListSelectionTest {
    private lateinit var koin: Koin

    @BeforeTest
    fun start() {
        koin = startTestApp()
    }

    @AfterTest
    fun stop() {
        stopTestApp()
    }

    @Test
    fun aRestoredStackSelectsTheRowOfTheOpenItem() = runComposeUiTest {
        val navigator = show(WIDE_DP, StartRoute, DemoListRoute, DemoDetailRoute(itemId = "3"))

        assertSelected(CEDAR)
        assertDetailShows(CEDAR)
        assertEquals(DemoDetailRoute(itemId = "3"), navigator.backStackFlow.value.last())
    }

    @Test
    fun openingARowSelectsItAndOpeningAnotherMovesThePill() = runComposeUiTest {
        val navigator = show(WIDE_DP, StartRoute, DemoListRoute)
        waitUntil { onAllNodes(hasText(BIRCH, substring = true)).fetchSemanticsNodes().isNotEmpty() }
        onAllNodes(isSelected()).assertCountEquals(0)

        onNodeWithText(BIRCH, substring = true).performClick()
        waitForIdle()
        assertSelected(BIRCH)
        assertDetailShows(BIRCH)
        assertEquals(DemoDetailRoute(itemId = "2"), navigator.backStackFlow.value.last())

        onNodeWithText(AMBER, substring = true).performClick()
        waitForIdle()
        assertSelected(AMBER)
        assertDetailShows(AMBER)
        val opened = listOf(StartRoute, DemoListRoute, DemoDetailRoute(itemId = "1"))
        assertEquals(opened, navigator.backStack.toList())
    }

    @Test
    fun backClearsThePillAndShowsThePlaceholder() = runComposeUiTest {
        val navigator = show(WIDE_DP, StartRoute, DemoListRoute, DemoDetailRoute(itemId = "3"))
        assertSelected(CEDAR)

        navigator.goBack()
        waitForIdle()

        onNode(hasText(CEDAR, substring = true) and hasClickAction()).assertIsDisplayed()
        onAllNodes(isHeading() and hasText(CEDAR)).assertCountEquals(0)
        onAllNodes(isSelected()).assertCountEquals(0)
        onNodeWithText(PICK_AN_ITEM).assertIsDisplayed()
    }

    /**
     * Part of the way into the one-pane push the list is still drawn while its detail is already open, so the list's
     * State carries the open item; still no row is selected, because the list is not beside a detail.
     */
    @Test
    fun onOnePaneNoRowIsSelectedWhileTheDetailPushesIn() = runComposeUiTest {
        val navigator = show(COMPACT_DP, StartRoute, DemoListRoute, reducedMotion = false)
        waitUntil { onAllNodes(hasText(BIRCH, substring = true)).fetchSemanticsNodes().isNotEmpty() }
        mainClock.autoAdvance = false

        onNodeWithText(BIRCH, substring = true).performClick()
        repeat(PUSH_FRAMES) { mainClock.advanceTimeByFrame() }

        assertEquals(DemoDetailRoute(itemId = "2"), navigator.backStackFlow.value.last())
        // The list is still drawn: Birch's row, not the detail's name.
        onNode(hasText(BIRCH, substring = true) and hasClickAction()).assertExists()
        onAllNodes(isSelected()).assertCountEquals(0)
        onNodeWithText(PICK_AN_ITEM).assertDoesNotExist()
    }

    /** One row is selected, the row of [title]. */
    private fun ComposeUiTest.assertSelected(title: String) {
        waitUntil { onAllNodes(isSelected()).fetchSemanticsNodes().isNotEmpty() }
        onAllNodes(isSelected()).assertCountEquals(1)
        onAllNodes(isSelected() and hasText(title, substring = true)).assertCountEquals(1)
    }

    /** The detail pane's top bar names [title], and no other item. */
    private fun ComposeUiTest.assertDetailShows(title: String) {
        waitUntil { onAllNodes(isHeading() and hasText(title)).fetchSemanticsNodes().isNotEmpty() }
        onAllNodes(isHeading() and hasText(title)).assertCountEquals(1)
        onAllNodes(isHeading() and hasText(SAMPLE, substring = true)).assertCountEquals(1)
    }

    /** The app's host with the proof slice's entries over [stack], in a window [widthDp] wide. */
    private fun ComposeUiTest.show(widthDp: Int, vararg stack: NavKey, reducedMotion: Boolean = true): AppNavigator {
        val navigator = koin.get<AppNavigator>()
        navigator.restore(NavigationSnapshot(listOf(stack.toList())))
        val owner = object : ViewModelStoreOwner {
            override val viewModelStore = ViewModelStore()
        }
        val window = SelectionTestWindow(widthDp, density.density)
        setContent {
            CompositionLocalProvider(LocalViewModelStoreOwner provides owner, LocalWindowInfo provides window) {
                AppTheme(darkTheme = false, reducedMotion = reducedMotion) {
                    AppWindowSizeProvider(currentAppWindowSize()) {
                        AppNavHost(navigator = navigator, goBackFrom = navigator::goBackFrom) {
                            todayEntries()
                            demoEntries()
                            demoDetailEntries()
                        }
                    }
                }
            }
        }
        waitForIdle()
        return navigator
    }

    private companion object {
        // The sample source's names for ids 1 to 3 (REVIEW.md L1), and the placeholder's words in English.
        const val AMBER = "Amber sample"
        const val BIRCH = "Birch sample"
        const val CEDAR = "Cedar sample"
        const val PICK_AN_ITEM = "Pick an item"
        const val SAMPLE = "sample"
    }
}

/** A window of [widthDp] by [HEIGHT_DP], in pixels at the test's density. */
private class SelectionTestWindow(widthDp: Int, density: Float) : WindowInfo {
    override val isWindowFocused: Boolean = true
    override val containerSize: IntSize = IntSize((widthDp * density).toInt(), (HEIGHT_DP * density).toInt())
}
