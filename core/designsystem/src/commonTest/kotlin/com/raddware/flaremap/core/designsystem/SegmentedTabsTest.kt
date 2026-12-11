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
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private val Labels = listOf("Day", "Week", "Month")
private val IsRadio = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton)
private val NARROW = 240.dp
private const val ROW = "tabs"
private const val FEW_FRAMES = 3

/** A11Y-01, A11Y-03, A11Y-04, A11Y-05, UI-05 and UI-15 for the segmented tabs (`DESIGN_SYSTEM.md` section 11). */
class SegmentedTabsTest {
    @Test
    fun eachSegmentIsARadioButtonAndChoosingOneReportsItsIndex() = runComposeUiTest {
        var selected by mutableIntStateOf(0)
        setContent { Themed { AppSegmentedTabs(Labels, selected, onSelect = { selected = it }) } }

        segment("Day").assertIsSelected()
        segment("Month").assertIsNotSelected().performClick()
        waitForIdle()

        assertEquals(2, selected)
        segment("Month").assertIsSelected()
        segment("Day").assertIsNotSelected()
    }

    @Test
    fun onlyTheSelectedSegmentHasThe18dpCheckOnPrimaryContainer() = runComposeUiTest {
        setContent { Themed { AppSegmentedTabs(Labels, selectedIndex = 1, onSelect = {}) } }

        val week = segment("Week").getUnclippedBoundsInRoot()
        val checks = onAllNodesWithTag(SEGMENT_CHECK_TAG, useUnmergedTree = true).fetchSemanticsNodes()
        assertTrue(checks.isNotEmpty(), "The selected segment has a check")
        for (check in checks) {
            val bounds = check.boundsInRoot
            assertEquals(18f * density.density, bounds.width, 0.5f, "18dp")
            assertTrue(bounds.left >= week.left.value * density.density - 1, "Only in the selected segment: $bounds")
            assertTrue(bounds.right <= week.right.value * density.density + 1, "Only in the selected segment: $bounds")
        }
        assertTrue(fillOf("Week").isNear(LightColors.primaryContainer, FILL_TOLERANCE), "Selected fill")
        assertTrue(!fillOf("Day").isNear(LightColors.primaryContainer, FILL_TOLERANCE), "Unselected has no fill")
    }

    @Test
    fun theOuterBorderIsA1dpOutline() = runComposeUiTest {
        setContent { Themed { AppSegmentedTabs(Labels, selectedIndex = 0, onSelect = {}) } }

        val pixels = segment("Week").captureToImage().toPixelMap()
        assertTrue(pixels[pixels.width / 2, 0].isNear(LightColors.outline, EDGE_TOLERANCE), "Top edge")
    }

    @Test
    fun segmentsAre48HighAtDefaultAnd32AtCompactInATargetOfTheThemesMinimum() = runComposeUiTest {
        var density by mutableStateOf(AppDensity.Default)
        setContent {
            Themed(appDensity = density) {
                AppSegmentedTabs(Labels, selectedIndex = 0, onSelect = {}, modifier = Modifier.testTag(ROW))
            }
        }

        val sizes = listOf(AppDensity.Default to (48.dp to 48.dp), AppDensity.Compact to (40.dp to 32.dp))
        for ((profile, size) in sizes) {
            val (target, height) = size
            density = profile
            waitForIdle()
            assertEquals(target, heightOf(onNodeWithTag(ROW)), "$profile target")
            for (label in Labels) assertEquals(height, heightOf(segment(label)), "$profile $label")
        }
    }

    @Test
    fun atCompactATouchInTheTargetAboveASegmentReachesIt() = runComposeUiTest {
        var chosen = -1
        setContent {
            Themed(appDensity = AppDensity.Compact) {
                AppSegmentedTabs(Labels, selectedIndex = 0, onSelect = { chosen = it }, Modifier.testTag(ROW))
            }
        }

        // 1dp inside the row's top edge, above the last segment.
        onNodeWithTag(ROW).performTouchInput { click(Offset(width * 5f / 6f, 1.dp.toPx())) }
        waitForIdle()

        assertEquals(2, chosen)
    }

