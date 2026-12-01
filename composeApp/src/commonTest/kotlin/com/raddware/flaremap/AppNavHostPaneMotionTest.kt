package com.raddware.flaremap

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.WindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavKey
import com.raddware.flaremap.core.designsystem.AppPaneRole
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.navigation.NavigationSnapshot
import com.raddware.flaremap.core.navigation.Navigator
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val WIDE_WINDOW_DP = 1000
private const val COMPACT_WINDOW_DP = 400
private const val LARGE_WINDOW_DP = 1300
private const val WINDOW_HEIGHT_DP = 800

/**
 * The detail pane's motion in the list-detail scene (owner, 2026-11-30; ADR 0004): at 1000dp, with full motion the
 * detail slides in from the end edge and back out, with reduced motion it only cross-fades, and the list stays where
 * it is. A compact window still pushes the detail over the whole window.
 */
class AppNavHostPaneMotionTest {
    private val navigator = PaneNavigator()
    private val cleared = mutableListOf<String>()

    @Test
    fun withFullMotionTheDetailSlidesInFromTheEndAndTheListStaysPut() = runComposeUiTest {
        val (listLeft, detailLeft) = openAndSettle(reducedMotion = false)
        navigator.goBack()
        waitForIdle()
        mainClock.autoAdvance = false

        navigator.navigate(PaneDetail)
        advanceFramesKeepingThe(LIST, at = listLeft)

        assertTrue(leftOf(DETAIL) > detailLeft, "The detail is still on its way from the right: ${leftOf(DETAIL)}")
        mainClock.autoAdvance = true
        waitForIdle()
        assertEquals(detailLeft, leftOf(DETAIL), "The detail ends in its pane")
        assertEquals(listLeft, leftOf(LIST), "The list ends where it was")
    }

    @Test
    fun withFullMotionTheDetailSlidesOutTowardsTheEndOnBack() = runComposeUiTest {
        val (listLeft, detailLeft) = openAndSettle(reducedMotion = false)
        mainClock.autoAdvance = false

        navigator.goBack()
        advanceFramesKeepingThe(LIST, at = listLeft)

        assertTrue(leftOf(DETAIL) > detailLeft, "The detail is on its way out to the right: ${leftOf(DETAIL)}")
        mainClock.autoAdvance = true
        waitForIdle()
        onNodeWithTag(DETAIL).assertDoesNotExist()
        assertEquals(listLeft, leftOf(LIST), "The list ends where it was")
    }

    @Test
    fun rightToLeftTheDetailSlidesInFromTheLeft() = runComposeUiTest {
        val (listLeft, detailLeft) = openAndSettle(reducedMotion = false, layoutDirection = LayoutDirection.Rtl)
        navigator.goBack()
        waitForIdle()
        mainClock.autoAdvance = false

        navigator.navigate(PaneDetail)
        advanceFramesKeepingThe(LIST, at = listLeft)

        assertTrue(leftOf(DETAIL) < detailLeft, "The detail is still on its way from the left: ${leftOf(DETAIL)}")
        mainClock.autoAdvance = true
        waitForIdle()
        assertEquals(detailLeft, leftOf(DETAIL), "The detail ends in its pane")
    }

    @Test
    fun rightToLeftTheDetailSlidesOutTowardsTheLeftOnBack() = runComposeUiTest {
        val (listLeft, detailLeft) = openAndSettle(reducedMotion = false, layoutDirection = LayoutDirection.Rtl)
        mainClock.autoAdvance = false

        navigator.goBack()
        advanceFramesKeepingThe(LIST, at = listLeft)

        assertTrue(leftOf(DETAIL) < detailLeft, "The detail is on its way out to the left: ${leftOf(DETAIL)}")
        mainClock.autoAdvance = true
        waitForIdle()
        onNodeWithTag(DETAIL).assertDoesNotExist()
    }

