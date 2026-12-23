package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val RING = "ring"
private const val SPOKEN = "3 of 4 check-ins done"

/** The Today ring (`DESIGN_SYSTEM.md` section 11; Today `HANDOFF.md` sections 5 and 6). */
class TodayRingTest {
    @Test
    fun itIsReadAsOneProgressByTheCallersText() = runComposeUiTest {
        var progress by mutableFloatStateOf(0.75f)
        setContent { Themed { AppTodayRing(progress, "3/4", SPOKEN, Modifier.testTag(RING)) } }

        for ((given, read) in listOf(0.75f to 0.75f, 2f to 1f, -1f to 0f, Float.NaN to 0f)) {
            progress = given
            waitForIdle()
            val config = onNodeWithContentDescription(SPOKEN).fetchSemanticsNode().config
            assertEquals(ProgressBarRangeInfo(read, 0f..1f), config[SemanticsProperties.ProgressBarRangeInfo], "$given")
            assertEquals(false, SemanticsProperties.Text in config, "The value is not read again")
        }
        onNodeWithText("3/4").assertDoesNotExist()
    }

    @Test
    fun theArcRunsClockwiseFromTheTopInBothDirections() {
        for (direction in LayoutDirection.entries) {
            runComposeUiTest {
                var progress by mutableFloatStateOf(0f)
                setContent { Themed(language = direction.language) { Framed(progress) } }

                // Degrees clockwise from the top at which the line is painted in primary.
                val cases = mapOf(0f to emptyList(), 0.25f to listOf(45), 0.75f to listOf(45, 135, 225))
                for ((given, done) in cases + (1f to listOf(0, 45, 135, 225, 315))) {
                    progress = given
                    waitForIdle()
                    // The round caps of a part arc reach the top, so it is probed only when empty or whole.
                    val part = given == 0.25f || given == 0.75f
                    val probed = listOfNotNull(0.takeUnless { part }, 45, 135, 225, 315)
                    for (degrees in probed) {
                        val expected = if (degrees in done) LightColors.primary else LightColors.outlineVariant
                        val actual = onLine(degrees)
                        assertTrue(actual.isNear(expected, EDGE_TOLERANCE), "$direction, $given at $degrees: $actual")
                    }
                }
            }
        }
    }

    @Test
    fun itIs96dpAnd80AtCompactAndGrowsWithTheFont() = runComposeUiTest {
        var density by mutableStateOf(AppDensity.Default)
        var scale by mutableFloatStateOf(1f)
        setContent {
            Themed(fontScale = scale, appDensity = density) {
                AppTodayRing(0.75f, "3/4", SPOKEN, Modifier.testTag(RING))
            }
        }

        for ((profile, font, size) in listOf(
            Triple(AppDensity.Default, 1f, 96.dp),
            Triple(AppDensity.Compact, 1f, 80.dp),
            Triple(AppDensity.Default, 2f, 192.dp),
            Triple(AppDensity.Compact, 2f, 160.dp),
        )) {
            density = profile
            scale = font
            waitForIdle()
            val bounds = onNodeWithTag(RING).getUnclippedBoundsInRoot()
            assertEquals(size, bounds.width, "$profile at $font")
            assertEquals(size, bounds.height, "$profile at $font")
        }
    }

    @Test
    fun theArcGrowsToANewValueAndJumpsWithReducedMotion() = runComposeUiTest {
        var reduced by mutableStateOf(false)
        var progress by mutableFloatStateOf(0.25f)
        setContent { Themed(reducedMotion = reduced) { Framed(progress) } }

        for (less in listOf(false, true)) {
            mainClock.autoAdvance = true
            reduced = less
            progress = 0.25f
            waitForIdle()
            mainClock.autoAdvance = false
            progress = 0.75f
            repeat(3) { mainClock.advanceTimeByFrame() }
            val there = onLine(225).isNear(LightColors.primary, EDGE_TOLERANCE)
            assertEquals(less, there, "reduced motion $less: at its end after three frames")
        }
    }

    private fun ComposeUiTest.onLine(degrees: Int): Color {
        val pixels: PixelMap = onNodeWithTag(FRAME_TAG).captureToImage().toPixelMap()
        val scale = pixels.width / TodayRingSize.value
        val radius = (TodayRingSize - TodayRingStroke).value / 2
        val angle = degrees * PI / 180
        val x = (TodayRingSize.value / 2 + radius * sin(angle)) * scale
        val y = (TodayRingSize.value / 2 - radius * cos(angle)) * scale
        return pixels[x.roundToInt(), y.roundToInt()]
    }
}

@Composable
private fun Framed(progress: Float) {
    Box(Modifier.testTag(FRAME_TAG).background(AppTheme.colors.surface)) {
        AppTodayRing(progress, "3/4", SPOKEN)
    }
}
