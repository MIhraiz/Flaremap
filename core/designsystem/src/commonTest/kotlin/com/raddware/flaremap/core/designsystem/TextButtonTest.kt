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
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val SKIP = "skip"

/** A11Y-01, A11Y-03 and S920 for the text button, and UI-11 for the destructive one ("Start fresh"). */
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

    /** "Start fresh": a button of at least the touch target, its icon and label in `error` on no container. */
    @Test
    fun theDestructiveOneIsAButtonWithItsIconBeforeItsLabelAllInError() = runComposeUiTest {
        var clicks = 0
        setContent {
            Themed {
                DestructiveAppTextButton(
                    "Start fresh",
                    onClick = { clicks++ },
                    modifier = Modifier.testTag(SKIP),
                    leadingIcon = AppIcons.Delete,
                )
            }
        }

        onNodeWithTag(SKIP)
            .assertHeightIsAtLeast(48.dp)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .assert(hasText("Start fresh"))
            .performClick()
        assertEquals(1, clicks)
        val icon = onNodeWithTag(BUTTON_ICON_TAG, useUnmergedTree = true)
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.ContentDescription))
            .getBoundsInRoot()
        val label = onNodeWithText("Start fresh", useUnmergedTree = true).getBoundsInRoot()
        assertTrue(icon.right <= label.left, "the icon before the label")
        val pixels = onNodeWithTag(SKIP).captureToImage().toPixelMap()
        val ink = (0 until pixels.width).flatMap { x -> (0 until pixels.height).map { y -> pixels[x, y] } }
            .filter { it.alpha > 0.9f }
        assertTrue(ink.any { it.isNear(LightColors.error, FILL_TOLERANCE) }, "the label and icon are error")
        assertFalse(ink.any { it.isNear(LightColors.primary, FILL_TOLERANCE) }, "nothing in primary")
        assertTrue(pixels[1, pixels.height / 2].alpha < 0.1f, "no container at its edge")
    }

    @Test
    fun theDestructiveOneDisabledDoesNotClickAndIsNoLongerInError() = runComposeUiTest {
        var clicks = 0
        setContent {
            Themed {
                DestructiveAppTextButton(
                    "Start fresh",
                    onClick = { clicks++ },
                    modifier = Modifier.testTag(SKIP),
                    enabled = false,
                    leadingIcon = AppIcons.Delete,
                )
            }
        }

        onNodeWithTag(SKIP).assertIsNotEnabled().performClick()
        assertEquals(0, clicks)
        val pixels = onNodeWithTag(SKIP).captureToImage().toPixelMap()
        val ink = (0 until pixels.width).flatMap { x -> (0 until pixels.height).map { y -> pixels[x, y] } }
        assertFalse(ink.any { it.alpha > 0.9f && it.isNear(LightColors.error, FILL_TOLERANCE) }, "no error ink")
    }
}
