package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private val Texts = AppYesNoTexts(name = "Itch present", yes = "Yes", no = "No")
private const val INPUT = "yes-no"
private val NARROW = 120.dp
private val IsRadio = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton)

/** S49, A11Y-01, A11Y-03, A11Y-04, A11Y-05, UI-05 and UI-15 for the yes/no chips (`DESIGN_SYSTEM.md` section 11). */
class YesNoChipsTest {
    @Test
    fun noValueIsNeitherChipChosenAndNoIsNotNoValue() = runComposeUiTest {
        var value by mutableStateOf<Boolean?>(null)
        setContent { Themed { AppYesNoChips(value, onValueChange = {}, texts = Texts) } }

        yes().assertIsNotSelected()
        no().assertIsNotSelected()
        checks().assertCountEquals(0)

        value = false
        waitForIdle()
        yes().assertIsNotSelected()
        no().assertIsSelected()

        value = true
        waitForIdle()
        yes().assertIsSelected()
        no().assertIsNotSelected()
    }

    @Test
    fun aTapReportsItsAnswerWhetherOrNotItIsChosen() = runComposeUiTest {
        val answers = mutableListOf<Boolean>()
        setContent { Themed { AppYesNoChips(value = true, onValueChange = { answers += it }, texts = Texts) } }

        no().performClick()
        yes().performClick()

        assertEquals(listOf(false, true), answers)
    }

    @Test
    fun onlyTheChosenChipHasTheCheck() = runComposeUiTest {
        var value by mutableStateOf<Boolean?>(true)
        setContent { Themed { AppYesNoChips(value, onValueChange = {}, texts = Texts) } }

        checks().assertCountEquals(1)
        assertTrue(checkIsIn(yes()), "The check is in the Yes chip")

        value = false
        waitForIdle()
        checks().assertCountEquals(1)
        assertTrue(checkIsIn(no()), "The check is in the No chip")
    }

    @Test
    fun theGroupIsNamedAndTheChipsAreReadWithTheirTextAndState() = runComposeUiTest {
        setContent { Themed { AppYesNoChips(value = false, onValueChange = {}, texts = Texts) } }

        onNode(hasContentDescription(Texts.name)).assertExists()
        yes().assertIsNotSelected()
        no().assertIsSelected()
    }

    @Test
    fun theInputIsAsHighAsTheThemesTargetAndATouchAboveAChipReachesIt() = runComposeUiTest {
        var density by mutableStateOf(AppDensity.Default)
        var answer: Boolean? = null
        setContent {
            Themed(appDensity = density) {
                AppYesNoChips(null, onValueChange = { answer = it }, texts = Texts, modifier = Modifier.testTag(INPUT))
            }
        }

        for ((profile, target) in listOf(AppDensity.Default to 48.dp, AppDensity.Compact to 40.dp)) {
            density = profile
            waitForIdle()
            answer = null
            val input = onNodeWithTag(INPUT).getUnclippedBoundsInRoot()
            assertEquals(target, input.bottom - input.top, "$profile: the chips' target")
            val chip = no().getUnclippedBoundsInRoot()
            assertTrue(chip.top - input.top > 1.dp, "$profile: the chip sits inside its target")
            val centre = (chip.left + chip.right).value / 2 - input.left.value
            // 1dp inside the input's top edge, above the No chip.
            onNodeWithTag(INPUT).performTouchInput { click(Offset(centre.dp.toPx(), 1.dp.toPx())) }
            waitForIdle()
            assertEquals(false, answer, "$profile: a touch in the margin reaches No")
        }
    }

    @Test
    fun theChipsAreOnTheSheetsContainerByDefaultAndOnThePlacementsWhenAsked() = runComposeUiTest {
        var options by mutableStateOf(AppMetricInputOptions())
        setContent { Themed { AppYesNoChips(null, onValueChange = {}, texts = Texts, options = options) } }

        assertTrue(fill(yes()).isNear(LightColors.surfaceContainerHigh, FILL_TOLERANCE), "Default is the sheet's")
        val expected = mapOf(
            AppChipPlacement.Screen to LightColors.surfaceContainer,
            AppChipPlacement.Card to LightColors.surface,
        )
        for ((where, color) in expected) {
            options = AppMetricInputOptions(placement = where)
            waitForIdle()
            assertTrue(fill(no()).isNear(color, FILL_TOLERANCE), "$where")
        }
    }

    @Test
    fun aDisabledInputIgnoresTapsAndIsReadAsDisabledWithItsChoice() = runComposeUiTest {
        var taps = 0
        setContent {
            Themed {
                AppYesNoChips(
                    value = true,
                    onValueChange = { taps++ },
                    texts = Texts,
                    options = AppMetricInputOptions(enabled = false),
                )
            }
        }

        yes().assertIsNotEnabled().assertIsSelected().performClick()
        no().assertIsNotEnabled().performClick()

        assertEquals(0, taps)
    }

    @Test
    fun yesIsAtTheStartInBothDirections() = runComposeUiTest {
        var direction by mutableStateOf(LayoutDirection.Ltr)
        setContent {
            Themed(language = direction.language) { AppYesNoChips(null, onValueChange = {}, texts = Texts) }
        }

        for (way in LayoutDirection.entries) {
            direction = way
            waitForIdle()
            assertEquals(way == LayoutDirection.Ltr, left(yes()) < left(no()), "$way")
        }
    }

    @Test
    fun theChipsWrapAndGrowAtTwiceTheTextSizeWithoutClipping() = runComposeUiTest {
        var scale by mutableFloatStateOf(1f)
        setContent {
            Themed(fontScale = scale) {
                Box(Modifier.width(NARROW)) {
                    AppYesNoChips(null, onValueChange = {}, texts = Texts, modifier = Modifier.testTag(INPUT))
                }
            }
        }
        val normal = onNodeWithTag(INPUT).getUnclippedBoundsInRoot().let { it.bottom - it.top }

        scale = 2f
        waitForIdle()

        val input = onNodeWithTag(INPUT).getUnclippedBoundsInRoot()
        assertTrue(input.bottom - input.top > normal, "Taller at 200%: ${input.bottom - input.top} against $normal")
        for (chip in listOf(yes(), no())) {
            val bounds = chip.getUnclippedBoundsInRoot()
            assertTrue(bounds.left >= input.left - 0.5.dp && bounds.right <= input.right + 0.5.dp, "Inside: $bounds")
        }
        assertTrue(no().getUnclippedBoundsInRoot().top >= yes().getUnclippedBoundsInRoot().bottom, "No wraps below Yes")
    }

    private fun ComposeUiTest.yes() = onNode(IsRadio and hasText(Texts.yes))

    private fun ComposeUiTest.no() = onNode(IsRadio and hasText(Texts.no))

    private fun ComposeUiTest.checks() = onAllNodesWithTag(CHIP_CHECK_TAG, useUnmergedTree = true)

    private fun ComposeUiTest.checkIsIn(chip: SemanticsNodeInteraction): Boolean {
        val check = checks()[0].getUnclippedBoundsInRoot()
        val bounds = chip.getUnclippedBoundsInRoot()
        return check.left >= bounds.left && check.right <= bounds.right
    }

    private fun left(chip: SemanticsNodeInteraction): Dp = chip.getUnclippedBoundsInRoot().left

    /** The chip's fill, 4dp in from its start edge at mid height: inside the pill, before any icon or text. */
    private fun ComposeUiTest.fill(chip: SemanticsNodeInteraction): Color {
        val pixels = chip.captureToImage().toPixelMap()
        return pixels[(4 * density.density).toInt(), pixels.height / 2]
    }
}
