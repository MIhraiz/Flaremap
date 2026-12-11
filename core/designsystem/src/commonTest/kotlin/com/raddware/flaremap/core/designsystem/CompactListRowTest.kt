package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val ROW = "row"
private const val PILL = "pill"
private const val NAME = "Birch sample"
private const val LINE = "Another line of sample text"
private const val TEXT = "Sample text"
private const val UPDATING = "Updating"
private val RowWidth = 280.dp

/** Material's hover state layer: 8% of the content colour (`DESIGN_SYSTEM.md` section 6.1). */
private const val HOVER_ALPHA = 0.08f

/** The list row, its letter mark, the card and the updating pill at Compact density (`HANDOFF-21.md` 3.1, 3.2). */
class CompactListRowTest {
    @Test
    fun aRowIs52dpWithALineAnd44dpWithout() = runComposeUiTest {
        setContent {
            Compact {
                Column {
                    LetterAppListRow(NAME, onClick = {}, modifier = Modifier.testTag("two"), line = LINE)
                    LetterAppListRow(NAME, onClick = {}, modifier = Modifier.testTag("one"))
                }
            }
        }

        assertEquals(52.dp, onNodeWithTag("two").getBoundsInRoot().height, "two lines")
        assertEquals(44.dp, onNodeWithTag("one").getBoundsInRoot().height, "one line")
    }

    @Test
    fun theMarkIs28AndTheMarkTextAndForwardIconSitAt12dpSpacingInBothDirections() {
        for (direction in LayoutDirection.entries) {
            runComposeUiTest {
                setContent {
                    Compact(direction) { LetterAppListRow(NAME, onClick = {}, modifier = Tagged, line = LINE) }
                }
                val row = onNodeWithTag(ROW).getBoundsInRoot()
                val mark = onNodeWithTag(LETTER_MARK_TAG, useUnmergedTree = true).getBoundsInRoot()
                val name = onNodeWithText(NAME, useUnmergedTree = true).getBoundsInRoot()
                val forward = onNodeWithTag(FORWARD_TAG, useUnmergedTree = true).getBoundsInRoot()

                assertEquals(28.dp, mark.width, "$direction: the avatar's Compact size (S142)")
                assertEquals(12.dp, fromStart(row, mark, direction), "$direction: the mark's start")
                assertEquals(12.dp + 28.dp + 12.dp, fromStart(row, name, direction), "$direction: the name's start")
                assertEquals(20.dp, forward.width, "$direction: the forward icon")
                assertEquals(12.dp, fromEnd(row, forward, direction), "$direction: the forward icon's end")
            }
        }
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun aHoveredRowTakesThe8PercentLayerWhole() = runComposeUiTest {
        setContent { Compact { LetterAppListRow(NAME, onClick = {}, modifier = Tagged, line = LINE) } }
        val colors = AppThemeSpec.light.colors

        onNodeWithTag(ROW).performMouseInput { moveTo(center) }
        waitForIdle()
        val pixels = onNodeWithTag(ROW).captureToImage().toPixelMap()
        val fill = pixels[pixels.width - pixels.width / 60, pixels.height / 2]
        val expected = colors.onSurface.copy(alpha = HOVER_ALPHA).compositeOver(colors.surface)
        assertTrue(fill.isNear(expected, FILL_TOLERANCE), "hovered: $fill, expected $expected")
    }

    @Test
    fun theCardPaddingIs12() = runComposeUiTest {
        setContent { Compact { AppCard { AppText(TEXT) } } }
        val card = onNodeWithTag(CARD_SURFACE_TAG, useUnmergedTree = true).getBoundsInRoot()
        val text = onNodeWithText(TEXT).getBoundsInRoot()

        assertEquals(12.dp, text.left - card.left, "start")
        assertEquals(12.dp, text.top - card.top, "top")
    }

    @Test
    fun theUpdatingPillStays32dpWithA20dpIndicator() = runComposeUiTest {
        mainClock.autoAdvance = false
        setContent { Compact { AppUpdatingPill(UPDATING, Modifier.testTag(PILL)) } }
        mainClock.advanceTimeByFrame()

        assertEquals(32.dp, onNodeWithTag(PILL).getBoundsInRoot().height)
        assertEquals(20.dp, onNodeWithTag(LOADING_INDICATOR_TAG, useUnmergedTree = true).getBoundsInRoot().width)
    }
}

private val Tagged = Modifier.testTag(ROW).width(RowWidth)

/** [content] at Compact density in the light theme on its `surface`, in [direction]. */
@Composable
private fun Compact(direction: LayoutDirection = LayoutDirection.Ltr, content: @Composable () -> Unit) {
    Themed(language = direction.language, appDensity = AppDensity.Compact) {
        Box(Modifier.background(AppTheme.colors.surface)) { content() }
    }
}
