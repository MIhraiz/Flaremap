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
    fun asManyMinimumWidthTilesAsFitAndNeverFewerThanTwo() {
        // The grid's width and gap for windows of 320, 360, 392, 560, 575, 576, 599 and 600dp (no rail, then with the
        // rail), and of 840, 1200 (docked rail), 1600 and 2000dp.
        val cases = listOf(
            288.dp to 8.dp,
            328.dp to 8.dp,
            360.dp to 8.dp,
            528.dp to 8.dp,
            543.dp to 8.dp,
            544.dp to 8.dp,
            567.dp to 8.dp,
            552.dp to 12.dp,
            440.dp to 12.dp,
            664.dp to 16.dp,
            916.dp to 16.dp,
            1316.dp to 16.dp,
            1716.dp to 16.dp,
        )
        val columns = cases.map { (width, gap) -> bentoColumns(width, gap, 176.dp, fontScale = 1f) }

        assertEquals(listOf(2, 2, 2, 2, 2, 3, 3, 3, 2, 3, 4, 6, 9), columns)
    }

    @Test
    fun theCompactMinimumFitsMoreColumns() {
        val cases = listOf(288.dp to 8.dp, 567.dp to 8.dp, 1032.dp to 12.dp, 1716.dp to 12.dp)
        val columns = cases.map { (width, gap) -> bentoColumns(width, gap, 144.dp, fontScale = 1f) }

        assertEquals(listOf(2, 3, 6, 11), columns)
    }

    @Test
    fun fromOneAndAHalfTimesTheFontSizeTheMinimumGrowsAndOneColumnMayBeLeft() {
        fun columns(width: Dp, scale: Float, gap: Dp = 8.dp) = bentoColumns(width, gap, 176.dp, scale)

        assertEquals(2, columns(328.dp, 1.49f), "Still two below 1.5")
        assertEquals(4, columns(916.dp, 1.49f, 16.dp), "The minimum does not grow below 1.5")
        // Phones of 320, 360 and 412dp with 16dp margins, at 150% and 200%.
        for (width in listOf(288.dp, 328.dp, 380.dp)) {
            for (scale in listOf(1.5f, 2f)) assertEquals(1, columns(width, scale), "$width at $scale")
        }
        assertEquals(1, columns(100.dp, 2f), "Never none")
        // Two tiles of 176dp at 1.5 and the gap between them are 536dp.
        assertEquals(2, columns(536.dp, 1.5f))
        assertEquals(1, columns(535.dp, 1.5f))
        assertEquals(6, columns(1716.dp, 1.5f, 16.dp), "No most")
        assertEquals(4, columns(1716.dp, 2f, 16.dp))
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
    fun aWideGridUsesItsWholeWidthFromTheStartAtBothDensities() = runComposeUiTest {
        var density by mutableStateOf(AppDensity.Default)
        var direction by mutableStateOf(LayoutDirection.Ltr)
        setContent {
            Themed(language = direction.language, appDensity = density) {
                AppWindowSizeProvider(AppWindowSize.Large) {
                    Box(Modifier.requiredWidth(1716.dp).testTag(WIDE)) {
                        AppBentoGrid { repeat(12) { AppBentoTile(Modifier.testTag("$it")) {} } }
                    }
                }
            }
        }

        for ((profile, columns) in listOf(AppDensity.Default to 9, AppDensity.Compact to 11)) {
            for (way in LayoutDirection.entries) {
                density = profile
                direction = way
                waitForIdle()
                val whole = bounds(WIDE)
                val first = bounds("0")
                val last = bounds("${columns - 1}")
                assertNear(0.dp, fromStart(whole, first, way), "$profile $way: the first at the start")
                assertNear(whole.width - last.width, fromStart(whole, last, way), "$profile $way: the last at the end")
                assertNear(first.top, last.top, "$profile $way: $columns in a row")
                assertTrue(bounds("$columns").top >= first.bottom, "$profile $way: no more than $columns")
            }
        }
    }

    /**
     * Two columns are the narrowest tiles the grid makes. On 320 and 360dp phones (grids of 288 and 328dp) the ring in
     * a card there is its full 96dp at 100% text, and at 149% it is narrower than full but not under 64dp times the
     * scale (S1267).
     */
    @Test
    fun theRingStaysWholeInATileOfTwoColumnsOnAPhone() = runComposeUiTest {
        var width by mutableStateOf(288.dp)
        var scale by mutableFloatStateOf(1f)
        setContent {
            Themed(fontScale = scale) {
                AppBentoGrid(Modifier.width(width)) {
                    AppBentoTile(Modifier.testTag(A)) {
                        AppCard(readableWidth = false) {
                            AppTodayRing(0.75f, "3/4", "3 of 4", Modifier.testTag(WIDE))
                        }
                    }
                    AppBentoTile(Modifier.testTag(B)) {}
                }
            }
        }

        // The grid's width, the font scale and the ring's side: the tile less the card's 16dp of padding each side.
        for ((grid, font, side) in listOf(
            Triple(288.dp, 1f, 96.dp),
            Triple(328.dp, 1f, 96.dp),
            Triple(288.dp, 1.49f, 108.dp),
            Triple(328.dp, 1.49f, 128.dp),
        )) {
            width = grid
            scale = font
            waitForIdle()
            val (tile, ring) = listOf(A, WIDE).map { bounds(it) }
            val card = onNodeWithTag(CARD_SURFACE_TAG, useUnmergedTree = true).getUnclippedBoundsInRoot()
            assertNear((grid - 8.dp) / 2, tile.width, "$grid at $font: two columns")
            assertNear(side, ring.width, "$grid at $font")
            assertNear(side, ring.height, "$grid at $font")
            assertTrue(ring.width >= 64.dp * font, "$grid at $font: under the ring's minimum")
            assertTrue(ring.left >= card.left && ring.right <= card.right, "$grid at $font: inside the card across")
            assertTrue(ring.top >= card.top && ring.bottom <= card.bottom, "$grid at $font: inside the card down")
        }
    }

    /**
     * The 720dp rule is for a text card; a tile's card is as wide as its tile, and the row as high as it is there. Only
     * large text makes a tile that wide: at twice the font size a 1000dp grid has two columns.
     */
    @Test
    fun aCardInATileWiderThan720dpFillsIt() {
        for (clickable in listOf(false, true)) {
            runComposeUiTest {
                setContent {
                    Themed(fontScale = 2f) {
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
