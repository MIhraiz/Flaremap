package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val PILL = "pill"
private const val INDICATOR = "indicator"
private const val UPDATING = "Updating"
private const val LOADING = "Loading"
private val NarrowWidth = 120.dp

/** How far the darkest pixel of small text may be from its colour: a glyph stroke rarely fills a whole pixel. */
private const val TEXT_INK_TOLERANCE = 0.03f

/** How far the pulse may be from its share of the indicator, for rounding to pixels. */
private val PULSE_ROUNDING = 1.dp

/**
 * A11Y-03, A11Y-05, A11Y-06 and UI-15 for the updating pill (proof slice design, c7) and the progress indicator's sizes
 * and silent form.
 */
class UpdatingPillTest {
    @Test
    fun theIndicatorIs48dpByDefaultAnd20dpWhenSmallInBothMotions() {
        for (reduced in listOf(false, true)) {
            for ((size, expected) in mapOf(null to 48.dp, AppProgressIndicatorSize.Small to 20.dp)) {
                runComposeUiTest {
                    mainClock.autoAdvance = false
                    setContent {
                        Themed(reducedMotion = reduced) {
                            val modifier = Modifier.testTag(INDICATOR)
                            if (size == null) {
                                AppProgressIndicator(LOADING, modifier)
                            } else {
                                AppProgressIndicator(LOADING, modifier, size = size)
                            }
                        }
                    }
                    mainClock.advanceTimeByFrame()
                    val bounds = onNodeWithTag(INDICATOR).getBoundsInRoot()
                    assertEquals(expected, bounds.width, "reduced $reduced, $size: the width")
                    assertEquals(expected, bounds.height, "reduced $reduced, $size: the height")

                    val inner = if (reduced) PULSE_TAG else LOADING_INDICATOR_TAG
                    val drawn = onNodeWithTag(inner, useUnmergedTree = true).getBoundsInRoot().width
                    val share = if (reduced) expected * (38f / 48f) else expected
                    assertTrue(abs((drawn - share).value) <= PULSE_ROUNDING.value, "reduced $reduced, $size: $drawn")
                }
            }
        }
    }

