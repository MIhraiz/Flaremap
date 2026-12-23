package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val INPUT = "severity"
private const val NAME = "Severity"
private const val NONE = "None"
private const val FEWER = "One fewer"
private const val MORE = "One more"
private const val EMPTY = "No value"
private val IsRadio = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton)
private val Light = AppThemeSpec.light.severity
private val bands = 1..SEVERITY_BANDS

private fun texts() = AppSeverityTexts(
    name = NAME,
    none = NONE,
    decrease = FEWER,
    increase = MORE,
    empty = EMPTY,
    value = { "Severity $it of 10" },
    band = { lower, upper -> "Severity $lower to $upper" },
)

private fun band(band: Int) = "Severity ${lowerOfBand(band)} to ${upperOfBand(band)}"

/** S49, A11Y-01, A11Y-03, A11Y-04, A11Y-05, UI-05 and UI-15 for the severity input (`DESIGN_SYSTEM.md` section 11). */
class SeverityInputTest {
    @Test
    fun theBandsAreLowerAndUpperValuesAndTheirLabelsAreIsolatedFromTheText() {
        assertEquals(listOf(1, 3, 5, 7, 9), bands.map(::lowerOfBand))
        assertEquals(listOf(2, 4, 6, 8, 10), bands.map(::upperOfBand))
        assertEquals("\u20681\u20132\u2069", bandLabel(1))
        assertEquals("\u20689\u201310\u2069", bandLabel(5))
    }

    @Test
    fun noValueIsReadAsNoValueAndChoosesNothing() = runComposeUiTest {
        setContent { Themed { AppSeverityInput(null, {}, texts()) } }

        assertEquals(listOf(EMPTY), spoken())
        onNodeWithText("\u2013", useUnmergedTree = true).assertExists()
        onNodeWithContentDescription(FEWER).assertIsNotEnabled()
        onNodeWithContentDescription(MORE).assertIsEnabled()
        for (band in bands) onNodeWithContentDescription(band(band)).assertIsNotSelected()
        onNodeWithText(NONE).assertIsNotSelected()
    }

    @Test
    fun zeroIsTheNoneChipAndNotNoValue() = runComposeUiTest {
        var value by mutableIntStateOf(0)
        setContent { Themed { AppSeverityInput(value, {}, texts()) } }

        onNodeWithText(NONE).assertIsSelected()
        assertEquals(listOf("Severity 0 of 10"), spoken())
        onNodeWithText("0", useUnmergedTree = true).assertExists()
        for (band in bands) onNodeWithContentDescription(band(band)).assertIsNotSelected()
        onNodeWithContentDescription(FEWER).assertIsNotEnabled()
        value = 1
        waitForIdle()
        onNodeWithText(NONE).assertIsNotSelected()
    }

    @Test
    fun theNoneChipIsOneChoiceAmongTheBandsSoItReadsAsARadioButton() = runComposeUiTest {
        setContent { Themed { AppSeverityInput(0, {}, texts()) } }

        onNode(IsRadio and hasText(NONE)).assertIsSelected()
    }

    @Test
    fun theNoneChipSetsZero() = runComposeUiTest {
        val reported = mutableListOf<Int>()
        setContent { Themed { AppSeverityInput(7, { reported += it }, texts()) } }

        onNodeWithText(NONE).performClick()

        assertEquals(listOf(0), reported)
    }

    @Test
    fun aBandButtonGivesItsLowerValueThenTheUpperThenTheLowerAgain() = runComposeUiTest {
        var value by mutableStateOf<Int?>(null)
        val reported = mutableListOf<Int>()
        setContent {
            Themed {
                AppSeverityInput(value, {
                    reported += it
                    value = it
                }, texts())
            }
        }

        repeat(3) { onNodeWithContentDescription(band(2)).performClick() }
        onNodeWithContentDescription(band(5)).performClick()
        onNodeWithContentDescription(band(2)).performClick()

        assertEquals(listOf(3, 4, 3, 9, 3), reported)
    }

    @Test
    fun theSteppersReachEveryValueAndPlusFromNoValueGivesOne() = runComposeUiTest {
        var value by mutableStateOf<Int?>(null)
        val reported = mutableListOf<Int>()
        setContent {
            Themed {
                AppSeverityInput(value, {
                    reported += it
                    value = it
                }, texts())
            }
        }

        onNodeWithContentDescription(MORE).performClick()
        onNodeWithContentDescription(MORE).performClick()
        onNodeWithContentDescription(FEWER).performClick()
        onNodeWithContentDescription(FEWER).performClick()
        onNodeWithContentDescription(FEWER).assertIsNotEnabled()
        value = SEVERITY_MAX
        waitForIdle()
        onNodeWithContentDescription(MORE).assertIsNotEnabled()

        assertEquals(listOf(1, 2, 1, 0), reported)
    }

