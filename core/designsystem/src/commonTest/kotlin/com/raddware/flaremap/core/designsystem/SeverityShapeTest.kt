package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertTrue

private const val SHAPE = "shape"
private val Light = AppThemeSpec.light.severity

/** How far from the box edge, as a share of its side, a tip may stop short of it. */
private const val TIP_SLACK = 0.02f

/** Where a valley between two tips of a star lies, as an angle, and the step a search along it takes. */
private const val VALLEY_ANGLE = PI / 8
private const val RADIUS_STEP = 0.5f
private const val EDGE_PIXELS = 2f
private const val COVERAGE_STEP = 0.97f
private const val COVERAGE_TOLERANCE = 1.01f

private fun PixelMap.filledAt(x: Int, y: Int): Boolean =
    this[x.coerceIn(0, width - 1), y.coerceIn(0, height - 1)].alpha > 0.5f

/** How far from the centre the shape reaches along the direction between two tips, in pixels. */
private fun PixelMap.valleyReach(): Float {
    val half = width / 2f
    var reach = 0f
    var radius = 0f
    while (radius < half) {
        val x = (half + radius * cos(VALLEY_ANGLE)).toInt()
        val y = (half + radius * sin(VALLEY_ANGLE)).toInt()
        if (filledAt(x, y)) reach = radius
        radius += RADIUS_STEP
    }
    return reach
}

private fun PixelMap.coverage(): Int = (0 until width).sumOf { x -> (0 until height).count { y -> filledAt(x, y) } }

/** S49, A11Y-06, UI-05 and section 3.4 for the severity shape. */
class SeverityShapeTest {
    @Test
    fun everyValueIsFilledWithItsOwnColour() = runComposeUiTest {
        var value by mutableIntStateOf(0)
        setContent { Themed { AppSeverityShape(value, Modifier.size(144.dp).testTag(SHAPE)) } }

        for (shown in SEVERITY_MIN..SEVERITY_MAX) {
            value = shown
            waitForIdle()
            val pixels = onNodeWithTag(SHAPE).captureToImage().toPixelMap()
            val centre = pixels[pixels.width / 2, pixels.height / 2]
            assertTrue(centre.isNear(Light.fill(shown), FILL_TOLERANCE), "Value $shown: $centre")
        }
    }

    @Test
    fun noValueIsADashedCircleAndZeroIsAFilledOne() = runComposeUiTest {
        var value by mutableStateOf<Int?>(null)
        setContent { Themed { AppSeverityShape(value, Modifier.size(144.dp).testTag(SHAPE)) } }

        val none = onNodeWithTag(SHAPE).captureToImage().toPixelMap()
        assertTrue(!none.filledAt(none.width / 2, none.height / 2), "Nothing inside a dashed circle")
        val half = none.width / 2f
        val samples = (0 until RING_SAMPLES).map { step ->
            val angle = 2 * PI * step / RING_SAMPLES
            listOf(RING_NEAR, RING_FAR).any { inset ->
                val radius = half - inset
                none.filledAt((half + radius * cos(angle)).toInt(), (half + radius * sin(angle)).toInt())
            }
        }
        val covered = samples.count { it } / RING_SAMPLES.toFloat()
        assertTrue(covered in DASHED_RANGE, "A dashed ring, covered $covered")

        value = 0
        waitForIdle()
        val zero = onNodeWithTag(SHAPE).captureToImage().toPixelMap()
        assertTrue(zero[zero.width / 2, zero.height / 2].isNear(Light.fill(0), FILL_TOLERANCE), "Zero is filled")
    }

    @Test
    fun theTipsOfEveryBandReachTheBox() = runComposeUiTest {
        var value by mutableIntStateOf(1)
        setContent { Themed { AppSeverityShape(value, Modifier.size(144.dp).testTag(SHAPE)) } }

        for (shown in listOf(1, 3, 5, 7, 9)) {
            value = shown
            waitForIdle()
            val pixels = onNodeWithTag(SHAPE).captureToImage().toPixelMap()
            val columns = (0 until pixels.width).filter { x -> (0 until pixels.height).any { pixels.filledAt(x, it) } }
            val rows = (0 until pixels.height).filter { y -> (0 until pixels.width).any { pixels.filledAt(it, y) } }
            val slack = pixels.width * TIP_SLACK
            val reach = "columns ${columns.first()} to ${columns.last()}, rows ${rows.first()} to ${rows.last()}"
            assertTrue(columns.first() <= slack && pixels.width - 1 - columns.last() <= slack, "$shown $reach")
            assertTrue(rows.first() <= slack && pixels.height - 1 - rows.last() <= slack, "$shown $reach")
        }
    }