    @Test
    fun anIndicatorWithoutADescriptionIsSilentInBothMotions() {
        for (reduced in listOf(false, true)) {
            runComposeUiTest {
                mainClock.autoAdvance = false
                setContent {
                    Themed(reducedMotion = reduced) {
                        AppProgressIndicator(contentDescription = null, Modifier.testTag(INDICATOR))
                    }
                }
                mainClock.advanceTimeByFrame()

                assertEquals(0, progressNodes().size, "reduced $reduced: no progress is read")
                onNodeWithTag(INDICATOR).assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.ContentDescription))
            }
        }
    }

    @Test
    fun anIndicatorWithADescriptionIsReadAsAProgress() = runComposeUiTest {
        mainClock.autoAdvance = false
        setContent { Themed { AppProgressIndicator(LOADING, Modifier.testTag(INDICATOR)) } }
        mainClock.advanceTimeByFrame()

        onNodeWithTag(INDICATOR)
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo))
            .assertContentDescriptionEquals(LOADING)
    }

    @Test
    fun thePillIsOnePoliteLiveRegionReadingItsLabelWithASilentIndicator() = runComposeUiTest {
        mainClock.autoAdvance = false
        setContent { Themed { AppUpdatingPill(UPDATING, Modifier.testTag(PILL)) } }
        mainClock.advanceTimeByFrame()

        onNodeWithTag(PILL)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Text, listOf(AnnotatedString(UPDATING))))
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.ContentDescription))
            // Material's surface marks it a container; with its merged text, desktop still reads it as a label.
            .assert(SemanticsMatcher("is a container") { node -> node.config.any { it.key.name == "IsContainer" } })
        assertEquals(0, progressNodes().size, "the indicator is not read")
    }

    @Test
    fun thePillIs32dpWithA20dpIndicatorAnd8And6And12dpSpacingInBothDirections() {
        for (direction in LayoutDirection.entries) {
            runComposeUiTest {
                mainClock.autoAdvance = false
                setContent {
                    Themed(language = direction.language) { AppUpdatingPill(UPDATING, Modifier.testTag(PILL)) }
                }
                mainClock.advanceTimeByFrame()
                val pill = onNodeWithTag(PILL).getBoundsInRoot()
                val indicator = onNodeWithTag(LOADING_INDICATOR_TAG, useUnmergedTree = true).getBoundsInRoot()
                val label = onNodeWithText(UPDATING, useUnmergedTree = true).getBoundsInRoot()

                assertEquals(32.dp, pill.height, "$direction: the height")
                assertEquals(20.dp, indicator.width, "$direction: the indicator")
                assertEquals(8.dp, fromStart(pill, indicator, direction), "$direction: before the indicator")
                assertEquals(
                    fromStart(pill, indicator, direction) + indicator.width + 6.dp,
                    fromStart(pill, label, direction),
                    "$direction: between the indicator and the label",
                )
                assertEquals(12.dp, fromEnd(pill, label, direction), "$direction: after the label")
                val middle = pill.top + pill.height / 2
                assertEquals(middle, indicator.top + indicator.height / 2, "$direction: the indicator is centred")
                val labelMiddle = label.top + label.height / 2
                if (direction == LayoutDirection.Ltr) {
                    assertEquals(middle, labelMiddle, "$direction: the label is centred")
                } else {
                    // The Arabic line is an odd number of pixels high, so its centre may sit half a pixel off the
                    // pill's.
                    val offCentre = abs((labelMiddle - middle).value) * density.density
                    assertTrue(offCentre <= 0.5f, "$direction: the label is centred, $offCentre px off")
                }
            }
        }
    }

    @Test
    fun thePillIsSurfaceContainerHighestWithAnOnSurfaceLabel() = runComposeUiTest {
        mainClock.autoAdvance = false
        setContent { Themed { AppUpdatingPill(UPDATING, Modifier.testTag(PILL)) } }
        mainClock.advanceTimeByFrame()
        val colors = AppThemeSpec.light.colors
        val pill = onNodeWithTag(PILL).getBoundsInRoot()
        val label = onNodeWithText(UPDATING, useUnmergedTree = true).getBoundsInRoot()
        val pixels = onNodeWithTag(PILL).captureToImage().toPixelMap()
        val scale = pixels.width / pill.width.value

        // Between the label's end and the pill's end, at the middle: the fill.
        val fillX = ((label.right - pill.left).value * scale + 2 * scale).toInt()
        assertTrue(pixels[fillX, pixels.height / 2].isNear(colors.surfaceContainerHighest, FILL_TOLERANCE), "the fill")
        // A full pill: 4dp in from a corner is outside its 16dp end arc.
        val corner = (scale * 4).toInt()
        assertFalse(pixels[corner, corner].isNear(colors.surfaceContainerHighest, FILL_TOLERANCE), "the ends are round")
        // The label's darkest pixel is its full colour.
        val x0 = ((label.left - pill.left).value * scale).toInt()
        val x1 = ((label.right - pill.left).value * scale).toInt()
        val darkest = (x0 until x1).flatMap { x -> (0 until pixels.height).map { y -> pixels[x, y] } }
            .minBy { it.red + it.green + it.blue }
        assertTrue(darkest.isNear(colors.onSurface, TEXT_INK_TOLERANCE), "the label is onSurface, darkest $darkest")
    }

    @Test
    fun thePillGrowsWithItsLabelAtTwiceTheFontSize() {
        fun heightAt(fontScale: Float): Dp {
            var height = 0.dp
            runComposeUiTest {
                mainClock.autoAdvance = false
                setContent {
                    Themed(fontScale = fontScale) {
                        AppUpdatingPill(LONG_LABEL, Modifier.testTag(PILL).width(NarrowWidth))
                    }
                }
                mainClock.advanceTimeByFrame()
                height = onNodeWithTag(PILL).getBoundsInRoot().height
            }
            return height
        }

        val normal = heightAt(1f)
        val large = heightAt(2f)
        assertTrue(large > normal, "$large at 200% is not taller than $normal at 100%")
    }

    @Test
    fun aTapOnThePillStaysOnIt() = runComposeUiTest {
        var behind = 0
        mainClock.autoAdvance = false
        setContent {
            Themed {
                Box {
                    Box(Modifier.matchParentSize().clickable { behind++ })
                    AppUpdatingPill(UPDATING, Modifier.testTag(PILL))
                }
            }
        }

        mainClock.advanceTimeByFrame()
        onNodeWithText(UPDATING, useUnmergedTree = true).performTouchInput { click(center) }
        mainClock.advanceTimeByFrame()
        // Material's surface keeps the tap (owner, 2026-12-05, proof slice REVIEW.md d36).
        assertEquals(0, behind, "nothing behind the pill is tapped")
    }

    /** The progress nodes a screen reader meets: those of the merged tree. */
    private fun ComposeUiTest.progressNodes() =
        onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo)).fetchSemanticsNodes()
}