    @Test
    fun segmentsShareTheWidthEqually() = runComposeUiTest {
        setContent {
            Themed { Box(Modifier.width(NARROW)) { AppSegmentedTabs(Labels, 0, onSelect = {}) } }
        }

        val widths = Labels.map { segment(it).getUnclippedBoundsInRoot().let { b -> b.right - b.left } }
        assertTrue(widths.all { (it - widths[0]).value in -1f..1f }, "$widths")
    }

    @Test
    fun theSegmentsGrowWithTheirText() = runComposeUiTest {
        var scale by mutableFloatStateOf(1f)
        val long = listOf(LONG_LABEL, "Week")
        setContent {
            Themed(fontScale = scale) { Box(Modifier.width(NARROW)) { AppSegmentedTabs(long, 0, onSelect = {}) } }
        }
        val normal = heightOf(segment(LONG_LABEL))

        scale = 2f
        waitForIdle()

        assertTrue(heightOf(segment(LONG_LABEL)) > normal, "Not taller at 200%")
    }

    @Test
    fun rightToLeftTheFirstSegmentIsOnTheRight() = runComposeUiTest {
        var direction by mutableStateOf(LayoutDirection.Ltr)
        setContent { Themed(language = direction.language) { AppSegmentedTabs(Labels, 0, onSelect = {}) } }

        for (way in LayoutDirection.entries) {
            direction = way
            waitForIdle()
            val first = segment("Day").getUnclippedBoundsInRoot()
            val last = segment("Month").getUnclippedBoundsInRoot()
            assertEquals(way == LayoutDirection.Ltr, first.left < last.left, "$way")
        }
    }

    @Test
    fun withReducedMotionTheLabelIsInPlaceAtOnceAndWithFullMotionItIsStillMoving() = runComposeUiTest {
        var reduced by mutableStateOf(false)
        var selected by mutableIntStateOf(0)
        // The setting changes while the row is shown, as it does when the user changes it.
        setContent { Themed(reducedMotion = reduced) { AppSegmentedTabs(Labels, selected, onSelect = {}) } }

        val moving = mutableMapOf<Boolean, Boolean>()
        for (motionReduced in listOf(false, true)) {
            reduced = motionReduced
            selected = 1
            waitForIdle()
            val settled = labelLeft("Week")
            selected = 0
            waitForIdle()
            mainClock.autoAdvance = false
            selected = 1
            repeat(FEW_FRAMES) { mainClock.advanceTimeByFrame() }
            moving[motionReduced] = labelLeft("Week") != settled
            mainClock.autoAdvance = true
            waitForIdle()
        }

        assertTrue(moving.getValue(false), "With full motion the label is still moving aside for the check")
        assertFalse(moving.getValue(true), "With reduced motion it is in place within $FEW_FRAMES frames")
    }

    @Test
    fun disabledSegmentsCannotBeChosen() = runComposeUiTest {
        var chosen = -1
        setContent { Themed { AppSegmentedTabs(Labels, 0, onSelect = { chosen = it }, enabled = false) } }

        segment("Month").assertIsNotEnabled().performClick()
        waitForIdle()

        assertEquals(-1, chosen)
    }

    private fun ComposeUiTest.labelLeft(label: String): Dp =
        onNodeWithText(label, useUnmergedTree = true).getUnclippedBoundsInRoot().left

    private fun ComposeUiTest.segment(label: String) = onNode(IsRadio and hasText(label))

    private fun heightOf(node: SemanticsNodeInteraction): Dp =
        node.getUnclippedBoundsInRoot().let { it.bottom - it.top }

    /** The segment's fill at its middle, a sixth of its height down: inside the border, above its text and check. */
    private fun ComposeUiTest.fillOf(label: String) = segment(label).captureToImage().toPixelMap().let {
        it[it.width / 2, it.height / 6]
    }
}