    @Test
    fun theChosenBandIsSelectedAndHasAPrimaryRingAndTheOthersDoNot() = runComposeUiTest {
        setContent { Themed { AppSeverityInput(6, {}, texts()) } }

        for (band in bands) {
            val button = onNodeWithContentDescription(band(band))
            button.assert(IsRadio)
            if (band == 3) button.assertIsSelected() else button.assertIsNotSelected()
            val pixels = onNodeWithTag("$SEVERITY_BAND_TAG$band").captureToImage().toPixelMap()
            val ring = (0..RING_ROWS).any { y ->
                pixels[pixels.width / 2, y].isNear(LightColors.primary, EDGE_TOLERANCE)
            }
            assertEquals(band == 3, ring, "Ring on band $band")
        }
    }

    @Test
    fun anUnselectedButtonShowsItsLowerValuesColourAndTheSelectedOneTheChosenValues() = runComposeUiTest {
        var value by mutableIntStateOf(2)
        setContent { Themed { AppSeverityInput(value, {}, texts()) } }

        fun centre(band: Int) = onNodeWithTag("$SEVERITY_BAND_TAG$band").captureToImage().toPixelMap().let {
            it[it.width / 2, it.height / 2]
        }
        assertTrue(centre(1).isNear(Light.fill(2), FILL_TOLERANCE), "Selected band 1 shows value 2")
        assertTrue(centre(4).isNear(Light.fill(7), FILL_TOLERANCE), "Band 4 shows its lower value 7")
        value = 1
        waitForIdle()
        assertTrue(centre(1).isNear(Light.fill(1), FILL_TOLERANCE), "Selected band 1 shows value 1")
    }

    @Test
    fun theValueIsOnePoliteLiveRegionAndTheGroupIsNamed() = runComposeUiTest {
        setContent { Themed { AppSeverityInput(4, {}, texts(), Modifier.testTag(INPUT)) } }

        val config = onNodeWithTag(SEVERITY_VALUE_TAG).fetchSemanticsNode().config
        assertEquals(LiveRegionMode.Polite, config[SemanticsProperties.LiveRegion])
        assertEquals(listOf("Severity 4 of 10"), spoken())
        val group = onNodeWithTag(INPUT).fetchSemanticsNode().config[SemanticsProperties.ContentDescription]
        assertEquals(listOf(NAME), group)
    }

    @Test
    fun aDisabledInputIgnoresEveryControl() = runComposeUiTest {
        var taps = 0
        val off = AppMetricInputOptions(enabled = false)
        setContent { Themed { AppSeverityInput(4, { taps++ }, texts(), options = off) } }

        onNodeWithContentDescription(FEWER).assertIsNotEnabled().performClick()
        onNodeWithContentDescription(MORE).assertIsNotEnabled().performClick()
        for (band in bands) onNodeWithContentDescription(band(band)).assertIsNotEnabled().performClick()
        onNodeWithText(NONE).performClick()

        assertEquals(0, taps)
    }

    @Test
    fun theShapesAreTheirSpecifiedSizeAtBothDensitiesAndKeepItAtTwiceTheTextSize() = runComposeUiTest {
        var density by mutableStateOf(AppDensity.Default)
        var scale by mutableFloatStateOf(1f)
        setContent { Themed(fontScale = scale, appDensity = density) { AppSeverityInput(6, {}, texts()) } }

        val expected = listOf(AppDensity.Default to (144.dp to 56.dp), AppDensity.Compact to (96.dp to 40.dp))
        for ((profile, sizes) in expected) {
            for (fontScale in listOf(1f, 2f)) {
                density = profile
                scale = fontScale
                waitForIdle()
                val large = onNodeWithTag(SEVERITY_VALUE_TAG).getUnclippedBoundsInRoot()
                assertEquals(sizes.first, large.right - large.left, "$profile $fontScale large")
                for (band in bands) {
                    val button = onNodeWithTag("$SEVERITY_BAND_TAG$band").getUnclippedBoundsInRoot()
                    assertEquals(sizes.second, button.right - button.left, "$profile $fontScale band $band wide")
                    assertEquals(sizes.second, button.bottom - button.top, "$profile $fontScale band $band high")
                }
            }
        }
    }

