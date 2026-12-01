package com.raddware.flaremap.core.designsystem

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.compose.material3.adaptive.navigation3.rememberListDetailSceneStrategy
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.IntOffset
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Canary for the adaptive library. It pins what the library's own list-detail scene does today at 1000dp: opening
 * or closing a detail beside a showing list does not animate, even with the slowest pane motion asked for in the
 * entries' metadata. When this test fails after an adaptive library upgrade, the library's list-detail scene can now
 * animate the detail pane: evaluate migrating back to `ListDetailSceneStrategy` (ADR 0004, "Detail pane motion"),
 * then delete this canary and the test-only dependency on `adaptive-navigation3`.
 */
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
class LibraryListDetailCanaryTest {
    private val stack = mutableStateListOf<NavKey>(CanaryList, CanaryDetail)

    @Test
    fun theLibrarySceneOpensTheDetailWithoutMotion() = runComposeUiTest {
        showSettled()
        stack.removeAt(stack.lastIndex)
        waitForIdle()
        onNodeWithTag(DETAIL).assertDoesNotExist()
        mainClock.autoAdvance = false

        stack += CanaryDetail
        val lefts = framesOfDetailLeft()

        assertTrue(
            lefts.drop(SETTLE_FRAMES).all { it == DETAIL_LEFT_DP } && lefts.all { it == null || it == DETAIL_LEFT_DP },
            "$UPGRADE_NOTE Opening: the detail was expected in its place from frame ${SETTLE_FRAMES + 1} on and " +
                "never anywhere else, with no motion; its left edge per frame was $lefts (null: not yet shown).",
        )
    }

    @Test
    fun theLibrarySceneClosesTheDetailWithoutMotion() = runComposeUiTest {
        showSettled()
        mainClock.autoAdvance = false

        stack.removeAt(stack.lastIndex)
        val lefts = framesOfDetailLeft()

        assertTrue(
            lefts.drop(SETTLE_FRAMES).all { it == null },
            "$UPGRADE_NOTE Closing: the detail was expected gone from frame ${SETTLE_FRAMES + 1} on, with no exit; " +
                "its left edge per frame was $lefts (null: gone).",
        )
    }

    /** Shows the list with its detail open at 1000dp and proves the detail is laid out in its pane. */
    private fun ComposeUiTest.showSettled() {
        val window = FixedWindow(WIDE_DP, density.density)
        val slow = tween<Float>(SLOW_MILLIS)
        val slowSlide = tween<IntOffset>(SLOW_MILLIS)
        val detailMotion = ListDetailSceneStrategy.paneAnimation(
            enterTransition = slideInHorizontally(slowSlide) { it } + fadeIn(slow),
            exitTransition = slideOutHorizontally(slowSlide) { it } + fadeOut(slow),
            boundsAnimationSpec = tween(SLOW_MILLIS),
        )
        // The library reads the pane's bounds spec from the list entry, so the list asks for slow motion too.
        val listMotion = ListDetailSceneStrategy.paneAnimation(
            enterTransition = slideInHorizontally(slowSlide) { it } + fadeIn(slow),
            exitTransition = slideOutHorizontally(slowSlide) { it } + fadeOut(slow),
            boundsAnimationSpec = tween(SLOW_MILLIS),
        )
        setContent {
            CompositionLocalProvider(LocalWindowInfo provides window) {
                NavDisplay(
                    backStack = stack,
                    onBack = { stack.removeAt(stack.lastIndex) },
                    sceneStrategies = listOf(rememberListDetailSceneStrategy()),
                    entryProvider = entryProvider {
                        entry<CanaryList>(metadata = ListDetailSceneStrategy.listPane() + listMotion) {
                            Box(Modifier.fillMaxSize().testTag(LIST))
                        }
                        entry<CanaryDetail>(metadata = ListDetailSceneStrategy.detailPane() + detailMotion) {
                            Box(Modifier.fillMaxSize().testTag(DETAIL))
                        }
                    },
                )
            }
        }
        waitForIdle()
        onNodeWithTag(LIST).assertExists()
        val bounds = onNodeWithTag(DETAIL).getUnclippedBoundsInRoot()
        assertEquals(DETAIL_LEFT_DP, bounds.left.value, "$UPGRADE_NOTE The detail shows beside the list")
        assertEquals(DETAIL_RIGHT_DP, bounds.right.value, "$UPGRADE_NOTE The detail fills its pane")
    }

    /** Advances the paused clock frame by frame; gives the detail's left edge on each, or null when it is gone. */
    private fun ComposeUiTest.framesOfDetailLeft(): List<Float?> = List(FRAMES) {
        mainClock.advanceTimeByFrame()
        val shown = onAllNodesWithTag(DETAIL).fetchSemanticsNodes().isNotEmpty()
        if (shown) onNodeWithTag(DETAIL).getUnclippedBoundsInRoot().left.value else null
    }

    private companion object {
        const val LIST = "canary-list"
        const val DETAIL = "canary-detail"
        const val WIDE_DP = 1000

        // Where the library lays the detail out at 1000dp; the test's root is 1024dp wide.
        const val DETAIL_LEFT_DP = 384f
        const val DETAIL_RIGHT_DP = 1024f

        // Today a change of back stack reaches the screen on the second frame: the detail appears or is gone there.
        const val SETTLE_FRAMES = 1

        // A slow motion, far longer than the frames read, so no animation could finish unseen.
        const val SLOW_MILLIS = 1000
        const val FRAMES = 12

        const val UPGRADE_NOTE = "Canary for the adaptive library. When this test fails after an adaptive library " +
            "upgrade, the library's list-detail scene can now animate the detail pane: evaluate migrating back to " +
            "ListDetailSceneStrategy (ADR 0004, 'Detail pane motion') and then delete this canary and the test-only " +
            "dependency."
    }
}

private data object CanaryList : NavKey

private data object CanaryDetail : NavKey
