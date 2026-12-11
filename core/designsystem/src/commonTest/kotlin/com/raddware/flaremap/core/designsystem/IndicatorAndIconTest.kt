package com.raddware.flaremap.core.designsystem

import androidx.compose.ui.Modifier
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
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val ICON_TAG = "icon"
private const val LOADING = "Loading"

/** How far from the centre an icon's ink must sit for its side to count, as a share of its width. */
private const val OFF_CENTRE = 0.03f

/** How close two ink centres must be to count as the same, as a share of the width. */
private const val SAME_PLACE = 0.01f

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
        // ic_back points to the start: its arrowhead puts its ink left of centre left to right.
        val backLtr = inkCentre(AppIcons.Back, LayoutDirection.Ltr)
        val backRtl = inkCentre(AppIcons.Back, LayoutDirection.Rtl)
        assertTrue(backLtr < 0.5f - OFF_CENTRE, "ic_back left to right has its ink at $backLtr of the width")
        assertEquals(1f - backLtr, backRtl, SAME_PLACE, "ic_back right to left is not the mirror image")

        // A moon never mirrors (brief, section 3); its crescent is lopsided, so a flip would move its ink.
        val sleepLtr = inkCentre(AppIcons.Sleep, LayoutDirection.Ltr)
        val sleepRtl = inkCentre(AppIcons.Sleep, LayoutDirection.Rtl)
        assertTrue(abs(sleepLtr - 0.5f) > OFF_CENTRE, "ic_sleep has its ink at $sleepLtr, too central to tell")
        assertEquals(sleepLtr, sleepRtl, SAME_PLACE, "ic_sleep moved right to left")
    }

    @Test
    fun anIconCarriesItsDescription() = runComposeUiTest {
        setContent {
            Themed { AppIcon(AppIcons.Back, contentDescription = "Back", Modifier.testTag(ICON_TAG)) }
        }

        onNodeWithTag(ICON_TAG).assertContentDescriptionEquals("Back")
    }

    /** The horizontal centre of [icon]'s ink in [direction], as a share of its width from the left edge. */
    private fun inkCentre(icon: AppIconSource, direction: LayoutDirection): Float {
        var centre = Float.NaN
        runComposeUiTest {
            setContent {
                Themed(language = direction.language) {
                    AppIcon(icon, contentDescription = null, Modifier.testTag(ICON_TAG))
                }
            }
            centre = onNodeWithTag(ICON_TAG).captureToImage().toPixelMap().inkCentreX()
        }
        return centre
    }

    private fun androidx.compose.ui.test.SemanticsNodeInteraction.centreAlpha(): Float {
        val pixels = captureToImage().toPixelMap()
        return pixels[pixels.width / 2, pixels.height / 2].alpha
    }
}
