package com.raddware.flaremap.core.designsystem

import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val SKIP = "skip"

/** A11Y-01, A11Y-03 and S920 for the text button. */
class TextButtonTest {
    @Test
    fun itIsAButtonOfAtLeastTheTouchTargetThatClicks() = runComposeUiTest {
        var clicks = 0
        setContent { Themed { AppTextButton("Skip", onClick = { clicks++ }, Modifier.testTag(SKIP)) } }

        onNodeWithTag(SKIP)
            .assertHeightIsAtLeast(48.dp)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .performClick()
        assertEquals(1, clicks)
    }

    /** No container: the label is the only ink, in `primary`. */
    @Test
    fun itsLabelIsPrimaryOnNoContainer() = runComposeUiTest {
        setContent { Themed { AppTextButton("Skip", onClick = {}, Modifier.testTag(SKIP)) } }

        val pixels = onNodeWithTag(SKIP).captureToImage().toPixelMap()
        val ink = (0 until pixels.width).flatMap { x -> (0 until pixels.height).map { y -> pixels[x, y] } }
            .filter { it.alpha > 0.9f }
        assertTrue(ink.isNotEmpty(), "a label is drawn")
        assertTrue(ink.any { it.isNear(LightColors.primary, FILL_TOLERANCE) }, "the label is primary")
        assertTrue(pixels[1, pixels.height / 2].alpha < 0.1f, "no container at its edge")
    }

    @Test
    fun disabledItDoesNotClick() = runComposeUiTest {
        var clicks = 0
        setContent { Themed { AppTextButton("Skip", { clicks++ }, Modifier.testTag(SKIP), enabled = false) } }

        onNodeWithTag(SKIP).assertIsNotEnabled().performClick()
        assertEquals(0, clicks)
    }
}
