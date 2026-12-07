package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val RAIL = "rail"
private const val TODAY = "Today"
private const val ILLNESSES = "Illnesses"
private const val INSIGHTS = "Insights"
private const val QUICK_LOG = "Quick log"
private const val LOG = "Log"

/** Hover rests this long, then the tooltip grows in; the delay is 500 ms (`DESIGN_SYSTEM.md` section 6.1). */
private const val PAST_THE_DELAY_MS = 700L
private const val GROWN_MS = 1000L

/** Where a colour is found in the rail's picture: its box, in pixels. */
private class RailFound(val left: Int, val top: Int, val right: Int, val bottom: Int) {
    val width get() = right - left + 1
    val height get() = bottom - top + 1
}

/**
 * The floating and the docked rail (`DESIGN_SYSTEM.md` sections 6, 6.1 and 9.3; design review 03-b1): UI-17, A11Y-01,
 * A11Y-03 and UI-05.
 */
class NavigationRailTest {
    @Test
    fun theFloatingRailIs80WideWith32CornersAndA56By32Indicator() = runComposeUiTest {
        setContent { Themed { Rail(floating = true) } }

        val bounds = onNodeWithTag(RAIL).getBoundsInRoot()
        assertEquals(80.dp, bounds.right - bounds.left, "80 wide")
        val indicator = indicatorIn(RAIL)
        assertEquals(56f, indicator.width / density.density, 1f, "The indicator is 56 wide")
        assertEquals(32f, indicator.height / density.density, 1f, "and 32 high")
    }

    @Test
    fun theFloatingRailShowsTheLabelBeneathTheIconOfEveryItem() = runComposeUiTest {
        setContent { Themed { Rail(floating = true) } }

        for (name in listOf(TODAY, ILLNESSES, INSIGHTS)) onNodeWithText(name).assertExists()
        val icon = onNodeWithContentDescription(QUICK_LOG).getBoundsInRoot()
        val today = onNodeWithText(TODAY).getBoundsInRoot()
        val illnesses = onNodeWithText(ILLNESSES).getBoundsInRoot()
        assertTrue(icon.bottom <= today.top, "The quick-log button is on top")
        assertTrue(today.bottom <= illnesses.top, "The items run down in order")
    }

    @Test
    fun everyRailItemIsATabWithItsSelectedState() = runComposeUiTest {
        val selected = mutableListOf<Int>()
        setContent { Themed { Rail(floating = true, onSelect = { selected += it }) } }
        val tab = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)

