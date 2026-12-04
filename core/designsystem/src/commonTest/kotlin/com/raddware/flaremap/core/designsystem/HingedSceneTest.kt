package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.layout.PaneScaffoldDirective
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.scene.SceneStrategyScope
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

private const val LIST = "list"
private const val DETAIL = "detail"
private const val WIDTH_DP = 1024
private const val HEIGHT_DP = 768
private const val HINGE_START_DP = 500f
private const val HINGE_END_DP = 524f

/**
 * `DESIGN_SYSTEM.md` section 10: with two panes on a foldable, the split is at the hinge. The list-detail scene's
 * fixed list width, gap and margins (C34 step 8) must not override it: the list ends where the hinge starts and the
 * detail starts where it ends, and the outer margins stay.
 */
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
class HingedSceneTest {
    @Test
    fun aVerticalHingeSplitsThePanesAtTheHinge() = runComposeUiTest {
        showWithHinge()

        assertEquals(listOf(16f, 0f, HINGE_START_DP, 768f), boundsOf(LIST), "The list pane ends at the hinge")
        assertEquals(listOf(HINGE_END_DP, 0f, 1008f, 768f), boundsOf(DETAIL), "The detail pane starts after it")
    }

    /** The scene for a list and its detail, in a [WIDTH_DP] by [HEIGHT_DP] window with a vertical hinge. */
    private fun ComposeUiTest.showWithHinge() {
        val px = density.density
        val directive = PaneScaffoldDirective.Default.copy(
            maxHorizontalPartitions = 2,
            excludedBounds = listOf(Rect(HINGE_START_DP * px, 0f, HINGE_END_DP * px, HEIGHT_DP * px)),
        )
        val list = NavEntry(LIST, metadata = AppPaneRole.list()) { Box(Modifier.fillMaxSize().testTag(LIST)) }
        val detail = NavEntry(DETAIL, metadata = AppPaneRole.detail()) { Box(Modifier.fillMaxSize().testTag(DETAIL)) }
        val scene = assertNotNull(
            with(AppListDetailSceneStrategy<String>(directive)) {
                SceneStrategyScope<String>().calculateScene(listOf(list, detail))
            },
        )
        setContent {
            Themed {
                AppWindowSizeProvider(AppWindowSize.Expanded) {
                    Box(Modifier.size(WIDTH_DP.dp, HEIGHT_DP.dp)) { scene.content() }
                }
            }
        }
        waitForIdle()
    }

    /** Left, top, right and bottom of [tag], in dp. */
    private fun ComposeUiTest.boundsOf(tag: String): List<Float> = onNodeWithTag(tag).getUnclippedBoundsInRoot()
        .let { listOf(it.left.value, it.top.value, it.right.value, it.bottom.value) }
}
