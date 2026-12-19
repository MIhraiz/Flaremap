package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val BAR = "bar"
private const val HOST = "host"
private const val ICON = "icon"
private const val TITLE = "Sample items"
private const val BACK = "Back"
private const val START = "Start"
private const val ACTION = "action"

/** Hover shorter than this shows no tooltip (`DESIGN_SYSTEM.md` section 6.1: after 500 ms). */
private const val BEFORE_THE_DELAY_MS = 400L

/** Enough more hover to pass 500 ms. */
private const val PAST_THE_DELAY_MS = 200L

/** Long enough for Material's tooltip to finish growing in. */
private const val GROWN_MS = 1000L

/** The icon button, its tooltip and the top bar at Compact density (section 6.1; proof slice `HANDOFF-21.md` 3.2). */
class CompactTopBarTest {
    @Test
    fun theIconButtonIsA36dpButtonInA40dpTargetThatClicks() = runComposeUiTest {
        var clicks = 0
        setContent {
            Themed(appDensity = AppDensity.Compact) {
                AppIconButton(AppIcons.Back, BACK, onClick = { clicks++ }, modifier = Modifier.testTag(HOST))
            }
        }

        val target = onNodeWithTag(HOST).getBoundsInRoot()
        assertEquals(40.dp, target.width)
        assertEquals(40.dp, target.height)
        val button = onNodeWithContentDescription(BACK)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .getBoundsInRoot()
        assertEquals(36.dp, button.width)
        assertEquals(36.dp, button.height)
        assertEquals(2.dp, button.left - target.left, "centred in its target")
        onNodeWithContentDescription(BACK).performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun iconsAreOneStepSmallerAtCompact() = runComposeUiTest {
        val sizes = mapOf(AppIconSize.Small to 16.dp, AppIconSize.Default to 20.dp, AppIconSize.Large to 40.dp)
        setContent {
            Themed(appDensity = AppDensity.Compact) {
                for (size in sizes.keys) {
                    AppIcon(AppIcons.Back, null, Modifier.testTag("$ICON$size"), size = size)
                }
            }
        }

        for ((size, dp) in sizes) {
            assertEquals(dp, onNodeWithTag("$ICON$size").getBoundsInRoot().width, "$size")
        }
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun theTooltipShowsAfter500msOfHoverAsA24dpBubble4dpFromTheButton() = runComposeUiTest {
        setContent {
            Themed(appDensity = AppDensity.Compact) {
                // Away from the window's start, so Material can centre the tooltip.
                Box(Modifier.padding(start = 40.dp)) { AppIconButton(AppIcons.Back, BACK, onClick = {}) }
            }
        }
        mainClock.autoAdvance = false

        onNodeWithContentDescription(BACK).performMouseInput { moveTo(center) }
        mainClock.advanceTimeBy(BEFORE_THE_DELAY_MS)
        onNodeWithText(BACK).assertDoesNotExist()
        mainClock.advanceTimeBy(PAST_THE_DELAY_MS)
        onNodeWithText(BACK).assertExists()
        mainClock.advanceTimeBy(GROWN_MS)

        val button = onNodeWithContentDescription(BACK).fetchSemanticsNode().boundsInWindow
        val bubble = tooltipBubble().boundsInWindow
        with(density) {
            assertEquals(24.dp, bubble.height.toDp(), "24 high")
            // Material puts it above when there is room, else below; this button is at the window's top.
            assertEquals(4.dp, (bubble.top - button.bottom).toDp(), "4 under the button")
        }
        assertTrue(abs(bubble.center.x - button.center.x) <= 1f, "centred on the button")
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun aPointerThatLeavesBefore500msShowsNoTooltip() = runComposeUiTest {
        setContent { Themed(appDensity = AppDensity.Compact) { AppIconButton(AppIcons.Back, BACK, onClick = {}) } }
        mainClock.autoAdvance = false

        onNodeWithContentDescription(BACK).performMouseInput { moveTo(center) }
        mainClock.advanceTimeBy(BEFORE_THE_DELAY_MS)
        onNodeWithContentDescription(BACK).performMouseInput { exit() }
        mainClock.advanceTimeBy(GROWN_MS)
        onNodeWithText(BACK).assertDoesNotExist()
    }

    @Test
    fun keyboardFocusShowsTheTooltipAtOnce() = runComposeUiTest {
        setContent { Themed(appDensity = AppDensity.Compact) { AppIconButton(AppIcons.Back, BACK, onClick = {}) } }
        mainClock.autoAdvance = false

        onNodeWithContentDescription(BACK).requestFocus()
        mainClock.advanceTimeByFrame()
        mainClock.advanceTimeByFrame()
        onNodeWithText(BACK).assertExists()
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun atDefaultDensityThereIsNoTooltipAndNoLongClickAction() = runComposeUiTest {
        setContent { Themed { AppIconButton(AppIcons.Back, BACK, onClick = {}) } }

        onNodeWithContentDescription(BACK).performMouseInput { moveTo(center) }
        mainClock.advanceTimeBy(BEFORE_THE_DELAY_MS + PAST_THE_DELAY_MS)
        onNodeWithText(BACK).assertDoesNotExist()
        val longClicks = onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.OnLongClick), useUnmergedTree = true)
        assertEquals(0, longClicks.fetchSemanticsNodes().size)
    }

    @Test
    fun aTitleOnlyBarIs48dpHigh() = runComposeUiTest {
        setContent {
            Themed(appDensity = AppDensity.Compact) { AppTopBar(title = TITLE, modifier = Modifier.testTag(BAR)) }
        }

        assertEquals(48.dp, onNodeWithTag(BAR).getBoundsInRoot().height)
    }

    @Test
    fun withBackTheCircleStarts8dpInAndTheTitle6dpAfterItInBothDirections() {
        for (direction in LayoutDirection.entries) {
            runComposeUiTest {
                setContent {
                    Themed(language = direction.language, appDensity = AppDensity.Compact) {
                        AppTopBar(title = TITLE, modifier = Modifier.testTag(BAR), back = AppTopBarBack(BACK) {})
                    }
                }
                val bar = onNodeWithTag(BAR).getBoundsInRoot()
                val back = onNodeWithContentDescription(BACK).getBoundsInRoot()
                val title = onNodeWithText(TITLE).getBoundsInRoot()

                assertEquals(8.dp, fromStart(bar, back, direction), "$direction: Back's circle")
                assertEquals(6.dp, back.top - bar.top, "$direction: Back's circle centred in the 48dp bar")
                assertEquals(8.dp + 36.dp + 6.dp, fromStart(bar, title, direction), "$direction: the title's start")
            }
        }
    }

    @Test
    fun aStartButtonStandsWhereBackDoesAndTheTitle6dpAfterItInBothDirections() {
        for (direction in LayoutDirection.entries) {
            runComposeUiTest {
                setContent {
                    Themed(language = direction.language, appDensity = AppDensity.Compact) {
                        AppTopBar(
                            title = TITLE,
                            modifier = Modifier.testTag(BAR),
                            start = { AppIconButton(AppIcons.Settings, START, onClick = {}) },
                        )
                    }
                }
                val bar = onNodeWithTag(BAR).getBoundsInRoot()
                val start = onNodeWithContentDescription(START).getBoundsInRoot()
                val title = onNodeWithText(TITLE).getBoundsInRoot()

                assertEquals(8.dp, fromStart(bar, start, direction), "$direction: the button's circle")
                assertEquals(8.dp + 36.dp + 6.dp, fromStart(bar, title, direction), "$direction: the title's start")
            }
        }
    }

    @Test
    fun theTitleAloneStartsAtMaterialsInsetOf16dpInBothDirections() {
        for (direction in LayoutDirection.entries) {
            runComposeUiTest {
                setContent {
                    Themed(language = direction.language, appDensity = AppDensity.Compact) {
                        AppTopBar(title = TITLE, modifier = Modifier.testTag(BAR))
                    }
                }
                val bar = onNodeWithTag(BAR).getBoundsInRoot()

                assertEquals(16.dp, fromStart(bar, onNodeWithText(TITLE).getBoundsInRoot(), direction), "$direction")
            }
        }
    }

    @Test
    fun theLastActionEnds12dpFromTheEndInBothDirections() {
        for (direction in LayoutDirection.entries) {
            runComposeUiTest {
                setContent {
                    Themed(language = direction.language, appDensity = AppDensity.Compact) {
                        AppTopBar(title = TITLE, modifier = Modifier.testTag(BAR)) {
                            Box(Modifier.size(64.dp, 36.dp).testTag(ACTION))
                        }
                    }
                }
                val bar = onNodeWithTag(BAR).getBoundsInRoot()

                assertEquals(12.dp, fromEnd(bar, onNodeWithTag(ACTION).getBoundsInRoot(), direction), "$direction")
            }
        }
    }

    /** The tooltip's bubble: Material's surface around its text, which marks itself a container. */
    private fun ComposeUiTest.tooltipBubble(): SemanticsNode {
        val text = onNodeWithText(BACK).fetchSemanticsNode()
        return generateSequence(text) { it.parent }.first { node -> node.config.any { it.key.name == "IsContainer" } }
    }
}
