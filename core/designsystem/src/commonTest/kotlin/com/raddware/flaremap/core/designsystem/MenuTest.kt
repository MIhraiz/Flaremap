package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

private const val CONTENT = "content"
private const val FIRST_ROW = "first-row"
private const val LAST_ROW = "last-row"
private const val TITLE = "People"
private const val CLOSE = "Close"
private const val MANY_ROWS = 20

/** Frames after opening at which the menu is read: its popup has drawn, and Material's fade has not ended. */
private const val OPENING_FRAMES = 3

/** The test window's height in pixels, at a density of 1. */
private const val WINDOW_HEIGHT_PX = 768

/** Material's padding above and below the rows. */
private val MenuPadding = 8.dp

/** Behind the menu: the window's surface, where a shadow shows. */
private val BackdropSize = 600.dp

/**
 * The menu's container (ADR 0004, amendment of 2026-12-17; `DESIGN_SYSTEM.md` section 11), through [AppMenu], with no
 * `NavDisplay`: Material's `DropdownMenu`, 320dp wide, `surfaceContainerHighest`, 12dp corners, a level 2 shadow,
 * rows that set their own height, and [AppModalMenu]'s frame for the menu and for the sheet.
 */
class MenuTest {
    private var expanded by mutableStateOf(true)

    @Test
    fun theMenuIs320WideWithANarrowRowAndWithOneThatWantsMore() {
        for (label in listOf("A", LONG_LABEL.repeat(2))) {
            runComposeUiTest {
                setContent { Themed { Menu { AppText(label, modifier = Modifier.testTag(FIRST_ROW)) } } }
                waitForIdle()

                val content = boundsOf(CONTENT)
                assertEquals(MenuWidth.px(), content.width, "'${label.take(8)}': 320dp")
            }
        }
    }

    @Test
    fun atCompactDensityTheMenuIsStill320Wide() = runComposeUiTest {
        setContent { Themed(appDensity = AppDensity.Compact) { Menu { AppText("A") } } }
        waitForIdle()

        assertEquals(MenuWidth.px(), boundsOf(CONTENT).width)
    }

    @Test
    fun theMenuIsSurfaceContainerHighestWithTwelveDpCornersAndALevelTwoShadow() = runComposeUiTest {
        var colours = AppThemeSpec.light.colors
        setContent {
            Themed {
                colours = AppTheme.colors
                Backdrop { Menu { AppText("A") } }
            }
        }
        waitForIdle()
        val content = boundsOf(CONTENT)
        val pixels = window()
        val surfaceTop = content.top - MenuPadding.px()
        val surfaceBottom = content.bottom + MenuPadding.px()

        val inside = pixels.at(content.center.x, surfaceBottom - MenuPadding.px() / 2)
        assertTrue(inside.isNear(colours.surfaceContainerHighest, FILL_TOLERANCE), "The container: $inside")
        val corner = pixels.at(content.left + 1f, surfaceTop + 1f)
        assertFalse(corner.isNear(colours.surfaceContainerHighest, EDGE_TOLERANCE), "Rounded at the corner: $corner")
        val besideCorner = pixels.at(content.left + 12.dp.px(), surfaceTop + 1f)
        assertTrue(
            besideCorner.isNear(colours.surfaceContainerHighest, EDGE_TOLERANCE),
            "Square 12dp in: $besideCorner",
        )
        val below = pixels.at(content.center.x, surfaceBottom + 1f)
        val backdrop = pixels.at(content.center.x, surfaceBottom + 40.dp.px())
        assertTrue(backdrop.isNear(colours.surface, FILL_TOLERANCE), "The backdrop: $backdrop")
        assertTrue(below.luminance() < backdrop.luminance() - SHADOW_STEP, "A shadow under it: $below over $backdrop")
    }

    @Test
    fun theMenuIsAsTallAsItsRowsAndTheyGrowWithTheText() {
        val heights = listOf(1f, 2f).map { scale ->
            var height = 0f
            runComposeUiTest {
                setContent {
                    Themed(fontScale = scale) {
                        Menu {
                            AppText("A", modifier = Modifier.testTag(FIRST_ROW))
                            AppText("B")
                        }
                    }
                }
                waitForIdle()
                height = boundsOf(CONTENT).height
                assertEquals(boundsOf(FIRST_ROW).height * 2, height, "At ${scale}x: the rows' own height")
            }
            height
        }

        assertTrue(heights[1] > heights[0], "Taller at 200%: $heights")
    }

