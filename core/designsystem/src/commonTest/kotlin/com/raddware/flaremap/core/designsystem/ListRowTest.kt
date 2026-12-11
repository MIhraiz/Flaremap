package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val ROW = "row"
private const val NAME = "amber sample"
private const val LINE = "A short line of sample text"
private val RowWidth = 320.dp
private val NarrowWidth = 200.dp

/**
 * A11Y-01, A11Y-03, A11Y-04, A11Y-05, UI-05 and UI-15 for the list row, its selected pill and its letter mark (proof
 * slice design, c3 and c4).
 */
class ListRowTest {
    @Test
    fun theRowIsOneButtonReadAsTheNameThenTheLineThatClicks() = runComposeUiTest {
        var clicks = 0
        setContent { OnSurface { LetterAppListRow(NAME, onClick = { clicks++ }, modifier = Tagged, line = LINE) } }

        onNodeWithTag(ROW)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .assert(readAs(NAME, LINE))
            .performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun aSelectedRowIsReadAsSelectedAndAnUnselectedOneHasNoSelectedState() = runComposeUiTest {
        setContent {
            OnSurface {
                Column {
                    LetterAppListRow(NAME, onClick = {}, modifier = Modifier.testTag("on"), selected = true)
                    LetterAppListRow(NAME, onClick = {}, modifier = Modifier.testTag("off"))
                }
            }
        }

        onNodeWithTag("on").assert(SemanticsMatcher.expectValue(SemanticsProperties.Selected, true))
        onNodeWithTag("off").assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Selected))
    }

    @Test
    fun withoutALineTheRowShowsOnlyTheNameAndIsStill64dp() = runComposeUiTest {
        setContent { OnSurface { LetterAppListRow(NAME, onClick = {}, modifier = Tagged) } }

        onNodeWithTag(ROW).assert(readAs(NAME))
        assertEquals(64.dp, onNodeWithTag(ROW).getBoundsInRoot().height)
    }

    @Test
    fun aTwoLineRowIs64dp() = runComposeUiTest {
        setContent { OnSurface { LetterAppListRow(NAME, onClick = {}, modifier = Tagged, line = LINE) } }

        assertEquals(64.dp, onNodeWithTag(ROW).getBoundsInRoot().height)
    }

    @Test
    fun theRowGrowsWithItsTextAtTwiceTheFontSize() {
        fun heightAt(fontScale: Float): Dp {
            var height = 0.dp
            runComposeUiTest {
                setContent {
                    Themed(fontScale = fontScale) {
                        LetterAppListRow(
                            LONG_LABEL,
                            onClick = {},
                            modifier = Modifier.testTag(ROW).width(NarrowWidth),
                            line = LONG_LABEL,
                        )
                    }
                }
                height = onNodeWithTag(ROW).getBoundsInRoot().height
            }
            return height
        }

        val normal = heightAt(1f)
        val large = heightAt(2f)
        assertTrue(large > normal, "$large at 200% is not taller than $normal at 100%")
    }

    @Test
    fun theLetterMarkIs40dpWithTheNamesFirstLetterThatIsNotRead() = runComposeUiTest {
        setContent { OnSurface { LetterAppListRow(NAME, onClick = {}, modifier = Tagged, line = LINE) } }

        val mark = onNodeWithTag(LETTER_MARK_TAG, useUnmergedTree = true).getBoundsInRoot()
        assertEquals(40.dp, mark.width)
        assertEquals(40.dp, mark.height)
        onNodeWithText("A").assertDoesNotExist()
        onNodeWithTag(ROW).assert(readAs(NAME, LINE))
    }

    @Test
    fun thePlainRowHasNoLetterMark() = runComposeUiTest {
        setContent { OnSurface { AppListRow(NAME, onClick = {}, modifier = Tagged, line = LINE) } }

        onNodeWithTag(LETTER_MARK_TAG, useUnmergedTree = true).assertDoesNotExist()
        onNodeWithTag(FORWARD_TAG, useUnmergedTree = true).assertExists()
    }

    @Test
    fun theFirstLetterIsACapitalAndKeepsASurrogatePairWhole() {
        assertEquals("A", "amber sample".firstLetter())
        assertEquals("B", "  Birch".firstLetter())
        assertEquals("𝐀", "𝐀 bold".firstLetter())
        assertEquals("", "".firstLetter())
    }

    @Test
    fun theUnselectedRowIsClearWithAContainerHighMark() = runComposeUiTest {
        setContent { OnSurface { LetterAppListRow(NAME, onClick = {}, modifier = Tagged, line = LINE) } }
        val colors = AppThemeSpec.light.colors

        assertTrue(rowFill().isNear(colors.surface, FILL_TOLERANCE), "no pill behind an unselected row")
        val mark = markFill()
        assertTrue(mark.isNear(colors.surfaceContainerHigh, FILL_TOLERANCE), "the mark is surfaceContainerHigh")
    }

    @Test
    fun theSelectedRowIsAPrimaryContainerPillWithATintedMark() = runComposeUiTest {
        setContent {
            OnSurface { LetterAppListRow(NAME, onClick = {}, modifier = Tagged, line = LINE, selected = true) }
        }
        val colors = AppThemeSpec.light.colors

        assertTrue(rowFill().isNear(colors.primaryContainer, FILL_TOLERANCE), "the pill is primaryContainer")
        val tint = colors.onPrimaryContainer.copy(alpha = SELECTED_MARK_ALPHA).compositeOver(colors.primaryContainer)
        assertTrue(markFill().isNear(tint, FILL_TOLERANCE), "the mark is onPrimaryContainer at 12% on the pill")
    }

    @Test
    fun theMarkTextAndForwardIconSitAt16dpSpacingInBothDirections() {
        for (direction in LayoutDirection.entries) {
            runComposeUiTest {
                setContent {
                    OnSurface(direction) { LetterAppListRow(NAME, onClick = {}, modifier = Tagged, line = LINE) }
                }
                val row = onNodeWithTag(ROW).getBoundsInRoot()
                val mark = onNodeWithTag(LETTER_MARK_TAG, useUnmergedTree = true).getBoundsInRoot()
                val name = onNodeWithText(NAME, useUnmergedTree = true).getBoundsInRoot()
                val forward = onNodeWithTag(FORWARD_TAG, useUnmergedTree = true).getBoundsInRoot()

                assertEquals(16.dp, fromStart(row, mark, direction), "$direction: the mark's start")
                assertEquals(72.dp, fromStart(row, name, direction), "$direction: the name's start")
                assertEquals(16.dp, fromEnd(row, forward, direction), "$direction: the forward icon's end")
                assertEquals(24.dp, forward.width)
            }
        }
    }

    @Test
    fun aFocusedRowHasTheRingAndAnUnfocusedOneHasNot() = runComposeUiTest {
        setContent {
            Themed {
                Box(Modifier.testTag(FRAME_TAG).background(AppTheme.colors.surface).padding(8.dp)) {
                    LetterAppListRow(NAME, onClick = {}, modifier = Modifier.testTag(ROW).width(RowWidth))
                }
            }
        }

        assertFalse(ringIsDrawn(ROW), "no ring before focus")
        onNodeWithTag(ROW).requestFocus()
        waitForIdle()
        assertTrue(ringIsDrawn(ROW), "the focus ring after focus")
    }

    @Test
    fun atTwiceTheFontSizeTheTextHas8dpAboveAndBelowAndTheMarkAndIconStayCentred() = runComposeUiTest {
        setContent {
            Themed(fontScale = 2f) {
                LetterAppListRow(LONG_LABEL, onClick = {}, modifier = Modifier.testTag(ROW).width(NarrowWidth))
            }
        }
        val row = onNodeWithTag(ROW).getBoundsInRoot()
        val name = onNodeWithText(LONG_LABEL, useUnmergedTree = true).getBoundsInRoot()
        val mark = onNodeWithTag(LETTER_MARK_TAG, useUnmergedTree = true).getBoundsInRoot()
        val forward = onNodeWithTag(FORWARD_TAG, useUnmergedTree = true).getBoundsInRoot()

        assertEquals(8.dp, name.top - row.top, "above the text")
        assertEquals(8.dp, row.bottom - name.bottom, "below the text")
        assertEquals(row.top + row.height / 2, mark.top + mark.height / 2, "the mark is centred")
        assertEquals(row.top + row.height / 2, forward.top + forward.height / 2, "the forward icon is centred")
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun thePillHas32dpCornersAndKeepsThemWhenHovered() = runComposeUiTest {
        setContent {
            OnSurface { LetterAppListRow(NAME, onClick = {}, modifier = Tagged, line = LINE, selected = true) }
        }
        val fill = AppThemeSpec.light.colors.primaryContainer
        // 1.5dp down, a 32dp corner's fill starts about 22.3dp in (Material's 16dp hovered corner: about 9.4dp).
        assertTrue(abs(cornerFillStart(fill) - 22.3f) <= 1f, "the corner: ${cornerFillStart(fill)}dp")

        onNodeWithTag(ROW).performMouseInput { moveTo(center) }
        waitForIdle()
        assertTrue(abs(cornerFillStart(fill) - 22.3f) <= 1.5f, "hovered: ${cornerFillStart(fill)}dp")
    }

    @Test
    fun selectingARowFadesItsPillInAndDeselectingFadesItOut() = runComposeUiTest {
        var selected by mutableStateOf(false)
        setContent {
            OnSurface { LetterAppListRow(NAME, onClick = {}, modifier = Tagged, line = LINE, selected = selected) }
        }
        waitForIdle()
        val colors = AppThemeSpec.light.colors

        // Material's own colour fade (owner, 2026-12-05, proof slice REVIEW.md d34): not there at once, then settled.
        mainClock.autoAdvance = false
        selected = true
        mainClock.advanceTimeByFrame()
        mainClock.advanceTimeByFrame()
        assertFalse(rowFill().isNear(colors.primaryContainer, FILL_TOLERANCE), "fading in: ${rowFill()}")
        mainClock.autoAdvance = true
        waitForIdle()
        assertTrue(rowFill().isNear(colors.primaryContainer, FILL_TOLERANCE), "settled: ${rowFill()}")

        selected = false
        waitForIdle()
        assertTrue(rowFill().isNear(colors.surface, FILL_TOLERANCE), "cleared: ${rowFill()}")
    }

    @Test
    fun aWrappedNameEnds16dpBeforeTheForwardIconInBothDirections() {
        for (direction in LayoutDirection.entries) {
            runComposeUiTest {
                setContent {
                    OnSurface(direction) {
                        AppListRow(LONG_LABEL, onClick = {}, modifier = Modifier.testTag(ROW).width(NarrowWidth))
                    }
                }
                val row = onNodeWithTag(ROW).getBoundsInRoot()
                val name = onNodeWithText(LONG_LABEL, useUnmergedTree = true).getBoundsInRoot()
                val forward = onNodeWithTag(FORWARD_TAG, useUnmergedTree = true).getBoundsInRoot()

                val gap = fromEnd(row, name, direction) - fromEnd(row, forward, direction) - forward.width
                assertEquals(16.dp, gap, "$direction: between the name and the forward icon")
            }
        }
    }

    @Test
    fun inASelectedRowTheForwardIconIsOnPrimaryContainer() = runComposeUiTest {
        setContent { OnSurface { AppListRow(NAME, onClick = {}, modifier = Tagged, line = LINE, selected = true) } }
        val colors = AppThemeSpec.light.colors
        val pixels = onNodeWithTag(FORWARD_TAG, useUnmergedTree = true).captureToImage().toPixelMap()

        fun count(colour: Color) = (0 until pixels.width).sumOf { x ->
            (0 until pixels.height).count { y -> pixels[x, y].isNear(colour, EDGE_TOLERANCE) }
        }
        assertTrue(count(colors.onPrimaryContainer) > 0, "drawn in onPrimaryContainer")
        assertEquals(0, count(colors.onSurfaceVariant), "not in onSurfaceVariant")
    }

    @Test
    fun aTapOnTheLetterMarkOpensTheRow() = runComposeUiTest {
        var clicks = 0
        setContent { OnSurface { LetterAppListRow(NAME, onClick = { clicks++ }, modifier = Tagged, line = LINE) } }

        onNodeWithTag(LETTER_MARK_TAG, useUnmergedTree = true).performTouchInput { click(center) }
        assertEquals(1, clicks)
    }

    @Test
    fun theLetterIsCentredInItsRoundedSquareInItsColour() {
        for (selected in listOf(false, true)) {
            runComposeUiTest {
                setContent {
                    OnSurface { LetterAppListRow(NAME, onClick = {}, modifier = Tagged, selected = selected) }
                }
                val colors = AppThemeSpec.light.colors
                val pixels = onNodeWithTag(LETTER_MARK_TAG, useUnmergedTree = true).captureToImage().toPixelMap()
                val ink = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant
                val fill = if (selected) {
                    colors.onPrimaryContainer.copy(alpha = SELECTED_MARK_ALPHA).compositeOver(colors.primaryContainer)
                } else {
                    colors.surfaceContainerHigh
                }
                val letter = (0 until pixels.width).flatMap { x ->
                    (0 until pixels.height).filter { y -> pixels[x, y].isNear(ink, EDGE_TOLERANCE) }.map { x to it }
                }

                val core = letter.count { (x, y) -> pixels[x, y].isNear(ink, FILL_TOLERANCE) }
                assertTrue(core >= 10, "selected $selected: the letter in its colour, $core pixels")
                val middleX = letter.map { it.first }.average() / pixels.width
                val middleY = letter.map { it.second }.average() / pixels.height
                assertTrue(abs(middleX - 0.5) < 0.06 && abs(middleY - 0.5) < 0.06, "centred: $middleX, $middleY")
                assertTrue(pixels[pixels.width / 2, 2].isNear(fill, FILL_TOLERANCE), "selected $selected: the fill")
                // The avatar's rounded square (S142): filled 5dp in on the diagonal, where a circle is not, and
                // clear at the very corner.
                val inset = pixels.width / 8
                assertTrue(pixels[inset, inset].isNear(fill, FILL_TOLERANCE), "selected $selected: not a circle")
                assertFalse(pixels[1, 1].isNear(fill, FILL_TOLERANCE), "selected $selected: rounded corners")
            }
        }
    }

    @Test
    fun theMarkShowsTheFirstLetterOfTheName() {
        fun markOf(name: String): IntArray {
            var pixels = IntArray(0)
            runComposeUiTest {
                setContent { OnSurface { LetterAppListRow(name, onClick = {}, modifier = Tagged) } }
                val image = onNodeWithTag(LETTER_MARK_TAG, useUnmergedTree = true).captureToImage().toPixelMap()
                pixels = IntArray(image.width * image.height) { image[it % image.width, it / image.width].toArgb() }
            }
            return pixels
        }

        val amber = markOf(NAME)
        assertContentEquals(amber, markOf("Apple"), "the same first letter draws the same mark")
        assertFalse(amber.contentEquals(markOf("bravo")), "another first letter draws another")
    }

    /** How far in from the start, 1.5dp below the top, the row's [fill] begins. */
    private fun ComposeUiTest.cornerFillStart(fill: Color): Float {
        val pixels = onNodeWithTag(ROW).captureToImage().toPixelMap()
        val scale = pixels.width / RowWidth.value
        val row = (scale * 1.5f).toInt()
        val start = (0 until pixels.width).first { pixels[it, row].isNear(fill, EDGE_TOLERANCE) }
        return start / scale
    }

    /** The row's fill near its end edge, at its vertical middle, clear of the forward icon. */
    private fun ComposeUiTest.rowFill(): Color {
        val pixels = onNodeWithTag(ROW).captureToImage().toPixelMap()
        return pixels[pixels.width - (pixels.width / RowWidth.value * 4).roundToInt(), pixels.height / 2]
    }

    /** The mark's fill just inside its top edge, above the letter. */
    private fun ComposeUiTest.markFill(): Color {
        val pixels: PixelMap = onNodeWithTag(LETTER_MARK_TAG, useUnmergedTree = true).captureToImage().toPixelMap()
        return pixels[pixels.width / 2, pixels.height / 10]
    }
}

private val Tagged = Modifier.testTag(ROW).width(RowWidth)

/** [content] in the light theme on its `surface`, in [direction]. */
@Composable
private fun OnSurface(direction: LayoutDirection = LayoutDirection.Ltr, content: @Composable () -> Unit) {
    Themed(language = direction.language) { Box(Modifier.background(AppTheme.colors.surface)) { content() } }
}

/** The merged text a screen reader reads, in order. */
private fun readAs(vararg texts: String) =
    SemanticsMatcher.expectValue(SemanticsProperties.Text, texts.map { AnnotatedString(it) })
