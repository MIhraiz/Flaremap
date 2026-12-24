package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val GRID = "grid"
private const val A = "a"
private const val B = "b"
private const val C = "c"
private const val WIDE = "wide"

/** The test window is 1024dp wide, so every width here fits it except the widest. */
private val Phone = 328.dp

/** The bento grid (`DESIGN_SYSTEM.md` sections 6.1 and 10; Today `HANDOFF.md` sections 2 and 3). */
class BentoGridTest {
    @Test
    fun theWindowSizeGivesTwoFourOrSixColumns() {
        val columns = AppWindowSize.entries.map { bentoColumns(it, 328.dp, 8.dp, 176.dp, fontScale = 1f) }

        assertEquals(listOf(2, 4, 6, 6), columns)
        assertEquals(2, bentoColumns(AppWindowSize.Compact, 288.dp, 8.dp, 176.dp, fontScale = 1.3f))
    }

    @Test
    fun largeTextTakesColumnsAwayByTheTileMinimumWidth() {
        fun columns(window: AppWindowSize, width: Dp, scale: Float, min: Dp = 176.dp) =
            bentoColumns(window, width, 8.dp, min, scale)

        // Phones of 320, 360 and 412dp with 16dp margins, at 200%.
        for (width in listOf(288.dp, 328.dp, 380.dp)) assertEquals(1, columns(AppWindowSize.Compact, width, 2f))
        assertEquals(1, columns(AppWindowSize.Compact, 100.dp, 2f), "Never none")
        // Two tiles of 176dp at 1.5 and the gap between them are 536dp.
        assertEquals(2, columns(AppWindowSize.Medium, 536.dp, 1.5f))
        assertEquals(1, columns(AppWindowSize.Medium, 535.dp, 1.5f))
        assertEquals(2, columns(AppWindowSize.Compact, 599.dp, 1.5f), "No more than the window's")
        assertEquals(4, columns(AppWindowSize.Large, 1200.dp, 2f, min = 144.dp))
    }

    @Test
    fun tilesAreEqualColumnsInOrderWithTheCardGapAndTheRowHeightAtBothDensities() = runComposeUiTest {
        var density by mutableStateOf(AppDensity.Default)
        setContent { Themed(appDensity = density) { Grid() } }

        for ((profile, row) in listOf(AppDensity.Default to 168.dp, AppDensity.Compact to 128.dp)) {
            density = profile
            waitForIdle()
            val (a, b, wide) = listOf(A, B, WIDE).map { bounds(it) }
            val c = bounds(C)
            val column = (Phone - 8.dp) / 2
            assertNear(column, a.width, "$profile: a column")
            assertNear(column, b.width, "$profile")
            assertNear(8.dp, b.left - a.right, "$profile: the gap across")
            assertNear(a.top, b.top, "$profile: one row")
            assertNear(row, a.height, "$profile: the row")
            assertNear(Phone, wide.width, "$profile: both columns")
            assertNear(8.dp, wide.top - a.bottom, "$profile: the gap down")
            assertNear(8.dp, c.top - wide.bottom, "$profile")
            assertNear(bounds(GRID).bottom, c.bottom, "$profile: no gap after the last row")
        }
    }

    @Test
    fun aRowIsAsHighAsItsTallestTileAndItsTilesEquallySo() = runComposeUiTest {
        setContent {
            Themed {
                AppBentoGrid(Modifier.width(Phone)) {
                    AppBentoTile(Modifier.testTag(A)) {}
                    AppBentoTile(Modifier.testTag(B)) { Box(Modifier.height(200.dp)) }
                }
            }
        }

        assertNear(200.dp, bounds(A).height, "The short one")
        assertNear(200.dp, bounds(B).height, "The tall one")
    }

    @Test
    fun aWideTileThatDoesNotFitStartsTheNextRowAndArabicMirrors() = runComposeUiTest {
        var direction by mutableStateOf(LayoutDirection.Ltr)
        setContent {
            Themed(language = direction.language) {
                AppBentoGrid(Modifier.width(Phone).testTag(GRID)) {
                    AppBentoTile(Modifier.testTag(A)) {}
                    AppBentoTile(Modifier.testTag(WIDE), AppBentoSpan.Double) {}
                }
            }
        }

        for (way in LayoutDirection.entries) {
            direction = way
            waitForIdle()
            val (grid, a, wide) = listOf(GRID, A, WIDE).map { bounds(it) }
            assertNear(0.dp, fromStart(grid, a, way), "$way: the first at the start")
            assertTrue(wide.top >= a.bottom, "$way: the wide one is below")
            assertNear(Phone, wide.width, "$way")
        }
    }