    @Test
    fun eachLabelIsUnderItsButton() = runComposeUiTest {
        setContent { Themed { AppSeverityInput(null, {}, texts()) } }

        for (band in bands) {
            val button = onNodeWithTag("$SEVERITY_BAND_TAG$band").getUnclippedBoundsInRoot()
            val label = onNodeWithTag("$SEVERITY_LABEL_TAG$band", useUnmergedTree = true).getUnclippedBoundsInRoot()
            assertTrue(label.top >= button.bottom, "Label $band under its button")
            assertTrue(label.left < button.right && label.right > button.left, "Label $band is under it, not beside")
        }
    }

    @Test
    fun theLowestValueIsAtTheStartAndMinusIsAtTheStartInBothDirections() = runComposeUiTest {
        var direction by mutableStateOf(LayoutDirection.Ltr)
        setContent { Themed(language = direction.language) { AppSeverityInput(6, {}, texts()) } }

        for (way in LayoutDirection.entries) {
            direction = way
            waitForIdle()
            val first = onNodeWithTag("${SEVERITY_BAND_TAG}1").getUnclippedBoundsInRoot().left
            val last = onNodeWithTag("$SEVERITY_BAND_TAG$SEVERITY_BANDS").getUnclippedBoundsInRoot().left
            val minus = onNodeWithContentDescription(FEWER).getUnclippedBoundsInRoot().left
            val plus = onNodeWithContentDescription(MORE).getUnclippedBoundsInRoot().left
            assertEquals(way == LayoutDirection.Ltr, first < last, "$way bands")
            assertEquals(way == LayoutDirection.Ltr, minus < plus, "$way steppers")
        }
    }

    @Test
    fun aTapInTheCornerOfABandButtonStillCounts() = runComposeUiTest {
        val reported = mutableListOf<Int>()
        setContent { Themed { AppSeverityInput(null, { reported += it }, texts()) } }

        for (band in bands) {
            onNodeWithTag("$SEVERITY_BAND_TAG$band").performTouchInput { click(Offset(2f, 2f)) }
        }

        assertEquals(bands.map(::lowerOfBand), reported)
    }

    @Test
    fun theEdgeIsJudgedAgainstTheSurfaceTheInputSitsOn() {
        val light = AppThemeSpec.light
        val dark = AppThemeSpec.dark
        fun edge(severity: SeverityColors, value: Int, parent: Color) =
            needsSeverityStroke(severity.fill(value), parent)
            // In a sheet: light 5 is below 3:1 and 6 is above it; dark 2 is below and 3 is above.
        assertTrue(edge(light.severity, 5, light.colors.surfaceContainerLow), "light 5 in a sheet")
        assertTrue(!edge(light.severity, 6, light.colors.surfaceContainerLow), "light 6 in a sheet")
        assertTrue(edge(dark.severity, 2, dark.colors.surfaceContainerLow), "dark 2 in a sheet")
        assertTrue(!edge(dark.severity, 3, dark.colors.surfaceContainerLow), "dark 3 in a sheet")
    }

    @Test
    fun eachPlacementJudgesAgainstItsOwnSurface() = runComposeUiTest {
        val expected = mapOf(
            AppChipPlacement.Screen to LightColors.surface,
            AppChipPlacement.Card to LightColors.surfaceContainer,
            AppChipPlacement.Sheet to LightColors.surfaceContainerLow,
        )
        var placement by mutableStateOf(AppChipPlacement.Screen)
        var seen: Color? = null
        setContent {
            Themed {
                seen = placement.metricSurface()
            }
        }
        for ((each, colour) in expected) {
            placement = each
            waitForIdle()
            assertEquals(colour, seen, "$each")
        }
    }

