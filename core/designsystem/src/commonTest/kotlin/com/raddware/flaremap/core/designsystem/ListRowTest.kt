package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val ROW = "row"
private const val FRAME = "frame"
private const val NAME = "amber sample"
private const val LINE = "A short line of sample text"
private val RowWidth = 320.dp
private val NarrowWidth = 200.dp

/** How far a flat fill may be from the expected colour; the nearest tokens here differ by about 0.024. */
private const val CHANNEL_TOLERANCE = 0.01f

/**
 * A11Y-01, A11Y-03, A11Y-04, A11Y-05, UI-05 and UI-15 for the list row, its selected pill and its letter circle (proof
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
    fun theLetterCircleIsA40dpCircleWithTheNamesFirstLetterThatIsNotRead() = runComposeUiTest {
        setContent { OnSurface { LetterAppListRow(NAME, onClick = {}, modifier = Tagged, line = LINE) } }

        val circle = onNodeWithTag(LETTER_CIRCLE_TAG, useUnmergedTree = true).getBoundsInRoot()
        assertEquals(40.dp, circle.width)
        assertEquals(40.dp, circle.height)
        onNodeWithText("A").assertDoesNotExist()
        onNodeWithTag(ROW).assert(readAs(NAME, LINE))
    }

    @Test
    fun thePlainRowHasNoLetterCircle() = runComposeUiTest {
        setContent { OnSurface { AppListRow(NAME, onClick = {}, modifier = Tagged, line = LINE) } }

        onNodeWithTag(LETTER_CIRCLE_TAG, useUnmergedTree = true).assertDoesNotExist()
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
    fun theUnselectedRowIsClearWithAContainerHighCircle() = runComposeUiTest {
        setContent { OnSurface { LetterAppListRow(NAME, onClick = {}, modifier = Tagged, line = LINE) } }
        val colors = AppThemeSpec.light.colors

        assertTrue(rowFill().isNear(colors.surface), "no pill behind an unselected row")
        assertTrue(circleFill().isNear(colors.surfaceContainerHigh), "the circle is surfaceContainerHigh")
    }

    @Test
    fun theSelectedRowIsAPrimaryContainerPillWithATintedCircle() = runComposeUiTest {
        setContent {
            OnSurface { LetterAppListRow(NAME, onClick = {}, modifier = Tagged, line = LINE, selected = true) }
        }
        val colors = AppThemeSpec.light.colors

        assertTrue(rowFill().isNear(colors.primaryContainer), "the pill is primaryContainer")
        val tint = colors.onPrimaryContainer.copy(alpha = SELECTED_CIRCLE_ALPHA).compositeOver(colors.primaryContainer)
        assertTrue(circleFill().isNear(tint), "the circle is onPrimaryContainer at 12% on the pill")
    }

    @Test
    fun theCircleTextAndForwardIconSitAt16dpSpacingInBothDirections() {
        for (direction in LayoutDirection.entries) {
            runComposeUiTest {
                setContent {
                    OnSurface(direction) { LetterAppListRow(NAME, onClick = {}, modifier = Tagged, line = LINE) }
                }
                val row = onNodeWithTag(ROW).getBoundsInRoot()
                val circle = onNodeWithTag(LETTER_CIRCLE_TAG, useUnmergedTree = true).getBoundsInRoot()
                val name = onNodeWithText(NAME, useUnmergedTree = true).getBoundsInRoot()
                val forward = onNodeWithTag(FORWARD_TAG, useUnmergedTree = true).getBoundsInRoot()

                assertEquals(16.dp, fromStart(row, circle, direction), "$direction: the circle's start")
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
                Box(Modifier.testTag(FRAME).background(AppTheme.colors.surface).padding(8.dp)) {
                    LetterAppListRow(NAME, onClick = {}, modifier = Modifier.testTag(ROW).width(RowWidth))
                }
            }
        }

        assertFalse(ringIsDrawn(), "no ring before focus")
        onNodeWithTag(ROW).requestFocus()
        waitForIdle()
        assertTrue(ringIsDrawn(), "the focus ring after focus")
    }

    /** The row's fill near its end edge, at its vertical middle, clear of the forward icon. */
    private fun ComposeUiTest.rowFill(): Color {
        val pixels = onNodeWithTag(ROW).captureToImage().toPixelMap()
        return pixels[pixels.width - (pixels.width / RowWidth.value * 4).roundToInt(), pixels.height / 2]
    }

    /** The circle's fill just inside its top edge, above the letter. */
    private fun ComposeUiTest.circleFill(): Color {
        val pixels: PixelMap = onNodeWithTag(LETTER_CIRCLE_TAG, useUnmergedTree = true).captureToImage().toPixelMap()
        return pixels[pixels.width / 2, pixels.height / 10]
    }

    /** Whether `onSurface` is painted where the ring would be, outside the row's start edge at its middle. */
    private fun ComposeUiTest.ringIsDrawn(): Boolean {
        val frame = onNodeWithTag(FRAME).getBoundsInRoot()
        val control = onNodeWithTag(ROW).getBoundsInRoot()
        val pixels = onNodeWithTag(FRAME).captureToImage().toPixelMap()
        val scale = pixels.width / frame.width.value
        val ringCentre = control.left - frame.left - FocusRingOffset - FocusRingWidth / 2
        val x = (ringCentre.value * scale).roundToInt()
        val y = ((control.top - frame.top + control.height / 2).value * scale).roundToInt()
        return pixels[x, y].isNear(AppThemeSpec.light.colors.onSurface, tolerance = 0.06f)
    }
}

private val Tagged = Modifier.testTag(ROW).width(RowWidth)

/** [content] in the light theme on its `surface`, in [direction]. */
@Composable
private fun OnSurface(direction: LayoutDirection = LayoutDirection.Ltr, content: @Composable () -> Unit) {
    Themed(direction = direction) { Box(Modifier.background(AppTheme.colors.surface)) { content() } }
}

/** The merged text a screen reader reads, in order. */
private fun readAs(vararg texts: String) =
    SemanticsMatcher.expectValue(SemanticsProperties.Text, texts.map { AnnotatedString(it) })

/** How far [inner]'s start edge is from [outer]'s, in [direction]. */
private fun fromStart(outer: DpRect, inner: DpRect, direction: LayoutDirection): Dp = when (direction) {
    LayoutDirection.Ltr -> inner.left - outer.left
    LayoutDirection.Rtl -> outer.right - inner.right
}

/** How far [inner]'s end edge is from [outer]'s, in [direction]. */
private fun fromEnd(outer: DpRect, inner: DpRect, direction: LayoutDirection): Dp = when (direction) {
    LayoutDirection.Ltr -> outer.right - inner.right
    LayoutDirection.Rtl -> inner.left - outer.left
}

private fun Color.isNear(other: Color, tolerance: Float = CHANNEL_TOLERANCE): Boolean =
    abs(red - other.red) < tolerance &&
        abs(green - other.green) < tolerance &&
        abs(blue - other.blue) < tolerance &&
        alpha > 0.5f
