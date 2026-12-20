package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val LABEL = "2 of 6"
private const val SPOKEN = "Step 2 of 6"
private const val BACK = "Back"
private const val PROGRESS = "progress"

// Six marks of 46dp and five gaps of 8dp: whole marks, so their widths are equal to the pixel.
private val Width = 316.dp
private val SECOND_OF_SIX = AppOnboardingStep(1, 6, LABEL, SPOKEN)

/** A11Y-01, A11Y-03, A11Y-04 and UI-05 for the onboarding progress (`DESIGN_SYSTEM.md` section 11; S916 to S919). */
class OnboardingProgressTest {
    @Test
    fun theCountIsReadOnceAsItsSpokenLabelAfterBack() = runComposeUiTest {
        setContent { Themed { AppOnboardingProgress(SECOND_OF_SIX, AppOnboardingBack(BACK) {}) } }

        assertEquals(1, onAllNodesWithContentDescription(SPOKEN).fetchSemanticsNodes().size)
        assertEquals(0, onAllNodesWithText(LABEL).fetchSemanticsNodes().size, "The visible count is not read too")
        onNodeWithContentDescription(BACK).assertExists()
    }

    @Test
    fun theMarksShareTheWholeWidthAndTheFinishedOnesAreColouredToo() = runComposeUiTest {
        setContent {
            Themed {
                AppOnboardingProgress(
                    step = SECOND_OF_SIX,
                    back = AppOnboardingBack(BACK) {},
                    modifier = Modifier.width(Width).testTag(PROGRESS),
                )
            }
        }

        val marks = marks()
        assertEquals(6, marks.size)
        val widths = marks.map { sizeOf(it).first }
        assertTrue(widths.all { (it - widths[0]).value in -0.5f..0.5f }, "equal widths: $widths")
        assertTrue(marks.all { sizeOf(it).second == 8.dp }, "8dp high")
        val first = marks.first().getUnclippedBoundsInRoot()
        val last = marks.last().getUnclippedBoundsInRoot()
        assertEquals(0.dp, first.left, "from the start edge")
        assertEquals(Width, last.right, "to the end edge")
        assertEquals(8.dp, marks[1].getUnclippedBoundsInRoot().left - first.right, "8dp apart")
        val fills = marks.map(::centreOf)
        assertTrue(fills.take(2).all { it.isNear(LightColors.primary, FILL_TOLERANCE) }, "finished and current")
        assertTrue(fills.drop(2).all { it.isNear(LightColors.outlineVariant, FILL_TOLERANCE) }, "to come")
    }

    @Test
    fun backIsAtTheStartWithItsIconOnTheEdgeAndTheCountAtTheEnd() = runComposeUiTest {
        var direction by mutableStateOf(LayoutDirection.Ltr)
        var density by mutableStateOf(AppDensity.Default)
        var backs = 0
        setContent {
            Themed(language = direction.language, appDensity = density) {
                AppOnboardingProgress(SECOND_OF_SIX, AppOnboardingBack(BACK) { backs++ }, Modifier.width(Width))
            }
        }

        // The icon is centred in the button: 24dp in a 48dp circle at Default, 20dp in a 36dp one at Compact.
        for ((profile, icon) in listOf(AppDensity.Default to 24.dp, AppDensity.Compact to 20.dp)) {
            for (way in LayoutDirection.entries) {
                direction = way
                density = profile
                waitForIdle()
                val button = onNodeWithContentDescription(BACK).getUnclippedBoundsInRoot()
                val iconInset = (button.right - button.left - icon) / 2
                val label = onNodeWithTag(PROGRESS_LABEL_TAG, useUnmergedTree = true).getUnclippedBoundsInRoot()
                if (way == LayoutDirection.Ltr) {
                    assertEquals(0.dp, button.left + iconInset, "$profile $way: the icon on the start edge")
                    assertEquals(Width, label.right, "$profile $way: the count on the end edge")
                } else {
                    assertEquals(Width, button.right - iconInset, "$profile $way: the icon on the start edge")
                    assertEquals(0.dp, label.left, "$profile $way: the count on the end edge")
                }
            }
        }
        onNodeWithContentDescription(BACK).performClick()
        assertEquals(1, backs)
    }

    /** S917: the first step has no Back, and the marks stay where they are on the other steps. */
    @Test
    fun withoutBackTheMarksStayInPlace() = runComposeUiTest {
        var hasBack by mutableStateOf(true)
        setContent {
            Themed { AppOnboardingProgress(SECOND_OF_SIX, if (hasBack) AppOnboardingBack(BACK) {} else null) }
        }
        val withBack = marks().first().getUnclippedBoundsInRoot().top

        hasBack = false
        waitForIdle()

        assertEquals(0, onAllNodesWithContentDescription(BACK).fetchSemanticsNodes().size)
        assertEquals(withBack, marks().first().getUnclippedBoundsInRoot().top)
    }

    @Test
    fun aStepOutsideTheRangeIsKeptInside() = runComposeUiTest {
        var step by mutableIntStateOf(5)
        var count by mutableIntStateOf(3)
        setContent {
            Themed { AppOnboardingProgress(AppOnboardingStep(step, count, LABEL, SPOKEN), back = null) }
        }

        assertEquals(List(3) { true }, coloured(), "Past the end: all")
        step = -1
        waitForIdle()
        assertEquals(listOf(true, false, false), coloured(), "Before the start: the first")
        count = 0
        waitForIdle()
        assertEquals(listOf(true), coloured(), "No steps: one")
    }

    @Test
    fun theCountGrowsWithItsText() = runComposeUiTest {
        var scale by mutableFloatStateOf(1f)
        setContent { Themed(fontScale = scale) { AppOnboardingProgress(SECOND_OF_SIX, back = null) } }
        val normal = heightOf(onNodeWithTag(PROGRESS_LABEL_TAG, useUnmergedTree = true))

        scale = 2f
        waitForIdle()

        assertTrue(heightOf(onNodeWithTag(PROGRESS_LABEL_TAG, useUnmergedTree = true)) > normal, "Not taller at 200%")
    }

    private fun ComposeUiTest.marks(): List<SemanticsNodeInteraction> {
        val all = onAllNodesWithTag(PROGRESS_MARK_TAG, useUnmergedTree = true)
        return List(all.fetchSemanticsNodes().size) { all[it] }
    }

    private fun ComposeUiTest.coloured(): List<Boolean> =
        marks().map { centreOf(it).isNear(LightColors.primary, FILL_TOLERANCE) }

    private fun sizeOf(node: SemanticsNodeInteraction): Pair<Dp, Dp> =
        node.getUnclippedBoundsInRoot().let { (it.right - it.left) to (it.bottom - it.top) }

    private fun heightOf(node: SemanticsNodeInteraction): Dp =
        node.getUnclippedBoundsInRoot().let { it.bottom - it.top }

    private fun centreOf(node: SemanticsNodeInteraction): Color {
        val pixels = node.captureToImage().toPixelMap()
        return pixels[pixels.width / 2, pixels.height / 2].compositeOver(Color.White)
    }
}
