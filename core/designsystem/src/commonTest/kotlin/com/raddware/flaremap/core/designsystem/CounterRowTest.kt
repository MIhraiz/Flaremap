package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val ROW = "row"
private const val LESS = "One less Caffeine"
private const val MORE = "One more Caffeine"

/** The ring is 2dp wide and curved, so a sampled pixel may be mixed with what is beside it. */
private const val RING_TOLERANCE = 0.3f

private fun content(count: Int) = AppCounterContent(AppIcons.Caffeine, "Caffeine", LESS, MORE, "Caffeine, $count")

/** The counter row (`DESIGN_SYSTEM.md` section 11; design review 05-b3, 05-b4; context trackers `HANDOFF.md`). */
class CounterRowTest {
    @Test
    fun theButtonsReportTheNewCountAndMinusStopsAtZero() = runComposeUiTest {
        var count by mutableIntStateOf(0)
        val reported = mutableListOf<Int>()
        setContent {
            Themed {
                AppCounterRow(
                    count = count,
                    onCountChange = {
                        reported += it
                        count = it
                    },
                    content = content(count),
                )
            }
        }

        onNodeWithContentDescription(LESS).assertIsNotEnabled().performClick()
        for (name in listOf(MORE, MORE, LESS, LESS)) onNodeWithContentDescription(name).assertIsEnabled().performClick()

        assertEquals(listOf(1, 2, 1, 0), reported)
        onNodeWithContentDescription(LESS).assertIsNotEnabled()
    }

    @Test
    fun plusStopsAtTheMaximum() = runComposeUiTest {
        var count by mutableIntStateOf(99)
        setContent { Themed { AppCounterRow(count, {}, content(count), options = AppCounterOptions(maximum = 100)) } }

        onNodeWithContentDescription(MORE).assertIsEnabled()
        count = 100
        waitForIdle()
        onNodeWithContentDescription(MORE).assertIsNotEnabled()
        onNodeWithContentDescription(LESS).assertIsEnabled()
    }

    /** The name and the count are one spoken text, announced as it changes; the number is not read a second time. */
    @Test
    fun theNameSpeaksTheCountAndTheNumberIsSilent() = runComposeUiTest {
        var count by mutableIntStateOf(2)
        setContent { Themed { AppCounterRow(count, {}, content(count)) } }

        val name = onNodeWithTag(COUNTER_NAME_TAG).fetchSemanticsNode().config
        assertEquals(listOf("Caffeine, 2"), name[SemanticsProperties.ContentDescription])
        assertEquals(LiveRegionMode.Polite, name[SemanticsProperties.LiveRegion])
        onNodeWithText("2").assertDoesNotExist()

        count = 3
        waitForIdle()
        onNodeWithContentDescription("Caffeine, 3").assertExists()
    }

    @Test
    fun fromTheStartTheNameThenMinusTheCountAndPlusInBothDirections() = runComposeUiTest {
        var direction by mutableStateOf(LayoutDirection.Ltr)
        setContent { Themed(language = direction.language) { AppCounterRow(2, {}, content(2)) } }

        for (way in LayoutDirection.entries) {
            direction = way
            waitForIdle()
            val lefts = parts().map { it.left }
            assertEquals(if (way == LayoutDirection.Ltr) lefts.sorted() else lefts.sortedDescending(), lefts, "$way")
        }
    }

    @Test
    fun itTakesTheFullWidthAtTheTargetsHeightAndTheStepsAreTargets() = runComposeUiTest {
        var density by mutableStateOf(AppDensity.Default)
        setContent {
            Themed(appDensity = density) {
                Box(Modifier.width(328.dp)) { AppCounterRow(2, {}, content(2), Modifier.testTag(ROW)) }
            }
        }

        // At Compact each step is a 36dp circle in a 40dp target.
        val expected = listOf(AppDensity.Default to (48.dp to 48.dp), AppDensity.Compact to (40.dp to 36.dp))
        for ((profile, sizes) in expected) {
            density = profile
            waitForIdle()
            assertEquals(328.dp, row().width, "$profile: the full width")
            assertEquals(sizes.first, row().height, "$profile: the height")
            for (name in listOf(LESS, MORE)) assertEquals(sizes.second, step(name).width, "$profile: $name")
        }
    }

