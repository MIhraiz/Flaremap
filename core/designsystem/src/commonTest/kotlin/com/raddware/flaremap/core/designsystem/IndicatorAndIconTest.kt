package com.raddware.flaremap.core.designsystem

import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.LayoutDirection
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val ICON_TAG = "icon"
private const val LOADING = "Loading"

/** Paints only the left half, so a mirrored drawing shows on the right. */
private object LeftHalf : Painter() {
    override val intrinsicSize: Size = Size(24f, 24f)

    override fun DrawScope.onDraw() {
        drawRect(Color.Black, size = Size(size.width / 2, size.height))
    }
}

/** A11Y-03 and A11Y-06 for the progress indicator; UI-05 mirroring for icons. */
class IndicatorAndIconTest {
    @Test
    fun theIndicatorIsAnIndeterminateProgressWithItsDescription() = runComposeUiTest {
        mainClock.autoAdvance = false
        setContent { Themed { AppProgressIndicator(contentDescription = LOADING) } }
        mainClock.advanceTimeByFrame()

        onNodeWithContentDescription(LOADING)
            .assert(
                SemanticsMatcher.expectValue(
                    SemanticsProperties.ProgressBarRangeInfo,
                    ProgressBarRangeInfo.Indeterminate,
                ),
            )
    }

    @Test
    fun withFullMotionTheIndicatorIsTheExpressiveLoadingIndicator() = runComposeUiTest {
        mainClock.autoAdvance = false
        setContent { Themed(reducedMotion = false) { AppProgressIndicator(contentDescription = LOADING) } }
        mainClock.advanceTimeByFrame()

        onNodeWithTag(LOADING_INDICATOR_TAG, useUnmergedTree = true).assertExists()
        onNodeWithTag(PULSE_TAG, useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun withReducedMotionTheIndicatorIsAStillCircleWhoseOpacityPulses() = runComposeUiTest {
        mainClock.autoAdvance = false
        setContent { Themed(reducedMotion = true) { AppProgressIndicator(contentDescription = LOADING) } }
        mainClock.advanceTimeByFrame()
        onNodeWithTag(LOADING_INDICATOR_TAG, useUnmergedTree = true).assertDoesNotExist()
        val pulse = onNodeWithTag(PULSE_TAG, useUnmergedTree = true)

        val boundsBefore = pulse.getBoundsInRoot()
        val faint = pulse.centreAlpha()
        mainClock.advanceTimeBy(PULSE_HALF_CYCLE_MILLIS.toLong())
        val full = pulse.centreAlpha()

        assertEquals(boundsBefore, pulse.getBoundsInRoot())
        assertTrue(full > faint + 0.3f, "opacity went from $faint to $full")
    }

    @Test
    fun aDirectionalIconMirrorsRightToLeftAndAnOtherIconDoesNot() {
        assertEquals(PaintedSide.Left, paintedSide(mirrorsInRtl = true, LayoutDirection.Ltr))
        assertEquals(PaintedSide.Right, paintedSide(mirrorsInRtl = true, LayoutDirection.Rtl))
        assertEquals(PaintedSide.Left, paintedSide(mirrorsInRtl = false, LayoutDirection.Rtl))
    }

    @Test
    fun anIconCarriesItsDescription() = runComposeUiTest {
        setContent {
            Themed { AppIcon(LeftHalf, mirrorsInRtl = false, contentDescription = "Back", Modifier.testTag(ICON_TAG)) }
        }

        onNodeWithTag(ICON_TAG).assertContentDescriptionEquals("Back")
    }

    private enum class PaintedSide { Left, Right }

    private fun paintedSide(mirrorsInRtl: Boolean, direction: LayoutDirection): PaintedSide {
        var side = PaintedSide.Left
        runComposeUiTest {
            setContent {
                Themed(direction = direction) {
                    AppIcon(LeftHalf, mirrorsInRtl, contentDescription = null, Modifier.testTag(ICON_TAG))
                }
            }
            val pixels = onNodeWithTag(ICON_TAG).captureToImage().toPixelMap()
            val row = pixels.height / 2
            val left = pixels[pixels.width / 4, row].alpha
            val right = pixels[pixels.width * 3 / 4, row].alpha
            side = if (left > right) PaintedSide.Left else PaintedSide.Right
        }
        return side
    }

    private fun androidx.compose.ui.test.SemanticsNodeInteraction.centreAlpha(): Float {
        val pixels = captureToImage().toPixelMap()
        return pixels[pixels.width / 2, pixels.height / 2].alpha
    }
}
