package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val SCALE = "scale"
private val levels = LEVEL_MIN..LEVEL_MAX

/** The room a 320dp window leaves between its 16dp margins. */
private val NarrowWidth = 288.dp

private fun texts() = AppLevelTexts("Stress", { "Stress, level $it of 5" }, "Clear", "Calm", "Very stressed")

/** The level scale (`DESIGN_SYSTEM.md` section 11; context trackers `HANDOFF.md`, sections 2 and 5). */
class LevelScaleTest {
    @Test
    fun onlyTheChosenLevelIsSelectedAndNoneWithNoValue() = runComposeUiTest {
        var level by mutableStateOf<Int?>(null)
        setContent { Themed { AppLevelScale(level, {}, texts()) } }

        for (chosen in listOf(null) + levels) {
            level = chosen
            waitForIdle()
            for (other in levels) {
                if (other == chosen) button(other).assertIsSelected() else button(other).assertIsNotSelected()
            }
        }
    }

    @Test
    fun aTapReportsItsLevelAndASecondTapClearsIt() = runComposeUiTest {
        var level by mutableStateOf<Int?>(null)
        val reported = mutableListOf<Int?>()
        setContent {
            Themed {
                AppLevelScale(
                    level = level,
                    onLevelChange = {
                        reported += it
                        level = it
                    },
                    texts = texts(),
                )
            }
        }

        for (tapped in listOf(3, 5, 5, 1)) button(tapped).performClick()

        assertEquals(listOf(3, 5, null, 1), reported)
    }

    /** S1242: a chosen radio button takes no tap from Android's screen reader, so these are buttons. */
    @Test
    fun eachLevelIsAButtonAndTheChosenOneSaysThatATapClearsIt() = runComposeUiTest {
        setContent { Themed { AppLevelScale(3, {}, texts(), Modifier.testTag(SCALE)) } }

        for (level in levels) {
            button(level).assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            val click = button(level).fetchSemanticsNode().config[SemanticsActions.OnClick]
            assertEquals("Clear".takeIf { level == 3 }, click.label, "Level $level")
            assertTrue(click.action != null, "Level $level still takes the tap")
        }
        val group = onNodeWithTag(SCALE).fetchSemanticsNode().config
        assertEquals(listOf("Stress"), group[SemanticsProperties.ContentDescription])
    }

    @Test
    fun theChosenLevelHasAPrimaryRingOnPrimaryContainerAndTheOthersNeither() = runComposeUiTest {
        setContent { Themed { AppLevelScale(2, {}, texts()) } }
        waitForIdle()

        val chosen = pixels(2)
        val other = pixels(3)
        val beside = chosen[chosen.width * 6 / 56, chosen.height / 2]
        assertTrue(chosen[chosen.width / 2, 1].isNear(LightColors.primary, EDGE_TOLERANCE), "The ring")
        assertTrue(beside.isNear(LightColors.primaryContainer, FILL_TOLERANCE), "The chosen container: $beside")
        assertTrue(other[other.width / 2, 1].isNear(LightColors.surfaceContainerHigh, FILL_TOLERANCE), "No ring")
    }

    /** The bars are counted in a line above the low ones, which stand for the levels not reached. */
    @Test
    fun eachGlyphHasAsManyRisingBarsAsItsLevel() = runComposeUiTest {
        setContent { Themed { AppLevelScale(null, {}, texts()) } }

        for (level in levels) {
            val glyph = glyph(level)
            val y = glyph.height - glyph.height * 6 / 20
            val ink = (0 until glyph.width).map { glyph[it, y].isNear(LightColors.onSurface, EDGE_TOLERANCE) }
            assertEquals(level, (listOf(false) + ink).zipWithNext().count { (a, b) -> !a && b }, "Level $level")
        }
        val highest = glyph(LEVEL_MAX)
        val tops = (0 until LEVEL_MAX).map { bar ->
            val x = (bar * 6 + 2) * highest.width / 28
            (0 until highest.height).first { highest[x, it].isNear(LightColors.onSurface, EDGE_TOLERANCE) }
        }
        assertEquals(tops.distinct().sortedDescending(), tops, "Each bar is taller than the one before")
    }

    @Test
    fun theButtonsAre56And48AtCompactWithTheWordsUnderTheEnds() = runComposeUiTest {
        var density by mutableStateOf(AppDensity.Default)
        setContent { Themed(appDensity = density) { AppLevelScale(null, {}, texts()) } }

        for ((profile, size) in listOf(AppDensity.Default to 56.dp, AppDensity.Compact to 48.dp)) {
            density = profile
            waitForIdle()
            for (level in levels) {
                assertNear(size, bounds(level).width, "$profile, level $level wide")
                assertNear(size, bounds(level).height, "$profile, level $level high")
            }
            assertTrue(word("Calm").top >= bounds(1).bottom, "$profile: under the buttons")
            assertNear(bounds(1).left, word("Calm").left, "$profile: the lowest at the start")
            assertNear(bounds(5).right, word("Very stressed").right, "$profile: the highest at the end")
        }
    }