    @Test
    fun inASheetTheLargeShapeHasAnEdgeOnlyWhereItsSurfaceGivesTooLittleContrast() = runComposeUiTest {
        val dark = AppThemeSpec.dark.severity
        var value by mutableIntStateOf(2)
        setContent {
            AppTheme(darkTheme = true) {
                AppSeverityInput(value, {}, texts())
            }
        }

        fun edge(): List<Color> {
            val pixels = onNodeWithTag(SEVERITY_VALUE_TAG).captureToImage().toPixelMap()
            val row = pixels.height / 2
            val first = (0 until pixels.width).first { pixels[it, row].alpha > 0.5f }
            return (first until first + EDGE_PIXELS).map { pixels[it, row] }
        }
        // Dark 2 is 2.7:1 on a sheet and gets the edge; dark 3 is over 3:1 on a sheet and 3:1 or under on the chip
        // container beneath it, so a sheet gives it none.
        assertTrue(edge().any { !it.isNear(dark.fill(2), EDGE_TOLERANCE) }, "An edge on 2: ${edge()}")
        value = 3
        waitForIdle()
        assertTrue(edge().all { it.isNear(dark.fill(3), EDGE_TOLERANCE) }, "No edge on 3: ${edge()}")
    }

    @Test
    fun aDisabledInputFadesItsShapesAndLeavesTheSteppersToMaterial() = runComposeUiTest {
        var enabled by mutableStateOf(true)
        setContent { Themed { AppSeverityInput(8, {}, texts(), options = AppMetricInputOptions(enabled = enabled)) } }

        fun strongest(tag: String) = onNodeWithTag(tag).captureToImage().toPixelMap().let {
            (0 until it.width).maxOf { x -> (0 until it.height).maxOf { y -> it[x, y].alpha } }
        }
        assertTrue(strongest(SEVERITY_VALUE_TAG) > SOLID, "Large shape is solid enabled")
        enabled = false
        waitForIdle()
        assertTrue(strongest(SEVERITY_VALUE_TAG) < FADED, "Large shape fades once, not twice")
        assertTrue(strongest(SEVERITY_VALUE_TAG) > FADED_FLOOR, "Large shape fades only once")
        for (band in bands) {
            assertTrue(strongest("$SEVERITY_BAND_TAG$band") < FADED, "Band $band fades")
            assertTrue(strongest("$SEVERITY_BAND_TAG$band") > FADED_FLOOR, "Band $band fades once")
        }
        // The steppers and the chip take Material's disabled colours alone, so the fade is not applied to them again.
        for (name in listOf(FEWER, MORE)) {
            val strength = onNodeWithContentDescription(name).strongestAlpha()
            assertTrue(strength > FADED_FLOOR, "$name fades once: $strength")
        }
        assertTrue(onNodeWithText(NONE).strongestAlpha() > FADED_FLOOR, "None fades once")
    }

    @Test
    fun everyBandLabelStaysOnOneLineAt288dpAndTwiceTheTextSize() = runComposeUiTest {
        setContent { Themed(fontScale = 2f) { Box(Modifier.width(288.dp)) { AppSeverityInput(null, {}, texts()) } } }

        val heights = bands.map {
            onNodeWithTag("$SEVERITY_LABEL_TAG$it", useUnmergedTree = true).getUnclippedBoundsInRoot().let { b ->
                b.bottom - b.top
            }
        }
        assertTrue(heights.all { it == heights.first() }, "A label wraps: $heights")
    }

    @Test
    fun theBandRowFitsA288dpWidthAndKeepsItsTargets() = runComposeUiTest {
        setContent { Themed { Box(Modifier.width(288.dp)) { AppSeverityInput(null, {}, texts()) } } }

        val first = onNodeWithTag("${SEVERITY_BAND_TAG}1").getUnclippedBoundsInRoot()
        val last = onNodeWithTag("$SEVERITY_BAND_TAG$SEVERITY_BANDS").getUnclippedBoundsInRoot()
        assertTrue(last.right - first.left <= 288.dp, "The row is ${last.right - first.left} wide")
        for (band in bands) {
            val button = onNodeWithTag("$SEVERITY_BAND_TAG$band").getUnclippedBoundsInRoot()
            assertTrue(button.right - button.left >= 48.dp, "Band $band is ${button.right - button.left} wide")
            assertTrue(button.bottom - button.top >= 48.dp, "Band $band is ${button.bottom - button.top} high")
        }
    }

    private fun ComposeUiTest.spoken(): List<String> =
        onNodeWithTag(SEVERITY_VALUE_TAG).fetchSemanticsNode().config[SemanticsProperties.ContentDescription]
}

private const val RING_ROWS = 3
private const val EDGE_PIXELS = 3
private const val SOLID = 0.9f
private const val FADED = 0.5f
private const val FADED_FLOOR = 0.3f

private fun SemanticsNodeInteraction.strongestAlpha(): Float = captureToImage().toPixelMap().let {
    (0 until it.width).maxOf { x -> (0 until it.height).maxOf { y -> it[x, y].alpha } }
}