    @Test
    fun withReducedMotionTheDetailFadesInPlaceBothWays() = runComposeUiTest {
        val (listLeft, detailLeft) = openAndSettle(reducedMotion = true)
        navigator.goBack()
        waitForIdle()
        mainClock.autoAdvance = false

        navigator.navigate(PaneDetail)
        advanceFramesKeepingThe(LIST, at = listLeft)
        assertEquals(detailLeft, leftOf(DETAIL), "Opening: the detail is in its pane, fading in")

        mainClock.autoAdvance = true
        waitForIdle()
        mainClock.autoAdvance = false
        navigator.goBack()
        advanceFramesKeepingThe(LIST, at = listLeft)
        // Without a fade the detail would be gone by now.
        assertEquals(detailLeft, leftOf(DETAIL), "Closing: the detail is still in its pane, fading out")

        mainClock.autoAdvance = true
        waitForIdle()
        onNodeWithTag(DETAIL).assertDoesNotExist()
    }

    @Test
    fun aClosedDetailKeepsItsViewModelUntilItsExitEnds() = runComposeUiTest {
        openAndSettle(reducedMotion = false)
        mainClock.autoAdvance = false

        navigator.goBack()
        repeat(FRAMES_INTO_MOTION) { mainClock.advanceTimeByFrame() }

        onNodeWithTag(DETAIL).assertExists()
        assertEquals(emptyList(), cleared, "The leaving detail's ViewModel is still alive")
        mainClock.autoAdvance = true
        waitForIdle()
        onNodeWithTag(DETAIL).assertDoesNotExist()
        runOnIdle { assertEquals(listOf(DETAIL_ID), cleared) }
    }

    @Test
    fun aClosedDetailKeepsItsStateWhileItLeaves() = runComposeUiTest {
        openAndSettle(reducedMotion = false)
        onNodeWithTag(DETAIL).performClick().assertTextEquals("1")
        mainClock.autoAdvance = false

        navigator.goBack()
        repeat(FRAMES_INTO_MOTION) { mainClock.advanceTimeByFrame() }

        // A plain `remember`: a new composition of the detail would show 0.
        onNodeWithTag(DETAIL).assertTextEquals("1")
    }

    @Test
    fun thePanesKeepTheBoundsTheLibrarySceneGaveThem() = runComposeUiTest {
        // Measured on the library's list-detail scene before this scene replaced it. The fake window sets only the
        // size class; the test's root is 1024dp by 768dp.
        openAndSettle(reducedMotion = false)

        assertEquals(listOf(0f, 0f, 360f, 768f), boundsOf(LIST), "The list pane")
        assertEquals(listOf(384f, 0f, 1024f, 768f), boundsOf(DETAIL), "The detail pane, after a 24dp gap")

        navigator.goBack()
        waitForIdle()
        assertEquals(listOf(0f, 0f, 360f, 768f), boundsOf(LIST), "The list pane with no detail open")
    }

    @Test
    fun fromTwelveHundredDpThePanesKeepTheLibrarySceneBoundsToo() = runComposeUiTest {
        // Measured on the library's list-detail scene at 1300dp, where the directive allows three partitions.
        show(reducedMotion = false, widthDp = LARGE_WINDOW_DP)

        assertEquals(listOf(0f, 0f, 412f, 768f), boundsOf(LIST), "The list pane")
        assertEquals(listOf(436f, 0f, 1024f, 768f), boundsOf(DETAIL), "The detail pane, after a 24dp gap")

        navigator.goBack()
        waitForIdle()
        assertEquals(listOf(0f, 0f, 412f, 768f), boundsOf(LIST), "The list pane with no detail open")
    }

    @Test
    fun theScaffoldFocusesTheDetailItShowsFirst() = runComposeUiTest {
        // The detail is clickable, so focusable. Both the scaffold (its current destination) and the detail pane (an
        // entering detail) ask for focus here.
        openAndSettle(reducedMotion = false)

        onNodeWithTag(DETAIL).assertIsFocused()
    }

    @Test
    fun aDetailOpenedBesideAShownListTakesFocus() = runComposeUiTest {
        openAndSettle(reducedMotion = false)
        navigator.goBack()
        waitForIdle()

        navigator.navigate(PaneDetail)
        waitForIdle()

        onNodeWithTag(DETAIL).assertIsFocused()
    }

