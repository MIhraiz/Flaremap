package com.raddware.flaremap.core.designsystem

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val LABEL = "2 of 3"
private const val SPOKEN = "Step 2 of 3"

/** A11Y-03 and A11Y-04 for the onboarding progress (`DESIGN_SYSTEM.md` section 11). */
class OnboardingProgressTest {
    @Test
    fun itIsReadOnceAsTheSpokenLabel() = runComposeUiTest {
        setContent { Themed { AppOnboardingProgress(1, 3, LABEL, SPOKEN) } }

        onNodeWithContentDescription(SPOKEN).assertExists()
        assertEquals(0, onAllNodesWithText(LABEL).fetchSemanticsNodes().size, "The visible label is not read too")
    }

    @Test
    fun theCurrentStepIsA24By8PrimaryBarAndTheOthers8dpDots() = runComposeUiTest {
        setContent { Themed { AppOnboardingProgress(1, 3, LABEL, SPOKEN) } }

        val marks = marks()
        assertEquals(3, marks.size)
        assertEquals(listOf(8.dp to 8.dp, 24.dp to 8.dp, 8.dp to 8.dp), marks.map(::sizeOf))
        assertTrue(centreOf(marks[1]).isNear(LightColors.primary, FILL_TOLERANCE), "Current bar")
        assertTrue(centreOf(marks[0]).isNear(LightColors.outlineVariant, FILL_TOLERANCE), "Other dot")
        assertTrue(centreOf(marks[2]).isNear(LightColors.outlineVariant, FILL_TOLERANCE), "Other dot")
    }

    @Test
    fun theLabelFollowsTheMarks() = runComposeUiTest {
        var direction by mutableStateOf(LayoutDirection.Ltr)
        setContent { Themed(language = direction.language) { AppOnboardingProgress(0, 3, LABEL, SPOKEN) } }

        for (way in LayoutDirection.entries) {
            direction = way
            waitForIdle()
            val bar = marks()[0].getUnclippedBoundsInRoot()
            val last = marks()[2].getUnclippedBoundsInRoot()
            val label = onNodeWithTag(PROGRESS_LABEL_TAG, useUnmergedTree = true).getUnclippedBoundsInRoot()
            assertEquals(way == LayoutDirection.Ltr, bar.left < last.left, "$way: the first step at the start")
            assertEquals(way == LayoutDirection.Ltr, last.left < label.left, "$way: the label after the marks")
        }
    }

    @Test
    fun aStepOutsideTheRangeIsKeptInside() = runComposeUiTest {
        var step by mutableIntStateOf(5)
        var count by mutableIntStateOf(3)
        setContent { Themed { AppOnboardingProgress(step, count, LABEL, SPOKEN) } }

        assertEquals(listOf(8.dp, 8.dp, 24.dp), marks().map { sizeOf(it).first }, "Past the end: the last")
        step = -1
        waitForIdle()
        assertEquals(listOf(24.dp, 8.dp, 8.dp), marks().map { sizeOf(it).first }, "Before the start: the first")
        count = 0
        waitForIdle()
        assertEquals(listOf(24.dp), marks().map { sizeOf(it).first }, "No steps: one")
    }

    @Test
    fun theLabelGrowsWithItsText() = runComposeUiTest {
        var scale by mutableFloatStateOf(1f)
        setContent { Themed(fontScale = scale) { AppOnboardingProgress(0, 3, LABEL, SPOKEN) } }
        val normal = heightOf(onNodeWithContentDescription(SPOKEN))

        scale = 2f
        waitForIdle()

        assertTrue(heightOf(onNodeWithContentDescription(SPOKEN)) > normal, "Not taller at 200%")
    }

    private fun ComposeUiTest.marks(): List<SemanticsNodeInteraction> {
        val all = onAllNodesWithTag(PROGRESS_MARK_TAG, useUnmergedTree = true)
        return List(all.fetchSemanticsNodes().size) { all[it] }
    }

    private fun sizeOf(node: SemanticsNodeInteraction): Pair<Dp, Dp> =
        node.getUnclippedBoundsInRoot().let { (it.right - it.left) to (it.bottom - it.top) }

    private fun heightOf(node: SemanticsNodeInteraction): Dp =
        node.getUnclippedBoundsInRoot().let { it.bottom - it.top }

    private fun centreOf(node: SemanticsNodeInteraction): Color {
        val pixels = node.captureToImage().toPixelMap()
        return pixels[pixels.width / 2, pixels.height / 2].compositeOver(Color.White)
    }
}
