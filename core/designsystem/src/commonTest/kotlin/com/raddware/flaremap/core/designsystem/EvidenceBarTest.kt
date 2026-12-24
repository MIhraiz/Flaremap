package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val SUMMARY = "6 to 24 hours: a worse day followed 9 of 12 times"
private const val BAR = "bar"
private val Width = 200.dp
private const val JUNCTION = 104f / 200f
private const val NOTCH_TOLERANCE = 0.08f

/** The evidence bar (`DESIGN_SYSTEM.md` section 11; Today `HANDOFF.md` sections 2, 4 and 5). */
class EvidenceBarTest {
    @Test
    fun itIsReadByItsSummaryAloneAndIs8dpHigh() = runComposeUiTest {
        var fraction by mutableFloatStateOf(0.75f)
        var scale by mutableFloatStateOf(1f)
        setContent {
            Themed(fontScale = scale) { AppEvidenceBar(fraction, SUMMARY, Modifier.width(Width)) }
        }

        // Outside 0 to 1, and no number, it still draws.
        for (given in listOf(0.75f, 2f, -1f, Float.NaN)) {
            fraction = given
            waitForIdle()
            val node = onNodeWithContentDescription(SUMMARY).fetchSemanticsNode()
            // Android would read a range as a percentage of its own, in the device's language.
            assertEquals(false, SemanticsProperties.ProgressBarRangeInfo in node.config, "$given: no range")
            assertEquals(0, node.children.size, "$given: one node")
        }
        scale = 2f
        waitForIdle()
        val bounds = onNodeWithContentDescription(SUMMARY).getUnclippedBoundsInRoot()
        assertEquals(8.dp, bounds.height)
        assertEquals(Width, bounds.width)
    }

    /** No gap between the bar and its track, no stop dot at the end, and filled from the start. */
    @Test
    fun theBarFillsItsShareFromTheStartOnItsTrack() = runComposeUiTest {
        var fraction by mutableFloatStateOf(0.5f)
        var direction by mutableStateOf(LayoutDirection.Ltr)
        setContent {
            Themed(language = direction.language) {
                Box(Modifier.testTag(BAR).width(Width).background(AppTheme.colors.surface)) {
                    AppEvidenceBar(fraction, SUMMARY)
                }
            }
        }
        val secondary = LightColors.secondary
        val track = LightColors.outlineVariant

        for (way in LayoutDirection.entries) {
            direction = way
            fraction = 0.5f
            waitForIdle()
            fun fromStart(share: Float) = at(if (way == LayoutDirection.Ltr) share else 1f - share)
            assertColour(secondary, fromStart(0.25f), "$way: filled")
            assertColour(secondary, fromStart(0.49f), "$way: filled to half")
            assertColour(track, fromStart(0.54f), "$way: the track meets it")
            assertColour(track, fromStart(0.975f), "$way: no stop dot")
            fraction = 0f
            waitForIdle()
            assertColour(track, fromStart(0.02f), "$way: nothing filled at 0")
        }
    }

    /** The two round ends that meet at half leave no notch above or below the centre line. */
    @Test
    fun theTrackIsUnbrokenWhereTheBarEnds() = runComposeUiTest {
        setContent {
            Themed {
                Box(Modifier.testTag(BAR).width(Width).background(AppTheme.colors.surface)) {
                    AppEvidenceBar(0.5f, SUMMARY)
                }
            }
        }

        // Half of 200dp, and the 4dp the round end reaches past it.
        for (row in listOf(1, 6)) {
            val colour = at(JUNCTION, row / 8f)
            val bar = colour.isNear(LightColors.secondary, NOTCH_TOLERANCE) ||
                colour.isNear(LightColors.outlineVariant, NOTCH_TOLERANCE)
            assertTrue(bar, "row $row: $colour")
        }
    }

    private fun ComposeUiTest.at(share: Float, down: Float = 0.5f): Color {
        val pixels = onNodeWithTag(BAR).captureToImage().toPixelMap()
        return pixels[(pixels.width * share).toInt(), (pixels.height * down).toInt()]
    }

    private fun assertColour(expected: Color, actual: Color, what: String) =
        assertTrue(actual.isNear(expected, FILL_TOLERANCE), "$what: $actual")
}
