package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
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
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val RING = "ring"
private const val SPOKEN = "3 of 4 check-ins done"
private const val INK_TOLERANCE = 0.3f

/** Inside the 8dp line, near its edge; the surface is further from both of the line's colours than this. */
private const val EDGE_OF_LINE = 2.5f
private const val BLEND_TOLERANCE = 0.025f

/** Whether this is [from], [to] or a mix of the two: the surface mixed in leaves the line between them. */
private fun Color.isBetween(from: Color, to: Color): Boolean {
    val share = ((red - from.red) / (to.red - from.red)).coerceIn(0f, 1f)
    // Mixed channel by channel in sRGB, as antialiasing does; Compose's own mix is in Oklab.
    val mix = Color(
        red = from.red + (to.red - from.red) * share,
        green = from.green + (to.green - from.green) * share,
        blue = from.blue + (to.blue - from.blue) * share,
    )
    return isNear(mix, BLEND_TOLERANCE)
}

/** A line of text sits a little off the middle of its own box. */
private const val OFF_CENTRE = 0.08f

/** The Today ring (`DESIGN_SYSTEM.md` section 11; Today `HANDOFF.md` sections 5 and 6). */
class TodayRingTest {
    @Test
    fun itIsReadByTheCallersTextAlone() = runComposeUiTest {
        var progress by mutableFloatStateOf(0.75f)
        setContent { Themed { AppTodayRing(progress, "3/4", SPOKEN, Modifier.testTag(RING)) } }

        // Outside 0 to 1, and no number, it still draws.
        for (given in listOf(0.75f, 2f, -1f, Float.NaN)) {
            progress = given
            waitForIdle()
            val node = onNodeWithContentDescription(SPOKEN).fetchSemanticsNode()
            // Android would read a range as a percentage of its own, in the device's language.
            assertEquals(false, SemanticsProperties.ProgressBarRangeInfo in node.config, "$given: no range")
            assertEquals(false, SemanticsProperties.Text in node.config, "The value is not read again")
            assertEquals(0, node.children.size, "$given: one node")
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

    /**
     * Where the arc's round end meets the track's, 4.8 degrees past each end of the arc, the line is painted out to its
     * edges, so the card does not show through in a notch.
     */
    @Test
    fun theLineIsUnbrokenWhereTheArcMeetsTheTrack() = runComposeUiTest {
        setContent { Themed { Framed(0.25f) } }

        for (degrees in listOf(94.8, 355.2)) {
            for (offCentre in listOf(-EDGE_OF_LINE, EDGE_OF_LINE)) {
                val colour = onLine(degrees, offCentre)
                // The arc's round edge is antialiased over the track, so a blend of the two is the line as well.
                val line = colour.isBetween(LightColors.outlineVariant, LightColors.primary)
                assertTrue(line, "$degrees degrees, $offCentre off the centre line: $colour")
            }
        }
    }

    /** The ring's line is at the top, the bottom and both sides of a square, and the value sits inside it. */
    @Test
    fun inANarrowPlaceTheRingStaysSquareWithTheValueInItsMiddle() = runComposeUiTest {
        var scale by mutableFloatStateOf(1f)
        var width by mutableStateOf(64.dp)
        setContent {
            Themed(fontScale = scale) {
                Box(Modifier.width(width)) {
                    AppTodayRing(0f, "3/4", SPOKEN, Modifier.testTag(FRAME_TAG).background(AppTheme.colors.surface))
                }
            }
        }

        for ((font, narrow) in listOf(1f to 64.dp, 2f to 128.dp)) {
            scale = font
            width = narrow
            waitForIdle()
            val bounds = onNodeWithTag(FRAME_TAG).getUnclippedBoundsInRoot()
            assertEquals(narrow, bounds.width, "$font: as wide as its place")
            assertEquals(narrow, bounds.height, "$font: square")
            val pixels = onNodeWithTag(FRAME_TAG).captureToImage().toPixelMap()
            val middle = pixels.width / 2
            val half = (TodayRingStroke.value / 2 * pixels.width / narrow.value).toInt()
            for ((x, y) in listOf(middle to half, middle to pixels.height - 1 - half, half to middle)) {
                assertTrue(pixels[x, y].isNear(LightColors.outlineVariant, EDGE_TOLERANCE), "$font: line at $x, $y")
            }
            assertTrue(pixels[pixels.width - 1 - half, middle].isNear(LightColors.outlineVariant, EDGE_TOLERANCE))
            assertValueCentredInside(pixels, half * 2, "$font")
        }
    }

    /** Every pixel of the value's ink is inside the line, and the ink's box is centred. */
    private fun assertValueCentredInside(pixels: PixelMap, stroke: Int, what: String) {
        val centre = pixels.width / 2f
        val ink = (0 until pixels.width).flatMap { x -> (0 until pixels.height).map { y -> x to y } }
            .filter { (x, y) -> pixels[x, y].isNear(LightColors.onSurface, INK_TOLERANCE) }
        assertTrue(ink.isNotEmpty(), "$what: the value is drawn")
        val inner = centre - stroke
        val outside = ink.filter { (x, y) -> (x - centre) * (x - centre) + (y - centre) * (y - centre) > inner * inner }
        assertEquals(emptyList(), outside, "$what: ink on or past the line")
        val across = (ink.minOf { it.first } + ink.maxOf { it.first }) / 2f
        val down = (ink.minOf { it.second } + ink.maxOf { it.second }) / 2f
        assertTrue(abs(across - centre) <= pixels.width * OFF_CENTRE, "$what: centred across, $across of $centre")
        assertTrue(abs(down - centre) <= pixels.height * OFF_CENTRE, "$what: centred down, $down of $centre")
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

    private fun ComposeUiTest.onLine(degrees: Number, offCentre: Float = 0f): Color {
        val pixels: PixelMap = onNodeWithTag(FRAME_TAG).captureToImage().toPixelMap()
        val scale = pixels.width / TodayRingSize.value
        val radius = (TodayRingSize - TodayRingStroke).value / 2 + offCentre
        val angle = degrees.toDouble() * PI / 180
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