    @Test
    fun atTwiceTheFontSizeAPhoneHasOneColumn() = runComposeUiTest {
        var scale by mutableFloatStateOf(1f)
        setContent { Themed(fontScale = scale) { Grid() } }

        scale = 2f
        waitForIdle()

        val tiles = listOf(A, B, WIDE, C).map { bounds(it) }
        for (tile in tiles) assertNear(Phone, tile.width, "Full width")
        for ((above, below) in tiles.zipWithNext()) assertNear(8.dp, below.top - above.bottom, "One under another")
    }

    @Test
    fun theContentIsAtMost1200dpAndCentred() = runComposeUiTest {
        setContent {
            Themed {
                AppWindowSizeProvider(AppWindowSize.Large) {
                    Box(Modifier.requiredWidth(1600.dp).testTag(WIDE)) {
                        AppBentoGrid(Modifier.testTag(GRID)) { repeat(6) { AppBentoTile(Modifier.testTag("$it")) {} } }
                    }
                }
            }
        }

        val whole = bounds(WIDE)
        val first = bounds("0")
        val last = bounds("5")
        assertNear(BentoMaxWidth, last.right - first.left, "The content")
        assertNear(first.left - whole.left, whole.right - last.right, "Centred")
        assertNear(first.top, last.top, "Six in a row")
    }

    /** The 720dp rule is for a text card; a tile's card is as wide as its tile, and the row as high as it is there. */
    @Test
    fun aCardInATileWiderThan720dpFillsIt() {
        for (clickable in listOf(false, true)) {
            runComposeUiTest {
                setContent {
                    Themed {
                        AppBentoGrid(Modifier.requiredWidth(1000.dp)) {
                            AppBentoTile(Modifier.testTag(WIDE), AppBentoSpan.Double) {
                                if (clickable) {
                                    AppCard(onClick = {}, readableWidth = false) { AppText(LONG_LABEL) }
                                } else {
                                    AppCard(readableWidth = false) { AppText(LONG_LABEL) }
                                }
                            }
                        }
                    }
                }
                val card = onNodeWithTag(CARD_SURFACE_TAG, useUnmergedTree = true).getUnclippedBoundsInRoot()

                assertNear(1000.dp, bounds(WIDE).width, "clickable $clickable: the tile")
                assertNear(1000.dp, card.width, "clickable $clickable: the card")
                assertNear(bounds(WIDE).height, card.height, "clickable $clickable: the card's height")
            }
        }
    }

    /**
     * A screen reader orders by place unless a tile is one traversal group. The order it then reads in cannot be asked
     * of a test, so this holds the groups: each text's group holds that tile's texts and no other's.
     */
    @Test
    fun eachTileIsItsOwnTraversalGroup() = runComposeUiTest {
        setContent {
            Themed {
                AppBentoGrid(Modifier.width(Phone)) {
                    for (tile in listOf(A, B)) {
                        AppBentoTile {
                            AppCard(readableWidth = false) {
                                AppText("$tile label")
                                AppText("$tile value")
                            }
                        }
                    }
                }
            }
        }

        for (tile in listOf(A, B)) {
            val start = onNodeWithText("$tile label", useUnmergedTree = true).fetchSemanticsNode()
            val group = generateSequence(start) { it.parent }
                .firstOrNull { it.config.getOrNull(SemanticsProperties.IsTraversalGroup) == true }
            assertEquals(listOf("$tile label", "$tile value"), group?.let(::texts), "tile $tile")
        }
    }

    private fun texts(node: SemanticsNode): List<String> =
        node.config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text } + node.children.flatMap(::texts)

    private fun ComposeUiTest.bounds(tag: String): DpRect = onNodeWithTag(tag).getUnclippedBoundsInRoot()

    private fun assertNear(expected: Dp, actual: Dp, what: String) =
        assertTrue(abs((expected - actual).value) <= 1f, "$what: $actual, not $expected")
}

/** Two single tiles, a wide one and a single one, 328dp wide. */
@Composable
private fun Grid() {
    AppBentoGrid(Modifier.width(Phone).testTag(GRID)) {
        AppBentoTile(Modifier.testTag(A)) {}
        AppBentoTile(Modifier.testTag(B)) {}
        AppBentoTile(Modifier.testTag(WIDE), AppBentoSpan.Double) {}
        AppBentoTile(Modifier.testTag(C)) {}
    }
}
