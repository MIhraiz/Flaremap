package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val TAG = "component"
private const val FRAME = "frame"

/** The placeholder's corner radius, `extraLarge`, in dp. */
private const val CORNER = 28

/** The space around a control in the focus tests, so its ring has room. */
private val Frame = 8.dp

/** How far a channel may be from the expected colour, for antialiasing. */
private const val CHANNEL_TOLERANCE = 0.06f

/** The foundation design's components (`docs/designs/foundation/`): icon sizes, button icon, field error, ring. */
class FoundationComponentsTest {
    @Test
    fun iconsAreDrawnAtTheirSize() = runComposeUiTest {
        val sizes = mutableMapOf<AppIconSize, Dp>()
        var size by mutableStateOf(AppIconSize.Default)
        setContent {
            Themed { AppIcon(AppIcons.Check, contentDescription = null, Modifier.testTag(TAG), size = size) }
        }
        for (each in AppIconSize.entries) {
            size = each
            waitForIdle()
            sizes[each] = onNodeWithTag(TAG).getBoundsInRoot().width
        }

        assertEquals(
            mapOf(AppIconSize.Small to 18.dp, AppIconSize.Default to 24.dp, AppIconSize.Large to 48.dp),
            sizes,
        )
    }

    @Test
    fun aButtonShowsItsLeadingIconBeforeTheLabel() = runComposeUiTest {
        setContent { Themed { AppButton("Try again", onClick = {}, leadingIcon = AppIcons.Retry) } }

        val icon = onNodeWithTag(BUTTON_ICON_TAG, useUnmergedTree = true).getBoundsInRoot()
        val label = onNodeWithText("Try again", useUnmergedTree = true).getBoundsInRoot()
        assertEquals(24.dp, icon.width)
        assertTrue(icon.right <= label.left, "the icon is before the label")
    }

    @Test
    fun aButtonWithoutAnIconHasNone() = runComposeUiTest {
        setContent { Themed { AppButton("Save", onClick = {}) } }

        onNodeWithTag(BUTTON_ICON_TAG, useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun anErrorMessageShowsUnderTheFieldAndMakesItAnError() = runComposeUiTest {
        setContent {
            Themed {
                AppTextField(
                    value = "Eczema",
                    onValueChange = {},
                    label = "Illness name",
                    modifier = Modifier.testTag(TAG),
                    options = AppTextFieldOptions(errorMessage = "Sam already has Eczema"),
                )
            }
        }

        onNodeWithText("Sam already has Eczema", useUnmergedTree = true).assertExists()
        onNodeWithTag(TAG).assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Error))
    }

    @Test
    fun aFieldWithoutAMessageIsNoError() = runComposeUiTest {
        setContent {
            Themed { AppTextField(value = "", onValueChange = {}, label = "Illness name", Modifier.testTag(TAG)) }
        }

        onNodeWithTag(TAG).assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Error))
    }

    @Test
    fun aFocusedButtonHasTheRingAndAnUnfocusedOneHasNot() = runComposeUiTest {
        setContent { Framed { AppButton("Save", onClick = {}, modifier = Modifier.testTag(TAG)) } }

        assertFalse(ringIsDrawn(), "no ring before focus")
        onNodeWithTag(TAG).requestFocus()
        waitForIdle()
        assertTrue(ringIsDrawn(), "the focus ring after focus")
    }

    @Test
    fun aFocusedSwitchRowHasTheRing() = runComposeUiTest {
        setContent {
            Framed { AppSwitch(checked = false, onCheckedChange = {}, label = "Reminders", Modifier.testTag(TAG)) }
        }

        assertFalse(ringIsDrawn(), "no ring before focus")
        onNodeWithTag(TAG).requestFocus()
        waitForIdle()
        assertTrue(ringIsDrawn(), "the focus ring after focus")
    }

    @Test
    fun thePicturePlaceholderIsA96dpDashedOutlineVariantSquare() = runComposeUiTest {
        setContent {
            Framed { AppPicturePlaceholder(Modifier.testTag(TAG)) }
        }
        val bounds = onNodeWithTag(TAG).getBoundsInRoot()
        val pixels = onNodeWithTag(TAG).captureToImage().toPixelMap()

        assertEquals(96.dp, bounds.width)
        assertEquals(96.dp, bounds.height)
        val colors = AppThemeSpec.light.colors
        val scale = pixels.width / bounds.width.value
        // The straight part of the top edge, clear of the 28dp corners; the line is about 2dp thick.
        val straight = ((CORNER * scale).roundToInt() until ((96 - CORNER) * scale).roundToInt())
        val lineRows = 0..(scale * 2).roundToInt()
        val drawn = straight.map { x -> lineRows.any { y -> pixels[x, y].isNear(colors.outlineVariant) } }
        assertTrue(drawn.count { it } > drawn.size / 4, "the top edge is drawn in outlineVariant")
        assertTrue(drawn.count { !it } > drawn.size / 4, "the line is dashed, with gaps")
        assertTrue(pixels[pixels.width / 2, pixels.height / 2].isNear(colors.surface), "the inside is empty")
    }

    /**
     * Whether `onSurface` is painted [FocusRingOffset] plus half the ring outside the control's start edge, at its
     * vertical middle, inside the [Framed] surface.
     */
    private fun ComposeUiTest.ringIsDrawn(): Boolean {
        val frame = onNodeWithTag(FRAME).getBoundsInRoot()
        val control = onNodeWithTag(TAG).getBoundsInRoot()
        val pixels: PixelMap = onNodeWithTag(FRAME).captureToImage().toPixelMap()
        val scale = pixels.width / frame.width.value
        val ringCentre = control.left - frame.left - FocusRingOffset - FocusRingWidth / 2
        val x = (ringCentre.value * scale).roundToInt()
        val y = ((control.top - frame.top + control.height / 2).value * scale).roundToInt()
        return pixels[x, y].isNear(AppThemeSpec.light.colors.onSurface)
    }
}

/** [content] on the light `surface`, with [Frame] of room on every side. */
@Composable
private fun Framed(content: @Composable () -> Unit) {
    Themed {
        Box(Modifier.testTag(FRAME).background(AppTheme.colors.surface).padding(Frame)) { content() }
    }
}

private fun Color.isNear(other: Color): Boolean = abs(red - other.red) < CHANNEL_TOLERANCE &&
    abs(green - other.green) < CHANNEL_TOLERANCE &&
    abs(blue - other.blue) < CHANNEL_TOLERANCE &&
    alpha > 0.5f