    @Test
    fun spikierBandsHaveDeeperValleysAndTheTwoValuesOfABandShareAShape() = runComposeUiTest {
        var value by mutableIntStateOf(1)
        setContent { Themed { AppSeverityShape(value, Modifier.size(144.dp).testTag(SHAPE)) } }

        val reach = mutableMapOf<Int, Float>()
        val area = mutableMapOf<Int, Int>()
        for (shown in SEVERITY_MIN..SEVERITY_MAX) {
            value = shown
            waitForIdle()
            val pixels = onNodeWithTag(SHAPE).captureToImage().toPixelMap()
            reach[shown] = pixels.valleyReach()
            area[shown] = pixels.coverage()
        }

        // A value's edge, where it gets one, moves the outline by about a pixel.
        for ((low, high) in listOf(1 to 2, 3 to 4, 5 to 6, 7 to 8, 9 to 10)) {
            assertTrue(abs(reach.getValue(low) - reach.getValue(high)) <= EDGE_PIXELS, "$low and $high: $reach")
        }
        // Each band's valley is at least as far out as its ratio says (the valleys are sharp, S1030).
        val half = (reach.getValue(1) + 1f)
        for ((value, ratio) in listOf(1, 3, 5, 7, 9).zip(BandRatios)) {
            assertTrue(reach.getValue(value) >= ratio * half - EDGE_PIXELS, "$value reaches its ratio $ratio: $reach")
        }
        // Bands 1 to 4 are clearly deeper and thinner in turn. Band 5 is no shallower and no wider than band 4 but is
        // not clearly different from it (valleys 50.5 and 48.5 px, areas alike at 144dp): `UNVERIFIED.md`, DR22.
        for ((roomier, tighter) in listOf(1 to 3, 3 to 5, 5 to 7)) {
            val deeper = reach.getValue(roomier) > reach.getValue(tighter) + EDGE_PIXELS
            assertTrue(deeper, "$roomier over $tighter: $reach")
            val thinner = area.getValue(tighter) < area.getValue(roomier) * COVERAGE_STEP
            assertTrue(thinner, "$tighter covers less than $roomier: $area")
        }
        assertTrue(reach.getValue(9) <= reach.getValue(7), "9 is no shallower than 7: $reach")
        assertTrue(area.getValue(9) <= area.getValue(7) * COVERAGE_TOLERANCE, "9 is no wider than 7: $area")
        assertTrue(abs(reach.getValue(0) - reach.getValue(1)) <= EDGE_PIXELS, "0 is the circle of band 1: $reach")
    }

    @Test
    fun theEdgeShowsOnlyWhereTheFillIsTooCloseToItsParent() = runComposeUiTest {
        var value by mutableIntStateOf(0)
        setContent { Themed { AppSeverityShape(value, Modifier.size(144.dp).testTag(SHAPE)) } }

        fun edgeHasStroke(): Boolean {
            val pixels = onNodeWithTag(SHAPE).captureToImage().toPixelMap()
            val fill = Light.fill(value)
            val row = (0..EDGE_COLUMNS).map { x -> pixels[x, pixels.height / 2] }
            return row.any { it.alpha > 0.5f && !it.isNear(fill, STROKE_TOLERANCE) }
        }
        assertTrue(edgeHasStroke(), "Value 0 on the surface has its edge")
        value = SEVERITY_MAX
        waitForIdle()
        assertTrue(!edgeHasStroke(), "Value 10 on the surface has none")
    }

    @Test
    fun reducedMotionChangesTheShapeAtOnceAndFullMotionMorphsOverTime() {
        val (fullEarly, fullSettled) = coverageAfterTheChange(reduced = false)
        val (reducedEarly, reducedSettled) = coverageAfterTheChange(reduced = true)

        assertTrue(fullEarly > fullSettled * MORPHING, "Full motion is still morphing: $fullEarly of $fullSettled")
        assertTrue(
            abs(reducedEarly - reducedSettled) <= reducedSettled * SAME_SHAPE,
            "Reduced motion has already changed: $reducedEarly of $reducedSettled",
        )
    }

    /** The coverage a few frames after the value goes from 1 to 10, and when everything has settled. */
    private fun coverageAfterTheChange(reduced: Boolean): Pair<Int, Int> {
        var early = 0
        var settled = 0
        runComposeUiTest {
            var value by mutableIntStateOf(1)
            mainClock.autoAdvance = false
            setContent {
                Themed(reducedMotion = reduced) { AppSeverityShape(value, Modifier.size(144.dp).testTag(SHAPE)) }
            }
            mainClock.advanceTimeBy(SETTLE_MILLIS)
            value = SEVERITY_MAX
            mainClock.advanceTimeBy(SOME_FRAMES_MILLIS)
            early = onNodeWithTag(SHAPE).captureToImage().toPixelMap().coverage()
            mainClock.advanceTimeBy(SETTLE_MILLIS)
            settled = onNodeWithTag(SHAPE).captureToImage().toPixelMap().coverage()
        }
        return early to settled
    }
}

private const val SAME_SHAPE = 0.04f
private const val RING_SAMPLES = 720
private const val RING_NEAR = 0.5f
private const val RING_FAR = 1.5f
private val DASHED_RANGE = 0.2f..0.8f
private const val EDGE_COLUMNS = 3
private const val STROKE_TOLERANCE = 0.05f
private const val MORPHING = 1.05f
private const val SETTLE_MILLIS = 500L
private const val SOME_FRAMES_MILLIS = 64L
