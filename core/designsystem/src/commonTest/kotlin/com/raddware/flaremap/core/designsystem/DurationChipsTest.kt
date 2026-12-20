package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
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
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val INPUT = "duration"
private const val OTHER = "Other"
private val NARROW = 160.dp
private val IsRadio = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton)

private fun label(minutes: Int): String = when (minutes) {
    60 -> "1 h"
    120 -> "2 h"
    else -> "$minutes min"
}

private val Texts = AppDurationTexts(name = "Flare length", other = OTHER, presetLabel = ::label)
private val Labels = listOf("15 min", "30 min", "1 h", "2 h", OTHER)

/** S49, A11Y-01, A11Y-03, A11Y-04, A11Y-05, UI-05 and UI-15 for the duration chips (`DESIGN_SYSTEM.md` section 11). */
class DurationChipsTest {
    @Test
    fun offersTheFourPresetsInMinutesThenOther() {
        assertEquals(listOf(15, 30, 60, 120), DurationPresetMinutes)
    }

    @Test
    fun noValueChoosesNoChipAndEachPresetChoosesOnlyItself() = runComposeUiTest {
        var minutes by mutableStateOf<Int?>(null)
        setContent { Themed { AppDurationChips(minutes, {}, Texts) } }

        checks().assertCountEquals(0)
        for ((index, preset) in DurationPresetMinutes.withIndex()) {
            minutes = preset
            waitForIdle()
            for (chip in Labels) {
                if (chip == Labels[index]) chip(chip).assertIsSelected() else chip(chip).assertIsNotSelected()
            }
            checks().assertCountEquals(1)
        }
    }

    @Test
    fun zeroIsAValueNotNoValue() = runComposeUiTest {
        setContent { Themed { AppDurationChips(minutes = 0, onChoose = {}, texts = Texts) } }

        chip(OTHER).assertIsSelected()
    }

    @Test
    fun aValueThatIsNotAPresetChoosesOtherAndShowsTheCallersLabel() = runComposeUiTest {
        var other by mutableStateOf(OTHER)
        setContent {
            Themed { AppDurationChips(45, {}, AppDurationTexts(Texts.name, other, Texts.presetLabel)) }
        }

        chip(OTHER).assertIsSelected()
        for (preset in Labels.dropLast(1)) chip(preset).assertIsNotSelected()
        other = "45 min"
        waitForIdle()
        chip("45 min").assertIsSelected()
    }

    @Test
    fun aPresetReportsItsMinutesAndOtherOnlyReportsTheTap() = runComposeUiTest {
        val reported = mutableListOf<AppDurationChoice>()
        setContent { Themed { AppDurationChips(null, { reported += it }, Texts) } }

        for (preset in Labels.dropLast(1)) chip(preset).performClick()
        chip(OTHER).performClick()

        assertEquals(DurationPresetMinutes.map { AppDurationChoice.Preset(it) } + AppDurationChoice.Other, reported)
    }

    @Test
    fun theGroupIsNamedAndOnlyTheChosenChipHasTheCheck() = runComposeUiTest {
        setContent { Themed { AppDurationChips(30, {}, Texts) } }

        onNode(hasContentDescription(Texts.name)).assertExists()
        checks().assertCountEquals(1)
        val check = checks()[0].getUnclippedBoundsInRoot()
        val chosen = chip("30 min").getUnclippedBoundsInRoot()
        assertTrue(check.left >= chosen.left && check.right <= chosen.right, "The check is in the 30 min chip")
    }

    @Test
    fun theInputIsAsHighAsTheThemesTarget() = runComposeUiTest {
        var density by mutableStateOf(AppDensity.Default)
        setContent {
            Themed(appDensity = density) { AppDurationChips(null, {}, Texts, Modifier.testTag(INPUT)) }
        }

        for ((profile, target) in listOf(AppDensity.Default to 48.dp, AppDensity.Compact to 40.dp)) {
            density = profile
            waitForIdle()
            val bounds = onNodeWithTag(INPUT).getUnclippedBoundsInRoot()
            assertEquals(target, bounds.bottom - bounds.top, "$profile")
        }
    }

    @Test
    fun aDisabledInputIgnoresTapsAndIsReadAsDisabled() = runComposeUiTest {
        var taps = 0
        setContent {
            Themed {
                AppDurationChips(
                    minutes = 30,
                    onChoose = { taps++ },
                    texts = Texts,
                    options = AppMetricInputOptions(enabled = false),
                )
            }
        }

        for (text in Labels) chip(text).assertIsNotEnabled().performClick()
        chip("30 min").assertIsSelected()

        assertEquals(0, taps)
    }

    @Test
    fun theChipsRunFromTheStartInBothDirections() = runComposeUiTest {
        var direction by mutableStateOf(LayoutDirection.Ltr)
        setContent { Themed(language = direction.language) { AppDurationChips(null, {}, Texts) } }

        for (way in LayoutDirection.entries) {
            direction = way
            waitForIdle()
            val lefts = Labels.map { chip(it).getUnclippedBoundsInRoot().left }
            val ascending = lefts == lefts.sorted()
            assertEquals(way == LayoutDirection.Ltr, ascending, "$way: $lefts")
        }
    }

    @Test
    fun theChipsWrapAtTwiceTheTextSizeAndStayInsideTheInput() = runComposeUiTest {
        var scale by mutableFloatStateOf(1f)
        setContent {
            Themed(fontScale = scale) {
                Box(Modifier.width(NARROW)) { AppDurationChips(null, {}, Texts, Modifier.testTag(INPUT)) }
            }
        }
        val normal = onNodeWithTag(INPUT).getUnclippedBoundsInRoot().let { it.bottom - it.top }

        scale = 2f
        waitForIdle()

        val input = onNodeWithTag(INPUT).getUnclippedBoundsInRoot()
        assertTrue(input.bottom - input.top > normal, "Taller at 200%")
        val tops = Labels.map { chip(it).getUnclippedBoundsInRoot().top }
        assertTrue(tops.distinct().size > 1, "The chips wrap onto more than one line: $tops")
        for (text in Labels) {
            val bounds = chip(text).getUnclippedBoundsInRoot()
            assertTrue(bounds.left >= input.left - 0.5.dp && bounds.right <= input.right + 0.5.dp, "$text: $bounds")
        }
    }

    private fun ComposeUiTest.chip(text: String): SemanticsNodeInteraction = onNode(IsRadio and hasText(text))

    private fun ComposeUiTest.checks() = onAllNodesWithTag(CHIP_CHECK_TAG, useUnmergedTree = true)
}