    @Test
    fun inANarrowWindowTheButtonsShrinkTogetherAndKeepTheTarget() = runComposeUiTest {
        setContent {
            Themed { Box(Modifier.width(NarrowWidth)) { AppLevelScale(null, {}, texts(), Modifier.testTag(SCALE)) } }
        }

        val widths = levels.map { bounds(it).width }
        assertTrue(widths.all { it >= 48.dp && it < 56.dp }, "$widths")
        assertTrue(widths.max() - widths.min() <= 1.dp, "Equal: $widths")
        assertTrue(bounds(5).right <= onNodeWithTag(SCALE).getUnclippedBoundsInRoot().right + 0.5.dp, "Inside")
    }

    @Test
    fun levelOneIsAtTheStartInBothDirectionsAndTheBarsDoNotMirror() = runComposeUiTest {
        var direction by mutableStateOf(LayoutDirection.Ltr)
        setContent { Themed(language = direction.language) { AppLevelScale(null, {}, texts()) } }

        for (way in LayoutDirection.entries) {
            direction = way
            waitForIdle()
            assertEquals(way == LayoutDirection.Ltr, bounds(1).left < bounds(5).left, "$way")
            assertEquals(way == LayoutDirection.Ltr, word("Calm").left < word("Very stressed").left, "$way: words")
            val glyph = glyph(LEVEL_MAX)
            fun reached(x: Int) = glyph[x, glyph.height / 5].isNear(LightColors.onSurface, EDGE_TOLERANCE)
            assertTrue(reached(glyph.width * 26 / 28) && !reached(glyph.width * 2 / 28), "$way: tallest at the right")
        }
    }

    @Test
    fun atTwiceTheTextSizeTheButtonsGrowAndNothingIsCut() = runComposeUiTest {
        var scale by mutableFloatStateOf(1f)
        setContent {
            Themed(fontScale = scale) {
                Box(Modifier.width(NarrowWidth)) { AppLevelScale(2, {}, texts(), Modifier.testTag(SCALE)) }
            }
        }
        val before = bounds(3).height

        scale = 2f
        waitForIdle()

        val whole = onNodeWithTag(SCALE).getUnclippedBoundsInRoot()
        for (level in levels) {
            val number = word("$level")
            assertTrue(bounds(level).height > before, "Level $level grows")
            assertTrue(number.top >= bounds(level).top && number.bottom <= bounds(level).bottom, "$level is inside")
        }
        for (end in listOf("Calm", "Very stressed")) {
            assertTrue(word(end).bottom <= whole.bottom && word(end).right <= whole.right, "\"$end\" is inside")
        }
        assertTrue(word("Calm").right <= word("Very stressed").left, "The words do not meet")
    }

    @Test
    fun theKeyboardChoosesALevelAndShowsItsFocus() = runComposeUiTest {
        val reported = mutableListOf<Int?>()
        setContent {
            Themed {
                Box(Modifier.testTag(FRAME_TAG).padding(8.dp)) { AppLevelScale(null, { reported += it }, texts()) }
            }
        }

        button(1).requestFocus()
        waitForIdle()
        assertTrue(ringIsDrawn("${LEVEL_BUTTON_TAG}1"), "The focus ring")
        button(1).performKeyInput { pressKey(Key.Enter) }
        waitForIdle()

        assertEquals(listOf<Int?>(1), reported)
    }

    @Test
    fun aDisabledScaleIgnoresTapsAndFades() = runComposeUiTest {
        var enabled by mutableStateOf(true)
        var taps = 0
        setContent {
            Themed { AppLevelScale(2, { taps++ }, texts(), options = AppMetricInputOptions(enabled = enabled)) }
        }
        fun strongest() = pixels(2).let { p -> (0 until p.width).maxOf { x -> p[x, p.height / 2].alpha } }
        assertTrue(strongest() > 0.9f, "Solid when enabled")

        enabled = false
        waitForIdle()

        for (level in levels) button(level).assertIsNotEnabled().performClick()
        assertEquals(0, taps)
        assertTrue(strongest() < 0.45f, "Faded")
    }

    private fun ComposeUiTest.button(level: Int) = onNodeWithContentDescription("Stress, level $level of 5")

    private fun ComposeUiTest.bounds(level: Int): DpRect =
        onNodeWithTag("$LEVEL_BUTTON_TAG$level").getUnclippedBoundsInRoot()

    private fun ComposeUiTest.word(text: String): DpRect =
        onNodeWithText(text, useUnmergedTree = true).getUnclippedBoundsInRoot()

    private fun ComposeUiTest.pixels(level: Int): PixelMap =
        onNodeWithTag("$LEVEL_BUTTON_TAG$level").captureToImage().toPixelMap()

    private fun ComposeUiTest.glyph(level: Int): PixelMap =
        onNodeWithTag("$LEVEL_GLYPH_TAG$level", useUnmergedTree = true).captureToImage().toPixelMap()

    private fun assertNear(expected: Dp, actual: Dp, what: String) =
        assertTrue(abs((expected - actual).value) <= 0.6f, "$what: $actual, not $expected")
}
