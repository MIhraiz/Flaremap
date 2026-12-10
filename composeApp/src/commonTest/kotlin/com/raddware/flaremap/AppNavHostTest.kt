package com.raddware.flaremap

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.raddware.flaremap.core.common.AppDispatchers
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.designsystem.AppWindowSizeProvider
import com.raddware.flaremap.core.designsystem.currentAppWindowSize
import com.raddware.flaremap.core.navigation.NavigationSnapshot
import com.raddware.flaremap.core.navigation.Navigator
import com.raddware.flaremap.feature.checkin.api.CheckInRoute
import com.raddware.flaremap.feature.demo.api.DemoListRoute
import com.raddware.flaremap.feature.illnesses.api.IllnessesRoute
import com.raddware.flaremap.feature.today.api.TodayRoute
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Runnable
import kotlin.coroutines.CoroutineContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AppNavHostTest {
    private val navigator = SnapshotNavigator(First)
    private val cleared = mutableListOf<String>()

    @Test
    fun showsTheRouteOnTopOfTheStack() = runComposeUiTest {
        show()

        onNodeWithTag(FIRST).assertIsDisplayed()

        navigator.navigate(Second(id = "2"))

        onNodeWithTag(SECOND).assertIsDisplayed()
        onNodeWithTag(FIRST).assertDoesNotExist()
    }

    @Test
    fun withFullMotionTheNewRoutePushesTheOldOnePastTheStartEdge() = runComposeUiTest {
        show(reducedMotion = false)
        mainClock.autoAdvance = false

        navigator.navigate(Second(id = "2"))
        repeat(FRAMES_INTO_TRANSITION) { mainClock.advanceTimeByFrame() }

        assertMovingIn(SECOND, fromEnd = true, layoutDirection = LayoutDirection.Ltr)
        assertMovingIn(FIRST, fromEnd = false, layoutDirection = LayoutDirection.Ltr)
        assertSettlesOn(SECOND, gone = FIRST)
    }

    @Test
    fun withFullMotionGoingBackPushesTheOtherWay() = runComposeUiTest {
        show(reducedMotion = false)
        navigator.navigate(Second(id = "2"))
        waitForIdle()
        mainClock.autoAdvance = false

        navigator.goBack()
        repeat(FRAMES_INTO_TRANSITION) { mainClock.advanceTimeByFrame() }

        assertMovingIn(FIRST, fromEnd = false, layoutDirection = LayoutDirection.Ltr)
        assertMovingIn(SECOND, fromEnd = true, layoutDirection = LayoutDirection.Ltr)
        assertSettlesOn(FIRST, gone = SECOND)
    }

    @Test
    fun rightToLeftThePushComesFromTheLeft() = runComposeUiTest {
        show(reducedMotion = false, layoutDirection = LayoutDirection.Rtl)
        mainClock.autoAdvance = false

        navigator.navigate(Second(id = "2"))
        repeat(FRAMES_INTO_TRANSITION) { mainClock.advanceTimeByFrame() }

        assertMovingIn(SECOND, fromEnd = true, layoutDirection = LayoutDirection.Rtl)
        assertMovingIn(FIRST, fromEnd = false, layoutDirection = LayoutDirection.Rtl)
        assertSettlesOn(SECOND, gone = FIRST)
    }

    @Test
    fun withReducedMotionTheRoutesCrossFadeWithoutMoving() = runComposeUiTest {
        show(reducedMotion = true)
        mainClock.autoAdvance = false

        navigator.navigate(Second(id = "2"))
        repeat(FRAMES_INTO_TRANSITION) { mainClock.advanceTimeByFrame() }

        // Both are still shown, one fading in and one fading out, and neither has moved. Without a transition the old
        // route would be gone by now.
        assertEquals(0f, leftOf(SECOND), "The new route stays in place")
        assertEquals(0f, leftOf(FIRST), "The old route stays in place")
        assertSettlesOn(SECOND, gone = FIRST)

        mainClock.autoAdvance = false
        navigator.goBack()
        repeat(FRAMES_INTO_TRANSITION) { mainClock.advanceTimeByFrame() }

        assertEquals(0f, leftOf(FIRST), "Back: the route below stays in place")
        assertEquals(0f, leftOf(SECOND), "Back: the closed route stays in place")
        assertSettlesOn(FIRST, gone = SECOND)
    }

    @Test
    fun theViewModelOfAnEntryIsClearedWhenTheEntryLeavesTheStack() = runComposeUiTest {
        show()
        navigator.navigate(Second(id = "2"))
        onNodeWithTag(SECOND).assertIsDisplayed()
        assertEquals(emptyList(), cleared)

        navigator.goBack()

        onNodeWithTag(FIRST).assertIsDisplayed()
        runOnIdle { assertEquals(listOf("2"), cleared) }
    }

    @Test
    fun theSavedStateOfAnEntryOutlivesAnEntryShownOnTopOfIt() = runComposeUiTest {
        show()
        onNodeWithTag(FIRST).performClick().assertTextEquals("1")

        navigator.navigate(Second(id = "2"))
        onNodeWithTag(SECOND).assertIsDisplayed()
        navigator.goBack()

        onNodeWithTag(FIRST).assertTextEquals("1")
    }

    @Test
    fun theHostFollowsTheAppNavigatorBecauseItsStackIsSnapshotState() = runComposeUiTest {
        val appNavigator = AppNavigator(ImmediateMainDispatchers)
        show(appNavigator) {
            entry<DemoListRoute> { BasicText("root", Modifier.testTag(FIRST)) }
            entry<TestDetailRoute> { route -> BasicText(route.itemId, Modifier.testTag(SECOND)) }
        }
        onNodeWithTag(FIRST).assertIsDisplayed()

        appNavigator.navigate(TestDetailRoute(itemId = "2"))

        onNodeWithTag(SECOND).assertTextEquals("2")

        appNavigator.goBack()

        onNodeWithTag(FIRST).assertIsDisplayed()
    }

    /** ADR 0004, amendment of 2026-12-05: the stacks of destinations the user left are kept in the host's list. */
    @Test
    fun anEntryOfADestinationSwitchedAwayFromKeepsItsStateAndViewModelUntilItsStackIsDropped() = runComposeUiTest {
        val appNavigator = AppNavigator(ImmediateMainDispatchers)
        show(appNavigator) {
            entry<DemoListRoute> { BasicText("root", Modifier.fillMaxSize().testTag(FIRST)) }
            entry<TestDetailRoute> { route ->
                viewModel(key = route.itemId) { RecordingViewModel(route.itemId, cleared) }
                var taps by rememberSaveable { mutableIntStateOf(0) }
                BasicText("${route.itemId}: $taps", Modifier.fillMaxSize().testTag(SECOND).clickable { taps++ })
            }
        }
        appNavigator.switchTo(TestDetailRoute(itemId = "a"))
        onNodeWithTag(SECOND).performClick().assertTextEquals("a: 1")

        appNavigator.switchTo(TestDetailRoute(itemId = "b"))
        onNodeWithTag(SECOND).assertTextEquals("b: 0")
        appNavigator.switchTo(TestDetailRoute(itemId = "a"))

        onNodeWithTag(SECOND).assertTextEquals("a: 1")
        runOnIdle { assertEquals(emptyList(), cleared) }

        appNavigator.goBack()

        onNodeWithTag(FIRST).assertIsDisplayed()
        runOnIdle { assertEquals(setOf("a", "b"), cleared.toSet()) }
    }

    /**
     * Owner, 2026-12-07 ("Open a new one here"): the quick log opens a check-in in the shown destination even when one
     * is open in another. Equal routes would share a content key, so saved state and ViewModel; the `opening` of the
     * route keeps them apart.
     */
    @Test
    fun twoCheckInsInTwoKeptStacksKeepTheirOwnStateAndViewModels() = runComposeUiTest {
        val appNavigator = AppNavigator(ImmediateMainDispatchers)
        var created = 0
        show(appNavigator) {
            entry<DemoListRoute> { BasicText("root", Modifier.fillMaxSize().testTag(FIRST)) }
            entry<TodayRoute> { BasicText("today", Modifier.fillMaxSize()) }
            entry<IllnessesRoute> { BasicText("illnesses", Modifier.fillMaxSize()) }
            entry<CheckInRoute> {
                val number = viewModel { NumberedViewModel(++created) }.number
                var taps by rememberSaveable { mutableIntStateOf(0) }
                BasicText("$number: $taps", Modifier.fillMaxSize().testTag(SECOND).clickable { taps++ })
            }
        }
        appNavigator.switchTo(TodayRoute)
        appNavigator.navigate(CheckInRoute())
        onNodeWithTag(SECOND).performClick().assertTextEquals("1: 1")

        appNavigator.switchTo(IllnessesRoute)
        appNavigator.navigate(CheckInRoute(opening = 1))
        onNodeWithTag(SECOND).assertTextEquals("2: 0")
        onNodeWithTag(SECOND).performClick().performClick().assertTextEquals("2: 2")

        appNavigator.switchTo(TodayRoute)
        onNodeWithTag(SECOND).assertTextEquals("1: 1")
    }

    private fun ComposeUiTest.show(
        shown: Navigator = navigator,
        reducedMotion: Boolean = false,
        layoutDirection: LayoutDirection = LayoutDirection.Ltr,
        entries: EntryProviderScope<NavKey>.() -> Unit = { testEntries() },
    ) {
        val owner = object : ViewModelStoreOwner {
            override val viewModelStore = ViewModelStore()
        }
        setContent {
            AppTheme(darkTheme = false, reducedMotion = reducedMotion) {
                CompositionLocalProvider(
                    LocalViewModelStoreOwner provides owner,
                    LocalLayoutDirection provides layoutDirection,
                ) {
                    AppWindowSizeProvider(currentAppWindowSize()) {
                        AppNavHost(navigator = shown, entries = entries)
                    }
                }
            }
        }
    }

    private fun ComposeUiTest.leftOf(tag: String): Float = onNodeWithTag(tag).getUnclippedBoundsInRoot().left.value

    /**
     * The route with [tag] is part of the way across the window: on the end side of where it belongs when [fromEnd],
     * on the start side otherwise. The end is the right in left-to-right and the left in right-to-left.
     */
    private fun ComposeUiTest.assertMovingIn(tag: String, fromEnd: Boolean, layoutDirection: LayoutDirection) {
        val left = leftOf(tag)
        val width = onRoot().getUnclippedBoundsInRoot().let { root -> root.right - root.left }.value
        if (fromEnd == (layoutDirection == LayoutDirection.Ltr)) {
            assertTrue(left > 0f && left < width, "$tag is less than a full width right of its place: $left")
        } else {
            assertTrue(left < 0f && left > -width, "$tag is less than a full width left of its place: $left")
        }
    }

    /** When the transition ends, [tag] is in its place and [gone] is no longer shown. */
    private fun ComposeUiTest.assertSettlesOn(tag: String, gone: String) {
        mainClock.autoAdvance = true
        waitForIdle()
        assertEquals(0f, leftOf(tag), "$tag ends in its place")
        onNodeWithTag(gone).assertDoesNotExist()
    }

    private fun EntryProviderScope<NavKey>.testEntries() {
        entry<First> {
            var taps by rememberSaveable { mutableIntStateOf(0) }
            BasicText("$taps", Modifier.fillMaxSize().testTag(FIRST).clickable { taps++ })
        }
        entry<Second> { route ->
            viewModel { RecordingViewModel(route.id, cleared) }
            BasicText(route.id, Modifier.fillMaxSize().testTag(SECOND))
        }
    }

    private companion object {
        const val FIRST = "first"
        const val SECOND = "second"

        // Well inside each transition: without one, the old route is gone after about 4 frames; the cross-fade keeps it
        // for about 14, and the push for longer.
        const val FRAMES_INTO_TRANSITION = 8
    }
}

private data object First : NavKey

private data class Second(val id: String) : NavKey

private class NumberedViewModel(val number: Int) : ViewModel()

private class RecordingViewModel(private val id: String, private val cleared: MutableList<String>) : ViewModel() {
    override fun onCleared() {
        cleared += id
    }
}

/** Runs each block at once, on the calling thread, which is the test's UI thread here. */
private object ImmediateMainDispatchers : AppDispatchers {
    private val immediate = object : CoroutineDispatcher() {
        override fun dispatch(context: CoroutineContext, block: Runnable) {
            block.run()
        }
    }
    override val main: CoroutineDispatcher = immediate
    override val default: CoroutineDispatcher = immediate
    override val io: CoroutineDispatcher = immediate
}

/** Applies each call at once, into snapshot state, as `AppNavigator` does on the main dispatcher. */
private class SnapshotNavigator(root: NavKey) : Navigator {
    private val stack = mutableStateListOf(root)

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