    @Test
    fun aDetailOpenedOverADetailTakesFocusAndTheOneBelowTakesItBack() = runComposeUiTest {
        showNumberedDetailOne()

        navigator.navigate(NumberedDetail(2))
        waitForIdle()
        onNodeWithTag(numbered(2)).assertIsFocused()

        navigator.goBack()
        waitForIdle()
        onNodeWithTag(numbered(1)).assertIsFocused()
    }

    @Test
    fun aDetailWithNothingFocusableOpensWithoutTakingFocus() = runComposeUiTest {
        openAndSettle(reducedMotion = false)
        navigator.goBack()
        waitForIdle()

        navigator.navigate(PlainDetail)
        waitForIdle()

        onNodeWithTag(PLAIN).assertExists()
        assertTrue(onAllNodes(isFocused()).fetchSemanticsNodes().isEmpty(), "Nothing takes focus")
    }

    @Test
    fun aDetailOpenedOverADetailReplacesItInThePane() = runComposeUiTest {
        val (listLeft, detailLeft) = showNumberedDetailOne()
        mainClock.autoAdvance = false

        navigator.navigate(NumberedDetail(2))
        advanceFramesKeepingThe(LIST, at = listLeft)

        val outgoing = leftOf(numbered(1))
        assertTrue(outgoing > detailLeft, "The first detail is leaving to the right: $outgoing")
        val incoming = leftOf(numbered(2))
        assertTrue(incoming > detailLeft, "The second detail is coming from the right: $incoming")
        mainClock.autoAdvance = true
        waitForIdle()
        assertEquals(detailLeft, leftOf(numbered(2)), "The second detail ends in the pane")
        onNodeWithTag(numbered(1)).assertDoesNotExist()

        navigator.goBack()
        waitForIdle()
        assertEquals(detailLeft, leftOf(numbered(1)), "Back: the first detail returns to the pane")
        onNodeWithTag(numbered(2)).assertDoesNotExist()
    }

    @Test
    fun aDetailKeepsItsSavedStateWhileADetailIsOverIt() = runComposeUiTest {
        showNumberedDetailOne()
        onNodeWithTag(numbered(1)).performClick().assertTextEquals("1")

        navigator.navigate(NumberedDetail(2))
        waitForIdle()
        onNodeWithTag(numbered(1)).assertDoesNotExist()
        navigator.goBack()
        waitForIdle()

        onNodeWithTag(numbered(1)).assertTextEquals("1")
    }

    @Test
    fun aCompactWindowStillPushesTheDetailOverTheList() = runComposeUiTest {
        show(reducedMotion = false, widthDp = COMPACT_WINDOW_DP)
        navigator.goBack()
        waitForIdle()
        mainClock.autoAdvance = false

        navigator.navigate(PaneDetail)
        repeat(FRAMES_INTO_MOTION) { mainClock.advanceTimeByFrame() }

        val width = onRoot().getUnclippedBoundsInRoot().let { root -> root.right - root.left }.value
        val detail = leftOf(DETAIL)
        val list = leftOf(LIST)
        assertTrue(detail > 0f && detail < width, "The detail is less than a full width right of its place: $detail")
        assertTrue(list < 0f && list > -width, "The list is less than a full width left of its place: $list")
        mainClock.autoAdvance = true
        waitForIdle()
        assertEquals(0f, leftOf(DETAIL), "The detail ends over the whole window")
        onNodeWithTag(LIST).assertDoesNotExist()
    }

    /** Shows the list with its detail open and settled at 1000dp; gives the list's and the detail's left edges. */
    private fun ComposeUiTest.openAndSettle(
        reducedMotion: Boolean,
        layoutDirection: LayoutDirection = LayoutDirection.Ltr,
    ): Pair<Float, Float> {
        show(reducedMotion, layoutDirection)
        return leftOf(LIST) to leftOf(DETAIL)
    }

