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
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.scene.SceneStrategyScope
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

private const val SCREEN = "screen"
private const val FORM = "form"
private const val WIDTH_DP = 1024
private const val HEIGHT_DP = 768
private const val HINGE_START_DP = 500f
private const val HINGE_END_DP = 524f

/**
 * The supporting pane on a hinged window (owner, 2026-12-10, "Split at the hinge"): the screen ends where the hinge
 * starts and the pane fills the side after the fold, keeping the 32dp screen margin at its top, bottom and end.
 */
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
class HingedPaneTest {
    @Test
    fun aVerticalHingeGivesThePaneTheSideAfterIt() = runComposeUiTest {
        show(LayoutDirection.Ltr)

        assertEquals(listOf(0f, 0f, HINGE_START_DP, 768f), boundsOf(SCREEN), "The screen ends at the hinge")
        // The form starts 16dp inside the pane's top.
        assertEquals(listOf(HINGE_END_DP, 48f, 992f, 736f), boundsOf(FORM), "The pane fills the side after it")
    }

    @Test
    fun rightToLeftThePaneIsOnTheLeftOfTheHinge() = runComposeUiTest {
        show(LayoutDirection.Rtl)

        assertEquals(listOf(HINGE_END_DP, 0f, 1024f, 768f), boundsOf(SCREEN), "The screen starts after the hinge")
        assertEquals(listOf(32f, 48f, HINGE_START_DP, 736f), boundsOf(FORM), "The pane fills the side before it")
    }

    @Test
    fun withoutAHingeThePaneIs400Wide() = runComposeUiTest {
        show(LayoutDirection.Ltr, hinge = false)

        assertEquals(listOf(592f, 48f, 992f, 736f), boundsOf(FORM))
    }

    /** The single-pane scene for a screen and its form, Expanded, in a [WIDTH_DP] by [HEIGHT_DP] window. */
    private fun ComposeUiTest.show(direction: LayoutDirection, hinge: Boolean = true) {
        val px = density.density
        val directive = PaneScaffoldDirective.Default.copy(
            maxHorizontalPartitions = 2,
            excludedBounds = if (hinge) {
                listOf(Rect(HINGE_START_DP * px, 0f, HINGE_END_DP * px, HEIGHT_DP * px))
            } else {
                emptyList()
            },
        )
        val screen = NavEntry(SCREEN) { Box(Modifier.fillMaxSize().testTag(SCREEN)) }
        val form = NavEntry(FORM, metadata = AppModalRole.form()) {
            AppModalForm(
                title = "Check-in",
                close = AppModalClose("Close", onClick = {}),
                footer = {},
                modifier = Modifier.testTag(FORM),
            ) {}
        }
        val scene = assertNotNull(
            with(AppSinglePaneSceneStrategy<String>(AppWindowSize.Expanded, directive)) {
                SceneStrategyScope<String>().calculateScene(listOf(screen, form))
            },
        )
        setContent {
            Themed(language = direction.language) {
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
