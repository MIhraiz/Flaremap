package com.raddware.flaremap

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.WindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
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

private const val COMPACT_DP = 400
private const val MEDIUM_DP = 700
private const val HEIGHT_DP = 800

/**
 * The one-pane push between a list and its detail (`DESIGN_SYSTEM.md` section 7, "Push between screens, one pane";
 * proof slice `REVIEW.md` b9; plan C34 step 10). Below two panes the list-detail scene gives way, so a detail opened
 * from its list moves exactly as the C23 push between any two screens (`AppNavHostTest`): with full motion the detail
 * comes in from the end edge while the list leaves past the start edge, back reverses it, and start and end follow the
 * layout direction; with reduced motion both ways are a cross-fade in place.
 */
class AppNavHostOnePanePushTest {
    private val navigator = OnePaneNavigator()

    @Test
    fun onACompactWindowTheDetailPushesTheListPastTheStartEdge() = runComposeUiTest {
        open(widthDp = COMPACT_DP)

        assertMovingIn(DETAIL, fromEnd = true)
        assertMovingIn(LIST, fromEnd = false)
        assertSettlesOn(DETAIL, gone = LIST)
    }

    @Test
    fun onAMediumWindowTheDetailPushesTheListPastTheStartEdge() = runComposeUiTest {
        open(widthDp = MEDIUM_DP)

        assertMovingIn(DETAIL, fromEnd = true)
        assertMovingIn(LIST, fromEnd = false)
        assertSettlesOn(DETAIL, gone = LIST)
    }

    @Test
    fun backPushesTheOtherWay() = runComposeUiTest {
        show(widthDp = COMPACT_DP)
        navigator.navigate(OnePaneDetail)
        waitForIdle()
        mainClock.autoAdvance = false

        navigator.goBack()
        repeat(FRAMES_INTO_PUSH) { mainClock.advanceTimeByFrame() }

        assertMovingIn(LIST, fromEnd = false)
        assertMovingIn(DETAIL, fromEnd = true)
        assertSettlesOn(LIST, gone = DETAIL)
    }

    @Test
    fun rightToLeftTheDetailComesFromTheLeft() = runComposeUiTest {
        open(widthDp = COMPACT_DP, layoutDirection = LayoutDirection.Rtl)

        assertMovingIn(DETAIL, fromEnd = true, layoutDirection = LayoutDirection.Rtl)
        assertMovingIn(LIST, fromEnd = false, layoutDirection = LayoutDirection.Rtl)
        assertSettlesOn(DETAIL, gone = LIST)
    }

    @Test
    fun withReducedMotionTheListAndDetailCrossFadeInPlaceBothWays() = runComposeUiTest {
        open(widthDp = COMPACT_DP, reducedMotion = true)

        // Both still shown, one fading in and one out; without a transition the list would be gone by now.
        assertEquals(0f, leftOf(DETAIL), "Opening: the detail stays in place")
        assertEquals(0f, leftOf(LIST), "Opening: the list stays in place")
        assertSettlesOn(DETAIL, gone = LIST)

        mainClock.autoAdvance = false
        navigator.goBack()
        repeat(FRAMES_INTO_PUSH) { mainClock.advanceTimeByFrame() }

        assertEquals(0f, leftOf(LIST), "Back: the list stays in place")
        assertEquals(0f, leftOf(DETAIL), "Back: the detail stays in place")
        assertSettlesOn(LIST, gone = DETAIL)
    }

    /** Shows the list settled, then opens its detail and stops the clock part of the way into the push. */
    private fun ComposeUiTest.open(
        widthDp: Int,
        reducedMotion: Boolean = false,
        layoutDirection: LayoutDirection = LayoutDirection.Ltr,
    ) {
        show(widthDp, reducedMotion, layoutDirection)
        mainClock.autoAdvance = false
        navigator.navigate(OnePaneDetail)
        repeat(FRAMES_INTO_PUSH) { mainClock.advanceTimeByFrame() }
    }

    /** Shows the list alone in a window of [widthDp], settled. */
    private fun ComposeUiTest.show(
        widthDp: Int,
        reducedMotion: Boolean = false,
        layoutDirection: LayoutDirection = LayoutDirection.Ltr,
    ) {
        val owner = object : ViewModelStoreOwner {
            override val viewModelStore = ViewModelStore()
        }
        val window = OnePaneWindow(widthDp, density.density)
        setContent {
            AppTheme(darkTheme = false, reducedMotion = reducedMotion) {
                CompositionLocalProvider(
                    LocalViewModelStoreOwner provides owner,
                    LocalWindowInfo provides window,
                    LocalLayoutDirection provides layoutDirection,
                ) {
                    AppWindowSizeProvider(currentAppWindowSize()) {
                        AppNavHost(navigator = navigator) {
                            entry<OnePaneList>(metadata = AppPaneRole.list()) {
                                Box(Modifier.fillMaxSize().testTag(LIST))
                            }
                            entry<OnePaneDetail>(metadata = AppPaneRole.detail()) {
                                Box(Modifier.fillMaxSize().testTag(DETAIL))
                            }
                        }
                    }
                }
            }
        }
        waitForIdle()
    }

    private fun ComposeUiTest.leftOf(tag: String): Float = onNodeWithTag(tag).getUnclippedBoundsInRoot().left.value

    /**
     * The entry with [tag] is part of the way across the window: on the end side of where it belongs when [fromEnd],
     * on the start side otherwise. The end is the right in left-to-right and the left in right-to-left.
     */
    private fun ComposeUiTest.assertMovingIn(
        tag: String,
        fromEnd: Boolean,
        layoutDirection: LayoutDirection = LayoutDirection.Ltr,
    ) {
        val left = leftOf(tag)
        val width = onRoot().getUnclippedBoundsInRoot().let { root -> root.right - root.left }.value
        if (fromEnd == (layoutDirection == LayoutDirection.Ltr)) {
            assertTrue(left > 0f && left < width, "$tag is less than a full width right of its place: $left")
        } else {
            assertTrue(left < 0f && left > -width, "$tag is less than a full width left of its place: $left")
        }
    }

    /** When the push ends, [tag] fills the window from its start and [gone] is no longer shown. */
    private fun ComposeUiTest.assertSettlesOn(tag: String, gone: String) {
        mainClock.autoAdvance = true
        waitForIdle()
        assertEquals(0f, leftOf(tag), "$tag ends in its place")
        onNodeWithTag(gone).assertDoesNotExist()
    }

    private companion object {
        const val LIST = "list"
        const val DETAIL = "detail"

        // Well inside each transition, as in AppNavHostTest: without one the old entry is gone after about 4 frames.
        const val FRAMES_INTO_PUSH = 8
    }
}

private data object OnePaneList : NavKey

private data object OnePaneDetail : NavKey

/** A back stack that starts at the list. */
private class OnePaneNavigator : Navigator {
    private val stack = mutableStateListOf<NavKey>(OnePaneList)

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

/** A window of [widthDp] by [HEIGHT_DP] in pixels at the test's density; it sets the size class only. */
private class OnePaneWindow(widthDp: Int, density: Float) : WindowInfo {
    override val isWindowFocused: Boolean = true
    override val containerSize: IntSize = IntSize((widthDp * density).toInt(), (HEIGHT_DP * density).toInt())
}
