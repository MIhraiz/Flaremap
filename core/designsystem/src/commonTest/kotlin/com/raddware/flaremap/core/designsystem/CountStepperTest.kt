package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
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
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val INPUT = "count"
private const val NAME = "Glasses"
private const val FEWER = "One fewer"
private const val MORE = "One more"
private const val EMPTY = "No value"
private const val UNIT = "glasses"
private val WIDE = 320.dp
private const val SOLID = 0.8f

private fun texts(count: Int?) = AppCountTexts(
    name = NAME,
    decrease = FEWER,
    increase = MORE,
    value = "${count ?: 0} $UNIT",
    empty = EMPTY,
    unit = UNIT,
)

/** S49, A11Y-01, A11Y-03, A11Y-05, UI-05 and UI-15 for the count stepper (`DESIGN_SYSTEM.md` section 11). */
class CountStepperTest {
    @Test
    fun noValueIsADashReadAsNoValueAndZeroIsAZero() = runComposeUiTest {
        var count by mutableStateOf<Int?>(null)
        setContent { Themed { AppCountStepper(count, onCountChange = {}, texts = texts(count)) } }

        onNodeWithText("\u2013", useUnmergedTree = true).assertExists()
        assertEquals(listOf(EMPTY), spoken())
        count = 0
        waitForIdle()
        onNodeWithText("0", useUnmergedTree = true).assertExists()
        onNodeWithText("\u2013", useUnmergedTree = true).assertDoesNotExist()
        assertEquals(listOf("0 $UNIT"), spoken())
    }

    @Test
    fun minusIsDisabledWithNoValueAndAtZeroAndPlusIsNot() = runComposeUiTest {
        var count by mutableStateOf<Int?>(null)
        setContent { Themed { AppCountStepper(count, onCountChange = {}, texts = texts(count)) } }

        onNodeWithContentDescription(FEWER).assertIsNotEnabled()
        onNodeWithContentDescription(MORE).assertIsEnabled()
        count = 0
        waitForIdle()
        onNodeWithContentDescription(FEWER).assertIsNotEnabled()
        count = 1
        waitForIdle()
        onNodeWithContentDescription(FEWER).assertIsEnabled()
    }

    @Test
    fun theButtonsReportTheNewCountAndPlusFromNoValueGivesOne() = runComposeUiTest {
        var count by mutableStateOf<Int?>(null)
        val reported = mutableListOf<Int>()
        setContent {
            Themed {
                AppCountStepper(count, onCountChange = {
                    reported += it
                    count = it
                }, texts = texts(count))
            }
        }

        onNodeWithContentDescription(MORE).performClick()
        onNodeWithContentDescription(MORE).performClick()
        onNodeWithContentDescription(FEWER).performClick()
        onNodeWithContentDescription(FEWER).performClick()

        assertEquals(listOf(1, 2, 1, 0), reported)
    }

    @Test
    fun plusStopsAtTheMaximum() = runComposeUiTest {
        var maximum by mutableStateOf(COUNT_MAXIMUM)
        setContent {
            Themed {
                AppCountStepper(COUNT_MAXIMUM - 1, {}, texts(0), options = AppCountOptions(maximum = maximum))
            }
        }

        onNodeWithContentDescription(MORE).assertIsEnabled()
        maximum = COUNT_MAXIMUM - 1
        waitForIdle()
        onNodeWithContentDescription(MORE).assertIsNotEnabled()
    }

