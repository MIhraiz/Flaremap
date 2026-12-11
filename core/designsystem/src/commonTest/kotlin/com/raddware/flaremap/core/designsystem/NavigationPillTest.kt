package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.raddware.flaremap.core.localization.AppLanguage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val PILL = "pill"
private const val TODAY = "Today"
private const val ILLNESSES = "Illnesses"
private const val INSIGHTS = "Insights"
private const val QUICK_LOG = "Quick log"
private const val LOG = "Log"
private const val ILLNESSES_TIP = "Illnesses and the shortcut"

/** Hover shorter than this shows no tooltip; the delay is 500 ms (`DESIGN_SYSTEM.md` section 6.1). */
private const val PAST_THE_DELAY_MS = 700L

/** Long enough for Material's tooltip to finish growing in. */
private const val GROWN_MS = 1000L

/** Where a colour is found in a picture: its box, in pixels. */
private class Found(val left: Int, val top: Int, val right: Int, val bottom: Int) {
    val height get() = bottom - top + 1
}

/**
 * The navigation pill, the quick-log button and the extended one (`DESIGN_SYSTEM.md` sections 6, 6.1 and 9.1; design
 * review 03-a5, 03-b2): UI-17, A11Y-01, A11Y-03, UI-05 and UI-15.
 */
class NavigationPillTest {
    @Test
    fun theDefaultPillIs64HighWithItemsOfAtLeast48AndAIndicator40High() = runComposeUiTest {
        setContent { Themed { Pill(Modifier.testTag(PILL)) } }
        val pill = boundsOf(PILL)
        val today = rel(pill, onNodeWithText(TODAY).getBoundsInRoot())
        val illnesses = rel(pill, onNodeWithContentDescription(ILLNESSES).getBoundsInRoot())

        assertEquals(64.dp, pill.height, "The pill's height")
        assertEquals(8.dp, today.left, "The first item is 8dp in")
        assertTrue(today.height >= 48.dp, "The target is at least 48 high (A11Y-01)")
        assertTrue(illnesses.width >= 48.dp && illnesses.height >= 48.dp, "Every target is at least 48")
        assertTrue(illnesses.left >= today.right, "The items follow each other")
        val indicator = indicatorIn(PILL)
        assertEquals(40f, indicator.height / density.density, 1f, "Material's indicator is 40 high")
    }

    @Test
    fun theSelectedItemShowsItsLabelAndFilledIconTheOthersAreIconOnly() = runComposeUiTest {
        setContent { Themed { Pill(Modifier.testTag(PILL)) } }

        onNodeWithText(TODAY).assertExists()
        onNodeWithText(ILLNESSES).assertDoesNotExist()
        onNodeWithText(INSIGHTS).assertDoesNotExist()
        // The selected item is wider than 48: its icon, a gap and its label, with side padding.
        assertTrue(onNodeWithText(TODAY).getBoundsInRoot().width > 48.dp, "The label is inside the pill")
    }

    @Test
    fun everyItemIsATabNamedByItsLabelWithItsSelectedState() = runComposeUiTest {
        setContent { Themed { Pill(Modifier.testTag(PILL)) } }
        val tab = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)

