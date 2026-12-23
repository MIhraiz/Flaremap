package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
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
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val SUMMARY = "Eczema, last 7 days, between 2 and 5, now 4"
private const val CHART = "chart"
private val Width = 120.dp

/** The sparkline (`DESIGN_SYSTEM.md` sections 11 and 12; Today `HANDOFF.md` sections 2 and 5). */
class SparklineTest {
    @Test
    fun itIsReadByItsSummaryAndIs32dpAnd24AtCompact() = runComposeUiTest {
        var density by mutableStateOf(AppDensity.Default)
        setContent { Themed(appDensity = density) { Chart(listOf(1f, 2f)) } }

        for ((profile, height) in listOf(AppDensity.Default to 32.dp, AppDensity.Compact to 24.dp)) {
            density = profile
            waitForIdle()
            val bounds = onNodeWithContentDescription(SUMMARY).getUnclippedBoundsInRoot()
            assertEquals(height, bounds.height, "$profile")
            assertEquals(Width, bounds.width, "$profile")
        }
    }

    /** A rising line starts low at the left and ends high at the right, in Arabic too. */
    @Test
    fun timeRunsLeftToRightInBothDirections() {
        for (direction in LayoutDirection.entries) {
            runComposeUiTest {
                setContent { Themed(language = direction.language) { Chart(listOf(0f, 10f)) } }

                assertTrue(painted(X_FIRST, Y_LOWEST), "$direction: low at the left")
                assertTrue(painted(X_LAST, Y_HIGHEST), "$direction: high at the right")
                assertFalse(painted(X_FIRST, Y_HIGHEST), "$direction: not high at the left")
            }
        }
    }

    @Test
    fun aGapBreaksTheLineAndALoneValueIsADot() = runComposeUiTest {
        var values by mutableStateOf(listOf<Float?>(10f, 10f, 10f, 10f, 10f))
        setContent { Themed { Chart(values) } }
        assertTrue(painted(X_MIDDLE, Y_HIGHEST) && painted(X_THREE_EIGHTHS, Y_HIGHEST), "A whole line")

        for (gap in listOf(null, Float.NaN)) {
            values = listOf(10f, 10f, gap, 10f, 10f)
            waitForIdle()
            assertFalse(painted(X_MIDDLE, Y_HIGHEST), "$gap breaks it")
            assertFalse(painted(X_THREE_EIGHTHS, Y_HIGHEST), "$gap: nothing runs into the gap")
            assertTrue(painted(X_EIGHTH, Y_HIGHEST), "$gap: the line before it stays")
        }

        values = listOf(null, null, 10f, null, null)
        waitForIdle()
        assertTrue(painted(X_MIDDLE, Y_HIGHEST), "A lone value")
    }

    @Test
    fun aValueOutsideTheRangeStaysAtItsEdge() = runComposeUiTest {
        setContent { Themed { Chart(listOf(-5f, 25f)) } }

        assertTrue(painted(X_FIRST, Y_LOWEST), "Below")
        assertTrue(painted(X_LAST, Y_HIGHEST), "Above")
    }

    @Test
    fun theBaselineIsDashedAtTheLowestValue() = runComposeUiTest {
        setContent { Themed { Chart(emptyList()) } }

        val pixels = pixels()
        val row = (Y_LOWEST * scale(pixels)).toInt()
        val line = LightColors.outlineVariant
        val drawn = (0 until pixels.width).map { pixels[it, row].isNear(line, BASELINE_TOLERANCE) }
        assertTrue((listOf(false) + drawn).zipWithNext().count { (a, b) -> !a && b } >= DASHES, "Dashes")
    }

    private fun ComposeUiTest.pixels(): PixelMap = onNodeWithTag(CHART).captureToImage().toPixelMap()

    private fun scale(pixels: PixelMap): Float = pixels.width / Width.value

    private fun ComposeUiTest.painted(x: Float, y: Float): Boolean {
        val pixels = pixels()
        val colour = pixels[(x * scale(pixels)).toInt(), (y * scale(pixels)).toInt()]
        return colour.isNear(LightColors.onSurface, EDGE_TOLERANCE)
    }
}

// Where the line's points stand in a 120 x 32dp chart: 2.5dp in from each edge, and eighths of the way across.
private const val X_FIRST = 2.5f
private const val X_EIGHTH = 17f
private const val X_THREE_EIGHTHS = 46f
private const val X_MIDDLE = 60f
private const val X_LAST = 117.5f
private const val Y_HIGHEST = 2.5f
private const val Y_LOWEST = 29.5f

/** A 1dp line is antialiased over two rows of pixels at most densities. */
private const val BASELINE_TOLERANCE = 0.08f
private const val DASHES = 10

/** The line in `onSurface`, which no baseline or surface colour is near. */
@Composable
private fun Chart(values: List<Float?>) {
    Box(Modifier.testTag(CHART).width(Width).background(AppTheme.colors.surface)) {
        AppSparkline(values, SUMMARY, AppTheme.colors.onSurface)
    }
}