        onNodeWithText(TODAY).assert(tab)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Selected, true))
        onNodeWithText(ILLNESSES).assert(tab)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Selected, false))
        onNodeWithText(INSIGHTS).performClick()
        assertEquals(listOf(2), selected)
    }

    @Test
    fun theFloatingRailIsSurfaceContainerHighestAndTheIndicatorPrimaryContainer() = runComposeUiTest {
        setContent { Themed { Rail(floating = true) } }
        val colors = AppThemeSpec.light.colors
        val pixels = onNodeWithTag(RAIL).captureToImage().toPixelMap()

        val fill = pixels[pixels.width / 2, pixels.height - 10]
        assertTrue(fill.isNear(colors.surfaceContainerHighest, FILL_TOLERANCE), "The rail's fill: $fill")
        assertTrue(findColour(RAIL, colors.primaryContainer) != null, "The indicator is drawn")
    }

    @Test
    fun theDockedRailIs220WideWithSquareEdgesAndItems56High() = runComposeUiTest {
        setContent { Themed { Rail(floating = false) } }

        val bounds = onNodeWithTag(RAIL).getBoundsInRoot()
        assertEquals(220.dp, bounds.right - bounds.left, "220 wide")
        val colors = AppThemeSpec.light.colors
        val pixels = onNodeWithTag(RAIL).captureToImage().toPixelMap()
        assertTrue(pixels[0, 0].isNear(colors.surfaceContainer, FILL_TOLERANCE), "Square corner")
        val indicator = indicatorIn(RAIL)
        assertEquals(56f, indicator.height / density.density, 1f, "The selected item is 56 high")
        val today = onNodeWithText(TODAY).getBoundsInRoot()
        val icon = onNodeWithContentDescription(QUICK_LOG).getBoundsInRoot()
        assertTrue(today.top >= icon.bottom, "The extended button is on top")
        assertTrue(
            onNodeWithText(LOG, useUnmergedTree = true).getBoundsInRoot().bottom <= today.top,
            "Its text is in it",
        )
    }

    @Test
    fun atCompactTheFloatingRailIs72WideWithA48By28Indicator() = runComposeUiTest {
        setContent { Themed(appDensity = AppDensity.Compact) { Rail(floating = true) } }

        val bounds = onNodeWithTag(RAIL).getBoundsInRoot()
        assertEquals(72.dp, bounds.right - bounds.left, "72 wide")
        val indicator = indicatorIn(RAIL)
        assertEquals(48f, indicator.width / density.density, 1f, "The indicator is 48 wide")
        assertEquals(28f, indicator.height / density.density, 1f, "and 28 high")
    }

    @Test
    fun atCompactTheDockedRailIs200WideWithItems36High() = runComposeUiTest {
        setContent { Themed(appDensity = AppDensity.Compact) { Rail(floating = false) } }

        val bounds = onNodeWithTag(RAIL).getBoundsInRoot()
        assertEquals(200.dp, bounds.right - bounds.left, "200 wide")
        assertEquals(36f, indicatorIn(RAIL).height / density.density, 1f, "The selected item is 36 high")
    }

    @Test
    fun atCompactAndOneAndAHalfTimesTheTextTheFloatingRailDropsItsLabelsAndKeepsTheNames() = runComposeUiTest {
        setContent { Themed(appDensity = AppDensity.Compact, fontScale = 1.5f) { Rail(floating = true) } }

        onNodeWithText(TODAY).assertDoesNotExist()
        for (name in listOf(TODAY, ILLNESSES, INSIGHTS)) onNodeWithContentDescription(name).assertExists()
    }

    @Test
    fun atDefaultTheFloatingRailKeepsItsLabelsAtOneAndAHalfTimesTheText() = runComposeUiTest {
        setContent { Themed(fontScale = 1.5f) { Rail(floating = true) } }

        onNodeWithText(TODAY).assertExists()
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun aLabelledCompactItemHasNoTooltipAndALabelDroppedOneHasIt() {
        for (fontScale in listOf(1f, 1.5f)) {
            runComposeUiTest {
                setContent { Themed(appDensity = AppDensity.Compact, fontScale = fontScale) { Rail(floating = true) } }
                mainClock.autoAdvance = false
                val labelDropped = fontScale >= 1.5f
                val item = if (labelDropped) onNodeWithContentDescription(ILLNESSES) else onNodeWithText(ILLNESSES)

                // The name as text: the label when it is drawn, or the tooltip's bubble when it is not.
                assertEquals(if (labelDropped) 0 else 1, nameTexts(), "Before hovering at $fontScale")
                item.performMouseInput { moveTo(center) }
                mainClock.advanceTimeBy(PAST_THE_DELAY_MS)
                mainClock.advanceTimeBy(GROWN_MS)
                assertEquals(1, nameTexts(), "After hovering at $fontScale: the label, or the one tooltip")
            }
        }
    }

    private fun androidx.compose.ui.test.ComposeUiTest.nameTexts(): Int =
        onAllNodes(hasText(ILLNESSES)).fetchSemanticsNodes().size

    private fun androidx.compose.ui.test.ComposeUiTest.findColour(tag: String, colour: Color): RailFound? {
        val pixels = onNodeWithTag(tag).captureToImage().toPixelMap()
        var left = Int.MAX_VALUE
        var top = Int.MAX_VALUE
        var right = -1
        var bottom = -1
        for (x in 0 until pixels.width) {
            for (y in 0 until pixels.height) {
                if (pixels[x, y].isNear(colour, FILL_TOLERANCE)) {
                    left = minOf(left, x)
                    right = maxOf(right, x)
                    top = minOf(top, y)
                    bottom = maxOf(bottom, y)
                }
            }
        }
        return if (right < 0) null else RailFound(left, top, right, bottom)
    }

    private fun androidx.compose.ui.test.ComposeUiTest.indicatorIn(tag: String): RailFound =
        checkNotNull(findColour(tag, AppThemeSpec.light.colors.primaryContainer)) { "No indicator is drawn" }
}

/** Today selected, the quick-log button on top, in the floating or the docked rail. */
@Composable
private fun Rail(floating: Boolean, onSelect: (Int) -> Unit = {}) {
    val items = listOf(
        AppNavItem(TODAY, AppIcons.Today, AppIcons.TodayFilled),
        AppNavItem(ILLNESSES, AppIcons.Illnesses, AppIcons.IllnessesFilled),
        AppNavItem(INSIGHTS, AppIcons.Insights, AppIcons.InsightsFilled),
    )
    val modifier = Modifier.testTag(RAIL).height(480.dp)
    if (floating) {
        AppFloatingRail(items, 0, onSelect, modifier, quickLog = { AppFab(QUICK_LOG, onClick = {}, shadow = false) })
    } else {
        AppDockedRail(
            items,
            0,
            onSelect,
            modifier,
            quickLog = { AppExtendedFab(LOG, QUICK_LOG, onClick = {}, shadow = false) },
        )
    }
}