        for ((name, selected) in mapOf(TODAY to true, ILLNESSES to false, INSIGHTS to false)) {
            val node = if (selected) onNodeWithText(name) else onNodeWithContentDescription(name)
            node.assert(tab).assert(SemanticsMatcher.expectValue(SemanticsProperties.Selected, selected))
        }
    }

    @Test
    fun aTapSelectsTheItem() = runComposeUiTest {
        val selected = mutableListOf<Int>()
        setContent { Themed { Pill(onSelect = { selected += it }) } }

        onNodeWithContentDescription(INSIGHTS).performClick()
        onNodeWithText(TODAY).performClick()

        assertEquals(listOf(2, 0), selected)
    }

    @Test
    fun theSelectedItemIsPrimaryContainerOnTheSurfaceContainerHighestPill() = runComposeUiTest {
        setContent { Themed { Pill(Modifier.testTag(PILL)) } }
        val colors = AppThemeSpec.light.colors
        val pixels = onNodeWithTag(PILL).captureToImage().toPixelMap()
        val scale = pixels.width / onNodeWithTag(PILL).getBoundsInRoot().width.value
        val today = onNodeWithText(TODAY).getBoundsInRoot()

        // Over the pill, above the items: 2dp down, in the middle.
        val fill = pixels[pixels.width / 2, (scale * 2).toInt()]
        assertTrue(fill.isNear(colors.surfaceContainerHighest, FILL_TOLERANCE), "The pill's fill: $fill")
        // Inside the selected item, near its end, away from the icon and the label.
        val itemFill = pixels[((today.right.value - 10f) * scale).toInt(), (pixels.height / 2)]
        assertTrue(itemFill.isNear(colors.primaryContainer, FILL_TOLERANCE), "The selected item's fill: $itemFill")
    }

    @Test
    fun atTwiceTheFontSizeItFallsBackToIconsOnlyWithTheSelectedItemStillInItsPill() = runComposeUiTest {
        setContent { Themed(fontScale = 2f) { Pill(Modifier.testTag(PILL)) } }
        val pill = boundsOf(PILL)

        onNodeWithText(TODAY).assertDoesNotExist()
        for (name in listOf(TODAY, ILLNESSES, INSIGHTS)) {
            val item = rel(pill, onNodeWithContentDescription(name).getBoundsInRoot())
            assertTrue(item.width >= 48.dp && item.height >= 48.dp, "$name is a target of at least 48 and still named")
        }
        onNodeWithContentDescription(TODAY)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Selected, true))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab))
        assertTrue(findColour(PILL, AppThemeSpec.light.colors.primaryContainer) != null, "Its indicator is drawn")
    }

    @Test
    fun rightToLeftTheOrderReversesAndTheQuickLogButtonIsOnTheLeft() = runComposeUiTest {
        setContent { Themed(language = AppLanguage.Arabic) { Pill(Modifier.testTag(PILL), withFab = true) } }
        val fab = onNodeWithContentDescription(QUICK_LOG).getBoundsInRoot()
        val today = onNodeWithText(TODAY).getBoundsInRoot()
        val insights = onNodeWithContentDescription(INSIGHTS).getBoundsInRoot()

        assertTrue(insights.right < today.left, "Insights, the last, is to the left of Today")
        assertTrue(fab.right < insights.left, "The quick-log button is to the left of the pill")
    }

    @Test
    fun theQuickLogButtonIs64SquareAnd8DpAfterThePill() = runComposeUiTest {
        setContent { Themed { Pill(Modifier.testTag(PILL), withFab = true) } }
        val fab = onNodeWithContentDescription(QUICK_LOG).getBoundsInRoot()
        val insights = onNodeWithContentDescription(INSIGHTS).getBoundsInRoot()

        assertEquals(64.dp, fab.width, "64 wide")
        assertEquals(64.dp, fab.height, "64 high")
        // 8dp in the pill after the last item, then 8dp to the button.
        assertEquals(insights.right + 8.dp + 8.dp, fab.left, "8dp after the pill")
        assertEquals((boundsOf(PILL).top + boundsOf(PILL).bottom) / 2, (fab.top + fab.bottom) / 2, "Centred with it")
    }

    @Test
    fun theQuickLogButtonIsPrimaryAndRounded20() = runComposeUiTest {
        setContent { Themed { AppFab(QUICK_LOG, onClick = {}, modifier = Modifier.testTag(PILL)) } }
        val colors = AppThemeSpec.light.colors
        val pixels = onNodeWithTag(PILL).captureToImage().toPixelMap()

        assertTrue(pixels[pixels.width / 2, 3].isNear(colors.primary, FILL_TOLERANCE), "Fill")
        assertFalse(pixels[0, 0].isNear(colors.primary, FILL_TOLERANCE), "The corner is rounded")
        val scale = pixels.width / 64f
        // 1.5dp down, a 20dp corner's fill starts about 20 - sqrt(20^2 - 18.5^2) = 12.4dp in (a 16dp one about 9.2).
        val row = (scale * 1.5f).toInt()
        val start = (0 until pixels.width).first { pixels[it, row].isNear(colors.primary, FILL_TOLERANCE) } / scale
        assertEquals(12.4f, start, 1.2f, "The corner is `largeIncreased`, 20dp")
    }

    @Test
    fun theExtendedButtonIs56HighWithItsTextAndASpokenLabelThatIsLonger() = runComposeUiTest {
        setContent { Themed { AppExtendedFab(LOG, QUICK_LOG, onClick = {}) } }

        val button = onNodeWithContentDescription(QUICK_LOG).getBoundsInRoot()
        assertEquals(56.dp, button.height, "56 high")
        onNodeWithText(LOG, useUnmergedTree = true).assertExists()
    }

    @Test
    fun theExtendedButtonCornerIs20AtDefaultAnd12AtCompact() = runComposeUiTest {
        for ((appDensity, corner) in mapOf(AppDensity.Default to 20f, AppDensity.Compact to 12f)) {
            setContent {
                Themed(appDensity = appDensity) { AppExtendedFab(LOG, QUICK_LOG, onClick = {}, Modifier.testTag(PILL)) }
            }
            val primary = AppThemeSpec.light.colors.primary
            val pixels = onNodeWithTag(PILL).captureToImage().toPixelMap()
            val scale = density.density
            val row = (scale * 1.5f).toInt()
            val start = (0 until pixels.width).first { pixels[it, row].isNear(primary, FILL_TOLERANCE) } / scale
            // 1.5dp down, a corner of r starts r - sqrt(r^2 - (r - 1.5)^2) in.
            val expected = corner - kotlin.math.sqrt(corner * corner - (corner - 1.5f) * (corner - 1.5f))
            assertEquals(expected, start, 1.2f, "The corner at $appDensity")
        }
    }

    @Test
    fun atCompactTheTargetsAreAtLeast40TheIndicatorIs36AndThePillStays64High() = runComposeUiTest {
        setContent { Themed(appDensity = AppDensity.Compact) { Pill(Modifier.testTag(PILL)) } }
        val pill = boundsOf(PILL)
        val today = rel(pill, onNodeWithText(TODAY).getBoundsInRoot())
        val illnesses = rel(pill, onNodeWithContentDescription(ILLNESSES).getBoundsInRoot())

        // Material's toolbar keeps its 64dp minimum at Compact too (owner, 2026-12-07: "64dp on desktop too").
        assertEquals(64.dp, pill.height, "The pill's height")
        assertEquals(4.dp, today.left, "The first item is 4dp in")
        assertTrue(today.height >= 40.dp && illnesses.height >= 40.dp, "Every target is at least 40 high (A11Y-01)")
        assertEquals(36f, indicatorIn(PILL).height / density.density, 1f, "Material's indicator is 36 high")
    }

    @Test
    fun atCompactTheButtonsAreSmallerAndTheExtendedOneIs40High() = runComposeUiTest {
        setContent {
            Themed(appDensity = AppDensity.Compact) {
                Row {
                    AppFab(QUICK_LOG, onClick = {})
                    AppExtendedFab(LOG, LOG + "!", onClick = {})
                }
            }
        }
        val fab = onNodeWithContentDescription(QUICK_LOG).getBoundsInRoot()
        val extended = onNodeWithContentDescription(LOG + "!").getBoundsInRoot()

        assertEquals(DpRect(fab.left, fab.top, fab.left + 48.dp, fab.top + 48.dp), fab, "48 square")
        assertEquals(40.dp, extended.height, "The extended button is 40 high")
    }

    @OptIn(ExperimentalTestApi::class, ExperimentalComposeUiApi::class)
    @Test
    fun atCompactAnItemsTooltipShowsAfterHoverAndAtDefaultThereIsNone() {
        for (appDensity in AppDensity.entries) {
            runComposeUiTest {
                setContent { Themed(appDensity = appDensity) { Pill(Modifier.testTag(PILL)) } }
                mainClock.autoAdvance = false

                onNodeWithContentDescription(ILLNESSES).performMouseInput { moveTo(center) }
                mainClock.advanceTimeBy(PAST_THE_DELAY_MS)
                mainClock.advanceTimeBy(GROWN_MS)

                val shown = onAllNodesWithTextExists(ILLNESSES_TIP)
                assertEquals(appDensity == AppDensity.Compact, shown, "Tooltip at $appDensity")
            }
        }
    }

    private fun ComposeUiTest.onAllNodesWithTextExists(text: String): Boolean =
        onAllNodes(androidx.compose.ui.test.hasText(text)).fetchSemanticsNodes().isNotEmpty()

    private fun ComposeUiTest.findColour(tag: String, colour: Color): Found? {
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
        return if (right < 0) null else Found(left, top, right, bottom)
    }

    private fun ComposeUiTest.indicatorIn(tag: String): Found =
        checkNotNull(findColour(tag, AppThemeSpec.light.colors.primaryContainer)) { "No indicator is drawn" }

    private fun ComposeUiTest.boundsOf(tag: String): DpRect =
        onNodeWithTag(tag, useUnmergedTree = true).getBoundsInRoot()

    /** [part] relative to [outer]'s top-left corner. */
    private fun rel(outer: DpRect, part: DpRect): DpRect =
        DpRect(part.left - outer.left, part.top - outer.top, part.right - outer.left, part.bottom - outer.top)

    private val DpRect.height get() = bottom - top
    private val DpRect.width get() = right - left
}

/** Today selected, Illnesses and Insights, with the quick-log button when [withFab]. */
@Composable
private fun Pill(modifier: Modifier = Modifier, withFab: Boolean = false, onSelect: (Int) -> Unit = {}) {
    AppNavigationPill(
        items = listOf(
            AppNavItem(TODAY, AppIcons.Today, AppIcons.TodayFilled),
            AppNavItem(ILLNESSES, AppIcons.Illnesses, AppIcons.IllnessesFilled, tooltip = ILLNESSES_TIP),
            AppNavItem(INSIGHTS, AppIcons.Insights, AppIcons.InsightsFilled),
        ),
        selectedIndex = 0,
        onSelect = onSelect,
        modifier = modifier,
        quickLog = if (withFab) {
            { AppFab(QUICK_LOG, onClick = {}) }
        } else {
            null
        },
    )
}
