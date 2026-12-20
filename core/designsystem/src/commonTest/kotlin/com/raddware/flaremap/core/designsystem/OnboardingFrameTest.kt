package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val BODY = "body"
private const val SKIP = "skip"
private const val NEXT = "next"
private const val BODY_END = "bodyEnd"
private val PhoneWidth = 360.dp
private val PhoneHeight = 640.dp

// Within the test window, which is smaller than a desktop one.
private val DesktopWidth = 1000.dp

/** S916, S917 and S921 for the onboarding frame (`DESIGN_SYSTEM.md` section 11). */
class OnboardingFrameTest {
    @Test
    fun onAPhoneTheStepFillsTheWindowWithTheButtonsAtTheBottomAndSkipAboveNext() = runComposeUiTest {
        setContent { Window(AppWindowSize.Compact, PhoneWidth, PhoneHeight) { Frame(bodyHeight = 40.dp) } }

        val body = bounds(BODY)
        val skip = bounds(SKIP)
        val next = bounds(NEXT)
        assertEquals(24.dp, body.left, "24dp at the start")
        assertEquals(PhoneWidth - 24.dp, next.right, "24dp at the end")
        assertEquals(PhoneHeight - 24.dp, next.bottom, "24dp at the bottom")
        assertEquals(8.dp, next.top - skip.bottom, "Skip 8dp above Next")
        // 8dp above the 48dp row, 8dp to the marks, 8dp marks, 24dp to the body.
        assertEquals(96.dp, body.top, "the body under the progress")
    }

    @Test
    fun inAWiderWindowItIsACentredColumn480By640At80FromTheTop() = runComposeUiTest {
        setContent { Window(AppWindowSize.Expanded, DesktopWidth, 760.dp) { Frame(bodyHeight = 40.dp) } }

        val column = bounds(ONBOARDING_COLUMN_TAG)
        assertEquals((DesktopWidth - 480.dp) / 2, column.left, "centred")
        assertEquals(480.dp, column.right - column.left)
        assertEquals(80.dp, column.top)
        assertEquals(640.dp, column.bottom - column.top)
        assertEquals(column.bottom, bounds(NEXT).bottom, "the buttons at the column's bottom")
    }

    @Test
    fun inALowerWindowTheColumnIsLowerAndKeeps24AtTheBottom() = runComposeUiTest {
        setContent { Window(AppWindowSize.Expanded, DesktopWidth, 600.dp) { Frame(bodyHeight = 40.dp) } }

        val column = bounds(ONBOARDING_COLUMN_TAG)
        assertEquals(80.dp, column.top)
        assertEquals(600.dp - 24.dp, column.bottom)
    }

    /** A body taller than its room scrolls under the progress, and the buttons stay in the window. */
    @Test
    fun aTallBodyScrollsAndTheButtonsStayShown() = runComposeUiTest {
        setContent { Window(AppWindowSize.Compact, PhoneWidth, PhoneHeight) { Frame(bodyHeight = 2000.dp) } }

        onNodeWithTag(NEXT).assertIsDisplayed()
        onNodeWithTag(SKIP).assertIsDisplayed()
        assertEquals(PhoneHeight - 24.dp, bounds(NEXT).bottom)
        // The end of the body comes into view by scrolling, above the buttons.
        onNodeWithTag(BODY_END).performScrollTo().assertIsDisplayed()
        assertTrue(bounds(BODY_END).bottom <= bounds(SKIP).top, "the body's end above the buttons")
    }

    private fun ComposeUiTest.bounds(tag: String): DpRect =
        onNodeWithTag(tag, useUnmergedTree = true).getUnclippedBoundsInRoot()
}

@Composable
private fun Window(size: AppWindowSize, width: Dp, height: Dp, content: @Composable () -> Unit) {
    Themed { AppWindowSizeProvider(size) { Box(Modifier.size(width, height)) { content() } } }
}

@Composable
private fun Frame(bodyHeight: Dp) {
    AppOnboardingFrame(
        step = AppOnboardingStep(1, 6, "2 of 6", "Step 2 of 6"),
        back = AppOnboardingBack("Back") {},
        buttons = {
            AppTextButton("Skip", onClick = {}, modifier = Modifier.fillMaxWidth().testTag(SKIP))
            PrimaryAppButton("Next", onClick = {}, modifier = Modifier.fillMaxWidth().testTag(NEXT))
        },
    ) {
        Box(Modifier.fillMaxWidth().height(bodyHeight).testTag(BODY))
        AppText("End", Modifier.testTag(BODY_END))
    }
}