    @Test
    fun theContainerSaysWhetherAnythingIsCounted() = runComposeUiTest {
        var count by mutableIntStateOf(0)
        setContent { Themed { AppCounterRow(count, {}, content(count), Modifier.testTag(ROW)) } }

        assertTrue(container().isNear(LightColors.surfaceContainerHigh, FILL_TOLERANCE), "At 0: ${container()}")
        count = 1
        waitForIdle()
        assertTrue(container().isNear(LightColors.primaryContainer, FILL_TOLERANCE), "Above 0: ${container()}")
    }

    /**
     * DR2, with the longest name of the counted trackers in each language: beside the steps in the 328dp a 360dp phone
     * leaves, and over them only where English does not fit, in a 320dp window's 288dp.
     */
    @Test
    fun atTwiceTheTextSizeNothingIsCutAndNoWordIsBroken() = runComposeUiTest {
        var width by mutableStateOf(328.dp)
        var scale by mutableFloatStateOf(1f)
        var direction by mutableStateOf(LayoutDirection.Ltr)
        setContent {
            Themed(fontScale = scale, language = direction.language) {
                val name = currentDesignSystemStrings().sampleCounterName
                Box(Modifier.width(width)) {
                    AppCounterRow(12, {}, content(12).copy(name = name), Modifier.testTag(ROW))
                }
            }
        }

        for ((way, room) in LayoutDirection.entries.flatMap { way -> listOf(way to 328.dp, way to 288.dp) }) {
            direction = way
            width = room
            scale = 1f
            waitForIdle()
            val one = parts().map { it.height }
            scale = 2f
            waitForIdle()
            for (part in parts()) {
                assertTrue(part.left >= row().left && part.right <= row().right, "$way: $part in ${row()}")
                assertTrue(part.top >= row().top && part.bottom <= row().bottom, "$way: $part in ${row()}")
            }
            val two = parts().map { it.height }
            // One line at twice the size is twice as high; a second line would make it four times.
            for (text in listOf(0, 2)) assertTrue(two[text] < one[text] * 3, "$way: one line, $one, $two")
            val under = parts()[1].top >= parts()[0].bottom
            assertEquals(way == LayoutDirection.Ltr && room == 288.dp, under, "$way in $room: the steps' place")
        }
    }

    /** `DESIGN_SYSTEM.md` section 12: the row's edge and its widest number leave the ring around each step whole. */
    @Test
    fun theFocusRingOfEachStepIsNotCut() = runComposeUiTest {
        var density by mutableStateOf(AppDensity.Default)
        setContent {
            Themed(appDensity = density) {
                Box(Modifier.testTag(FRAME_TAG).background(AppTheme.colors.surface).padding(16.dp)) {
                    AppCounterRow(500, {}, content(500), Modifier.width(300.dp))
                }
            }
        }

        for (profile in AppDensity.entries) {
            density = profile
            waitForIdle()
            for (name in listOf(LESS, MORE)) {
                onNodeWithContentDescription(name).requestFocus()
                waitForIdle()
                assertEquals(emptyList(), cutRing(name), "$profile, $name: degrees where the ring is cut")
            }
            val ring = FocusRingOffset + FocusRingWidth
            val number = onNodeWithText("500", useUnmergedTree = true).getUnclippedBoundsInRoot()
            assertTrue(number.left >= step(LESS).right + ring, "$profile: the number is clear of minus's ring")
            assertTrue(number.right <= step(MORE).left - ring, "$profile: the number is clear of plus's ring")
        }
    }

    /** A11Y-06: from 99 to 100 the number is wider, so minus moves; with reduced motion it is there at once. */
    @Test
    fun aWiderNumberMovesMinusByTheMotionSetting() = runComposeUiTest {
        var reduced by mutableStateOf(false)
        var count by mutableIntStateOf(99)
        setContent { Themed(reducedMotion = reduced) { AppCounterRow(count, {}, content(count)) } }

        for (less in listOf(false, true)) {
            reduced = less
            count = 99
            waitForIdle()
            val before = step(LESS).left
            mainClock.autoAdvance = false
            count = 100
            repeat(3) { mainClock.advanceTimeByFrame() }
            val between = step(LESS).left
            mainClock.autoAdvance = true
            waitForIdle()
            val after = step(LESS).left
            assertTrue(after < before - 2.dp, "The number is wider: $before, $after")
            assertEquals(less, between == after, "Reduced motion $less: $before, $between, $after")
        }
    }