    /** Shows the list with its detail open in a window of [widthDp], settled. */
    private fun ComposeUiTest.show(
        reducedMotion: Boolean,
        layoutDirection: LayoutDirection = LayoutDirection.Ltr,
        widthDp: Int = WIDE_WINDOW_DP,
    ) {
        val owner = object : ViewModelStoreOwner {
            override val viewModelStore = ViewModelStore()
        }
        val window = FakeWindow(widthDp, density.density)
        setContent {
            AppTheme(darkTheme = false, reducedMotion = reducedMotion) {
                CompositionLocalProvider(
                    LocalViewModelStoreOwner provides owner,
                    LocalWindowInfo provides window,
                    LocalLayoutDirection provides layoutDirection,
                ) {
                    AppNavHost(navigator = navigator) {
                        entry<PaneList>(metadata = AppPaneRole.list()) {
                            Box(Modifier.fillMaxSize().testTag(LIST))
                        }
                        entry<PaneDetail>(metadata = AppPaneRole.detail()) {
                            viewModel { ClearRecordingViewModel(DETAIL_ID, cleared) }
                            var taps by remember { mutableIntStateOf(0) }
                            BasicText("$taps", Modifier.fillMaxSize().testTag(DETAIL).clickable { taps++ })
                        }
                        entry<PlainDetail>(metadata = AppPaneRole.detail()) {
                            Box(Modifier.fillMaxSize().testTag(PLAIN))
                        }
                        entry<NumberedDetail>(metadata = AppPaneRole.detail()) { route ->
                            var taps by rememberSaveable { mutableIntStateOf(0) }
                            BasicText("$taps", Modifier.fillMaxSize().testTag(numbered(route.id)).clickable { taps++ })
                        }
                    }
                }
            }
        }
        waitForIdle()
    }

    /** Shows the list with the first numbered detail open beside it, settled; gives the list's and its left edges. */
    private fun ComposeUiTest.showNumberedDetailOne(): Pair<Float, Float> {
        val (listLeft, detailLeft) = openAndSettle(reducedMotion = false)
        navigator.goBack()
        navigator.navigate(NumberedDetail(1))
        waitForIdle()
        assertEquals(detailLeft, leftOf(numbered(1)), "The first numbered detail is in the pane")
        return listLeft to detailLeft
    }

    private fun numbered(id: Int): String = "numbered-$id"

    /** Advances the paused clock into the motion, checking on every frame that the list has not moved. */
    private fun ComposeUiTest.advanceFramesKeepingThe(tag: String, at: Float) {
        repeat(FRAMES_INTO_MOTION) { frame ->
            mainClock.advanceTimeByFrame()
            assertEquals(at, leftOf(tag), "The list stays put, frame ${frame + 1}")
        }
    }

    private fun ComposeUiTest.leftOf(tag: String): Float = onNodeWithTag(tag).getUnclippedBoundsInRoot().left.value

    /** Left, top, right and bottom of [tag], in dp. */
    private fun ComposeUiTest.boundsOf(tag: String): List<Float> = onNodeWithTag(tag).getUnclippedBoundsInRoot()
        .let { listOf(it.left.value, it.top.value, it.right.value, it.bottom.value) }

    private companion object {
        const val LIST = "list"
        const val DETAIL = "detail"
        const val DETAIL_ID = "detail"
        const val PLAIN = "plain"

        // Well inside the pane motion: without one, a closed detail is gone after these frames.
        const val FRAMES_INTO_MOTION = 8
    }
}

private data object PaneList : NavKey

private data object PaneDetail : NavKey

private data object PlainDetail : NavKey

private data class NumberedDetail(val id: Int) : NavKey

private class ClearRecordingViewModel(private val id: String, private val cleared: MutableList<String>) : ViewModel() {
    override fun onCleared() {
        cleared += id
    }
}

/** A list with its detail open on top. */
private class PaneNavigator : Navigator {
    private val stack = mutableStateListOf<NavKey>(PaneList, PaneDetail)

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

/** A window of [widthDp] by [WINDOW_HEIGHT_DP], in pixels at the test's density; it sets the size class. */
private class FakeWindow(widthDp: Int, density: Float) : WindowInfo {
    override val isWindowFocused: Boolean = true
    override val containerSize: IntSize = IntSize((widthDp * density).toInt(), (WINDOW_HEIGHT_DP * density).toInt())
}