    @Test
    fun theCountIsOneLiveRegionAndTheUnitIsUnderTheNumber() = runComposeUiTest {
        setContent { Themed { AppCountStepper(3, onCountChange = {}, texts = texts(3)) } }

        val config = onNodeWithTag(COUNT_VALUE_TAG).fetchSemanticsNode().config
        assertEquals(LiveRegionMode.Polite, config[SemanticsProperties.LiveRegion])
        val number = onNodeWithText("3", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val unit = onNodeWithText(UNIT, useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertTrue(unit.top >= number.bottom, "Unit under the number")
    }

    @Test
    fun aDisabledStepperIgnoresBothButtons() = runComposeUiTest {
        var taps = 0
        setContent { Themed { AppCountStepper(3, { taps++ }, texts(3), options = AppCountOptions(enabled = false)) } }

        onNodeWithContentDescription(FEWER).assertIsNotEnabled().performClick()
        onNodeWithContentDescription(MORE).assertIsNotEnabled().performClick()

        assertEquals(0, taps)
    }

    @Test
    fun theRowIsAsHighAsTheThemesTargetAtBothDensities() = runComposeUiTest {
        var density by mutableStateOf(AppDensity.Default)
        setContent {
            Themed(appDensity = density) { AppCountStepper(3, {}, texts(3), Modifier.testTag(INPUT)) }
        }

        val expected = listOf(AppDensity.Default to (48.dp to 48.dp), AppDensity.Compact to (40.dp to 36.dp))
        for ((profile, sizes) in expected) {
            val (target, circle) = sizes
            density = profile
            waitForIdle()
            // Each button is a circle inside a target of the theme's minimum (48dp, 40dp at Compact) around a 48dp or
            // 36dp circle, so the row is at least that high.
            val row = onNodeWithTag(INPUT).getUnclippedBoundsInRoot()
            assertTrue(row.bottom - row.top >= target - 0.5.dp, "$profile: ${row.bottom - row.top}")
            val buttons = listOf(FEWER, MORE).map { onNodeWithContentDescription(it).getUnclippedBoundsInRoot() }
            for (bounds in buttons) assertEquals(circle, bounds.right - bounds.left, "$profile: $bounds")
        }
    }

    @Test
    fun minusIsAtTheStartInBothDirections() = runComposeUiTest {
        var direction by mutableStateOf(LayoutDirection.Ltr)
        setContent { Themed(language = direction.language) { AppCountStepper(3, {}, texts(3)) } }

        for (way in LayoutDirection.entries) {
            direction = way
            waitForIdle()
            val fewer = onNodeWithContentDescription(FEWER).getUnclippedBoundsInRoot().left
            val more = onNodeWithContentDescription(MORE).getUnclippedBoundsInRoot().left
            assertEquals(way == LayoutDirection.Ltr, fewer < more, "$way")
        }
    }

    @Test
    fun theNumberGrowsAtTwiceTheTextSizeAndEverythingStaysInsideTheRow() = runComposeUiTest {
        var scale by mutableFloatStateOf(1f)
        setContent {
            Themed(fontScale = scale) {
                Box(Modifier.width(WIDE)) { AppCountStepper(999, {}, texts(999), Modifier.testTag(INPUT)) }
            }
        }
        val normal = onNodeWithText("999", useUnmergedTree = true).getUnclippedBoundsInRoot().let { it.right - it.left }

        scale = 2f
        waitForIdle()

        val row = onNodeWithTag(INPUT).getUnclippedBoundsInRoot()
        val number = onNodeWithText("999", useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertTrue(number.right - number.left > normal, "Wider at 200%")
        for (name in listOf(FEWER, MORE)) {
            val bounds = onNodeWithContentDescription(name).getUnclippedBoundsInRoot()
            assertTrue(bounds.left >= row.left - 0.5.dp && bounds.right <= row.right + 0.5.dp, "$name: $bounds")
        }
        assertTrue(number.left >= row.left && number.right <= row.right, "The number is inside: $number in $row")
    }

    @Test
    fun theRowIsNamedAsAGroup() = runComposeUiTest {
        setContent { Themed { AppCountStepper(3, {}, texts(3), Modifier.testTag(INPUT)) } }

        val config = onNodeWithTag(INPUT).fetchSemanticsNode().config
        assertEquals(listOf(NAME), config[SemanticsProperties.ContentDescription])
    }

    @Test
    fun theUnitGreysWhenTheStepperIsDisabled() = runComposeUiTest {
        var enabled by mutableStateOf(true)
        setContent {
            Themed { AppCountStepper(3, {}, texts(3), options = AppCountOptions(enabled = enabled)) }
        }

        fun unitIsSolid(): Boolean {
            val pixels = onNodeWithText(UNIT, useUnmergedTree = true).captureToImage().toPixelMap()
            return (0 until pixels.width).any { x -> (0 until pixels.height).any { y -> pixels[x, y].alpha > SOLID } }
        }
        assertTrue(unitIsSolid(), "The unit is solid when enabled")
        enabled = false
        waitForIdle()
        assertTrue(!unitIsSolid(), "The unit is faded when disabled")
    }

    private fun ComposeUiTest.spoken(): List<String> =
        onNodeWithTag(COUNT_VALUE_TAG).fetchSemanticsNode().config[SemanticsProperties.ContentDescription]
}
