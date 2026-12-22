package com.raddware.flaremap.core.designsystem

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val INPUT = "bristol"
private const val NAME = "Stool type"
private val types = BRISTOL_MIN..BRISTOL_MAX
private const val SOLID = 0.9f
private const val DISABLED_OPACITY_LIMIT = 0.45f
private const val RING_ROWS = 3
private val IsRadio = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton)

private fun texts() = AppBristolTexts(NAME) { "Bristol type $it" }

/** S49, A11Y-01, A11Y-03, A11Y-04, A11Y-05, UI-05 and UI-15 for the Bristol input (`DESIGN_SYSTEM.md` section 11). */
class BristolInputTest {
    @Test
    fun noValueChoosesNothingAndEveryTypeIsOffered() = runComposeUiTest {
        setContent { Themed { AppBristolInput(null, {}, texts()) } }

        for (type in types) onNodeWithContentDescription("Bristol type $type").assertIsNotSelected()
        assertEquals(7, types.count())
    }

    @Test
    fun theChosenTypeIsSelectedAndTheOthersAreNot() = runComposeUiTest {
        var type by mutableIntStateOf(1)
        setContent { Themed { AppBristolInput(type, {}, texts()) } }

        for (chosen in listOf(1, 4, 7)) {
            type = chosen
            waitForIdle()
            for (other in types) {
                val button = onNodeWithContentDescription("Bristol type $other")
                if (other == chosen) button.assertIsSelected() else button.assertIsNotSelected()
            }
        }
    }

    @Test
    fun aTapReportsItsTypeEvenWhenItIsChosen() = runComposeUiTest {
        val reported = mutableListOf<Int>()
        setContent { Themed { AppBristolInput(3, { reported += it }, texts()) } }

        onNodeWithContentDescription("Bristol type 5").performClick()
        onNodeWithContentDescription("Bristol type 3").performClick()
        onNodeWithContentDescription("Bristol type 1").performClick()

        assertEquals(listOf(5, 3, 1), reported)
    }

    @Test
    fun eachButtonIsARadioButtonAndTheGroupIsNamed() = runComposeUiTest {
        setContent { Themed { AppBristolInput(2, {}, texts(), Modifier.testTag(INPUT)) } }

        for (type in types) onNodeWithContentDescription("Bristol type $type").assert(IsRadio)
        assertEquals(
            listOf(NAME),
            onNodeWithTag(INPUT).fetchSemanticsNode().config[SemanticsProperties.ContentDescription],
        )
    }

    @Test
    fun theChosenButtonHasARingInPrimaryAndTheOthersDoNot() = runComposeUiTest {
        setContent { Themed { AppBristolInput(2, {}, texts()) } }

        fun topEdge(type: Int) = onNodeWithTag("$BRISTOL_BUTTON_TAG$type").captureToImage().toPixelMap().let {
            it[it.width / 2, 1]
        }
        assertTrue(topEdge(2).isNear(LightColors.primary, EDGE_TOLERANCE), "Ring on the chosen button")
        assertTrue(!topEdge(3).isNear(LightColors.primary, EDGE_TOLERANCE), "No ring on another button")
    }

    @Test
    fun theSevenButtonsAreInRowsOfFourAndThree() = runComposeUiTest {
        setContent { Themed { AppBristolInput(null, {}, texts()) } }

        val tops = types.map { onNodeWithTag("$BRISTOL_BUTTON_TAG$it").getUnclippedBoundsInRoot().top }
        assertEquals(listOf(1, 2, 3, 4), types.filter { tops[it - 1] == tops[0] })
        assertEquals(listOf(5, 6, 7), types.filter { tops[it - 1] == tops[4] })
        assertTrue(tops[4] > tops[0], "A second row")
        val widths = types.map {
            onNodeWithTag("$BRISTOL_BUTTON_TAG$it").getUnclippedBoundsInRoot().let { b -> b.right - b.left }
        }
        assertEquals(1, widths.map { it.value.toInt() }.distinct().size, "Equal widths: $widths")
    }