    /**
     * A menu taller than the window less Material's 48dp margins is centred and as tall as the window, and scrolls
     * inside it (`MenuPosition.kt`, the last vertical candidate; the amendment's "48dp from the top and bottom" holds
     * only for a menu that fits).
     */
    @Test
    fun atTwiceTheTextAMenuOfManyRowsScrollsInsideTheWindow() = runComposeUiTest {
        setContent {
            Themed(fontScale = 2f) {
                Menu {
                    repeat(MANY_ROWS) { index ->
                        val tag = if (index == MANY_ROWS - 1) LAST_ROW else "row-$index"
                        AppText("Row $index", modifier = Modifier.testTag(tag))
                    }
                }
            }
        }
        waitForIdle()

        val firstRow = boundsOf("row-0")
        assertEquals(MenuPadding.px(), firstRow.top, "From the window's top, inside Material's padding: $firstRow")
        onNodeWithTag(LAST_ROW).assertIsNotDisplayed()
        onNodeWithTag(LAST_ROW).performScrollTo().assertIsDisplayed()
        val last = boundsOf(LAST_ROW)
        assertEquals(
            WINDOW_HEIGHT_PX - MenuPadding.px(),
            last.bottom,
            "The last row scrolls in, at the window's bottom",
        )
    }

    @Test
    fun inTheMenuTheContentHasNoTitleRowAndNamesTheMenu() = runComposeUiTest {
        setContent {
            Themed {
                Box {
                    AppMenu(expanded = true, onDismissRequest = {}) { ModalMenu() }
                }
            }
        }
        waitForIdle()

        onNodeWithText(TITLE).assertDoesNotExist()
        onNodeWithContentDescription(CLOSE).assertDoesNotExist()
        onNode(SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, TITLE)).assertExists()
    }

    @Test
    fun outsideAMenuTheContentHasTheTitleRowAndClose() = runComposeUiTest {
        setContent { Themed { ModalMenu() } }
        waitForIdle()

        onNodeWithText(TITLE).assertExists()
        onNodeWithContentDescription(CLOSE).assertExists()
        onNodeWithTag(FIRST_ROW).assertExists()
    }

    @Test
    fun withReducedMotionTheMenuIsInPlaceAtOnceAndFadesIn() {
        val firstFrames = listOf(true, false).map { reduced ->
            var first: Rect? = null
            runComposeUiTest {
                expanded = false
                setContent { Themed(reducedMotion = reduced) { Backdrop { Menu { AppText("A") } } } }
                waitForIdle()
                mainClock.autoAdvance = false

                expanded = true
                repeat(OPENING_FRAMES) { mainClock.advanceTimeByFrame() }
                first = boundsOf(CONTENT)
                val firstColour = window().at(first.center.x, first.bottom + MenuPadding.px() / 2)
                mainClock.autoAdvance = true
                waitForIdle()
                val settled = boundsOf(CONTENT)
                val settledColour = window().at(settled.center.x, settled.bottom + MenuPadding.px() / 2)

                if (reduced) {
                    assertEquals(settled, first, "Reduced: in place on its first frame")
                    assertNotEquals(settledColour, firstColour, "Reduced: still fading in")
                } else {
                    assertNotEquals(settled, first, "Full motion: still growing")
                }
            }
            first
        }
        assertNotEquals(firstFrames[0], firstFrames[1])
    }

    @Composable
    private fun Menu(rows: @Composable () -> Unit) {
        Box {
            AppMenu(expanded = expanded, onDismissRequest = {}) {
                Column(Modifier.fillMaxWidth().testTag(CONTENT)) { rows() }
            }
        }
    }

    @Composable
    private fun ModalMenu() {
        AppModalMenu(TITLE, AppModalClose(CLOSE, onClick = {})) {
            AppText("Row", modifier = Modifier.testTag(FIRST_ROW))
        }
    }

    @Composable
    private fun Backdrop(content: @Composable () -> Unit) {
        Box(Modifier.size(BackdropSize).background(AppTheme.colors.surface).padding(top = 100.dp)) { content() }
    }
}

/** How much darker than the backdrop the pixel under the menu is, at least, with Material's level 2 shadow. */
private const val SHADOW_STEP = 0.01f

/** [tag]'s bounds in the window, in pixels. */
private fun ComposeUiTest.boundsOf(tag: String): Rect =
    onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode().boundsInWindow

/** The window as the screen shows it, every layer drawn. */
private fun ComposeUiTest.window(): PixelMap = onAllNodes(isRoot()).onFirst().captureToImage().toPixelMap()

private fun PixelMap.at(x: Float, y: Float): Color = this[x.roundToInt(), y.roundToInt()]

/** At the test's density of 1, a dp is a pixel. */
private fun Dp.px(): Float = value

private fun Color.luminance(): Float = (red + green + blue) / 3