    /** `HANDOFF.md` section 5 and A11Y-06: caught between two counts, each number is off its place or in it. */
    @Test
    fun theNumberTicksUpAndOnlyCrossFadesWithReducedMotion() = runComposeUiTest {
        var reduced by mutableStateOf(false)
        var count by mutableIntStateOf(1)
        setContent { Themed(reducedMotion = reduced) { AppCounterRow(count, {}, content(count)) } }

        for (less in listOf(false, true)) {
            reduced = less
            waitForIdle()
            fun top(number: Int) = onNodeWithText("$number", useUnmergedTree = true).getUnclippedBoundsInRoot().top
            val place = top(count)
            mainClock.autoAdvance = false
            count++
            repeat(3) { mainClock.advanceTimeByFrame() }
            assertEquals(!less, top(count) > place + 0.5.dp, "Reduced motion $less: the new one, ${top(count)}, $place")
            assertEquals(!less, top(count - 1) < place - 0.5.dp, "Reduced motion $less: the old, ${top(count - 1)}")
            mainClock.autoAdvance = true
            waitForIdle()
        }
    }

    @Test
    fun theKeyboardStepsTheCount() = runComposeUiTest {
        val reported = mutableListOf<Int>()
        setContent { Themed { AppCounterRow(2, { reported += it }, content(2)) } }

        for (name in listOf(LESS, MORE)) {
            onNodeWithContentDescription(name).requestFocus().performKeyInput { pressKey(Key.Enter) }
            waitForIdle()
        }
        assertEquals(listOf(1, 3), reported)
    }

    @Test
    fun aDisabledRowIgnoresBothStepsAndFadesItsText() = runComposeUiTest {
        var enabled by mutableStateOf(true)
        var taps = 0
        setContent { Themed { AppCounterRow(2, { taps++ }, content(2), options = AppCounterOptions(enabled)) } }
        fun inkIsSolid(): Boolean = onNodeWithTag(COUNTER_NAME_TAG).captureToImage().toPixelMap().let { p ->
            (0 until p.width).any { x ->
                (0 until p.height).any { y -> p[x, y].isNear(LightColors.onPrimaryContainer, EDGE_TOLERANCE) }
            }
        }
        assertTrue(inkIsSolid(), "Solid when enabled")

        enabled = false
        waitForIdle()

        for (name in listOf(LESS, MORE)) onNodeWithContentDescription(name).assertIsNotEnabled().performClick()
        assertEquals(0, taps)
        assertTrue(!inkIsSolid(), "Faded when disabled")
    }

    private fun ComposeUiTest.row(): DpRect = onNodeWithTag(ROW).getUnclippedBoundsInRoot()

    private fun ComposeUiTest.step(name: String): DpRect = onNodeWithContentDescription(name).getUnclippedBoundsInRoot()

    /** The name, minus, the number and plus. */
    private fun ComposeUiTest.parts(): List<DpRect> = listOf(
        onNodeWithTag(COUNTER_NAME_TAG).getUnclippedBoundsInRoot(),
        step(LESS),
        onNodeWithTag(COUNTER_NUMBER_TAG).getUnclippedBoundsInRoot(),
        step(MORE),
    )

    /** The degrees, of every 15 around the step, at which the middle of its focus ring is not painted. */
    private fun ComposeUiTest.cutRing(name: String): List<Int> {
        val frame = onNodeWithTag(FRAME_TAG).getUnclippedBoundsInRoot()
        val step = step(name)
        val pixels = onNodeWithTag(FRAME_TAG).captureToImage().toPixelMap()
        val scale = pixels.width / frame.width.value
        val radius = (step.width / 2 + FocusRingOffset + FocusRingWidth / 2).value
        return (0 until 360 step 15).filterNot { degrees ->
            val angle = degrees * PI / 180
            val x = (step.left - frame.left + step.width / 2).value + radius * cos(angle)
            val y = (step.top - frame.top + step.height / 2).value + radius * sin(angle)
            pixels[(x * scale).toInt(), (y * scale).toInt()].isNear(LightColors.onSurface, RING_TOLERANCE)
        }
    }

    private fun ComposeUiTest.container(): Color =
        onNodeWithTag(ROW).captureToImage().toPixelMap().let { it[it.width / 2, 2] }
}