    @Test
    fun theButtonsAreAtLeastTheTargetWideAndTheirMinimumHighAtBothDensities() = runComposeUiTest {
        var density by mutableStateOf(AppDensity.Default)
        setContent { Themed(appDensity = density) { AppBristolInput(null, {}, texts()) } }

        val expected = listOf(
            Triple(AppDensity.Default, 48.dp, BristolButtonMinHeight),
            Triple(AppDensity.Compact, 40.dp, CompactBristolButtonMinHeight),
        )
        for ((profile, wide, high) in expected) {
            density = profile
            waitForIdle()
            for (type in types) {
                val bounds = onNodeWithTag("$BRISTOL_BUTTON_TAG$type").getUnclippedBoundsInRoot()
                assertTrue(bounds.right - bounds.left >= wide - 0.5.dp, "$profile $type wide: $bounds")
                assertTrue(bounds.bottom - bounds.top >= high - 0.5.dp, "$profile $type high: $bounds")
            }
        }
    }

    @Test
    fun aDisabledInputIgnoresTaps() = runComposeUiTest {
        var taps = 0
        val off = AppMetricInputOptions(enabled = false)
        setContent { Themed { AppBristolInput(2, { taps++ }, texts(), options = off) } }

        for (type in types) onNodeWithContentDescription("Bristol type $type").assertIsNotEnabled().performClick()
        assertEquals(0, taps)
    }

    @Test
    fun aDisabledInputFadesWholeToTheDisabledOpacityInItsOwnColours() = runComposeUiTest {
        var enabled by mutableStateOf(true)
        setContent {
            Themed {
                AppBristolInput(2, {}, texts(), options = AppMetricInputOptions(enabled = enabled))
            }
        }

        fun strongestAlpha(type: Int) = onNodeWithTag("$BRISTOL_BUTTON_TAG$type").captureToImage().toPixelMap().let {
            (0 until it.width).maxOf { x -> (0 until it.height).maxOf { y -> it[x, y].alpha } }
        }
        fun ring(): Boolean = onNodeWithTag("${BRISTOL_BUTTON_TAG}2").captureToImage().toPixelMap().let {
            (0..RING_ROWS).any { y -> it[it.width / 2, y].alpha > 0.1f }
        }
        assertTrue(strongestAlpha(2) > SOLID, "Solid when enabled")
        enabled = false
        waitForIdle()
        for (type in types) {
            assertTrue(strongestAlpha(type) < DISABLED_OPACITY_LIMIT, "Button $type fades to the disabled opacity")
        }
        assertTrue(ring(), "The chosen ring is still drawn, in its own colour, faded")
    }

    @Test
    fun anEnabledInputIsEnabled() = runComposeUiTest {
        setContent { Themed { AppBristolInput(2, {}, texts()) } }

        for (type in types) onNodeWithContentDescription("Bristol type $type").assertIsEnabled()
    }

    @Test
    fun typeOneIsAtTheStartInBothDirections() = runComposeUiTest {
        var direction by mutableStateOf(LayoutDirection.Ltr)
        setContent { Themed(language = direction.language) { AppBristolInput(null, {}, texts()) } }

        for (way in LayoutDirection.entries) {
            direction = way
            waitForIdle()
            val first = onNodeWithTag("${BRISTOL_BUTTON_TAG}1").getUnclippedBoundsInRoot().left
            val fourth = onNodeWithTag("${BRISTOL_BUTTON_TAG}4").getUnclippedBoundsInRoot().left
            assertEquals(way == LayoutDirection.Ltr, first < fourth, "$way")
        }
    }

    @Test
    fun atTwiceTheTextSizeEveryButtonStaysInsideTheInput() = runComposeUiTest {
        var scale by mutableFloatStateOf(1f)
        setContent { Themed(fontScale = scale) { AppBristolInput(2, {}, texts(), Modifier.testTag(INPUT)) } }
        val before = types.map { onNodeWithTag("$BRISTOL_BUTTON_TAG$it").getUnclippedBoundsInRoot() }

        scale = 2f
        waitForIdle()

        val input = onNodeWithTag(INPUT).getUnclippedBoundsInRoot()
        for (type in types) {
            val bounds = onNodeWithTag("$BRISTOL_BUTTON_TAG$type").getUnclippedBoundsInRoot()
            assertTrue(bounds.left >= input.left - 0.5.dp && bounds.right <= input.right + 0.5.dp, "$type: $bounds")
            assertTrue(bounds.bottom <= input.bottom + 0.5.dp, "$type fits: $bounds in $input")
            assertTrue(bounds.bottom - bounds.top > before[type - 1].let { it.bottom - it.top }, "$type grows")
        }
    }
}
