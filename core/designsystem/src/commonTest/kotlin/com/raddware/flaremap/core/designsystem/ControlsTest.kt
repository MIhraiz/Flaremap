package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

private const val TAG = "control"
private val MinTarget = 48.dp
private val NarrowWidth = 200.dp

/** A11Y-01, A11Y-03, A11Y-05, UI-05 and UI-15 for the button, the switch and the text field. */
class ControlsTest {
    @Test
    fun theButtonIsAButtonOfAtLeastTheTouchTargetThatClicks() = runComposeUiTest {
        var clicks = 0
        setContent { Themed { AppButton("A", onClick = { clicks++ }, modifier = Modifier.testTag(TAG)) } }

        onNodeWithTag(TAG)
            .assertHeightIsAtLeast(MinTarget)
            .assertWidthIsAtLeast(MinTarget)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun theOnCardButtonIsAButtonOfAtLeastTheTouchTargetThatClicks() = runComposeUiTest {
        var clicks = 0
        setContent { Themed { OnCardAppButton("A", onClick = { clicks++ }, modifier = Modifier.testTag(TAG)) } }

        onNodeWithTag(TAG)
            .assertHeightIsAtLeast(MinTarget)
            .assertWidthIsAtLeast(MinTarget)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun theButtonFillsWithSurfaceContainerAndTheOnCardButtonWithSurface() = runComposeUiTest {
        var colors: AppColors? = null
        setContent {
            Themed {
                colors = AppTheme.colors
                Column {
                    AppButton("A", onClick = {}, modifier = Modifier.testTag(TAG))
                    OnCardAppButton("A", onClick = {}, modifier = Modifier.testTag(ON_CARD_TAG))
                }
            }
        }
        val theme = assertNotNull(colors)

        assertEquals(theme.surfaceContainer, fillOf(onNodeWithTag(TAG).captureToImage().toPixelMap()))
        assertEquals(theme.surface, fillOf(onNodeWithTag(ON_CARD_TAG).captureToImage().toPixelMap()))
    }

    @Test
    fun aDisabledButtonIgnoresClicks() = runComposeUiTest {
        var clicks = 0
        setContent {
            Themed { AppButton("A", onClick = { clicks++ }, modifier = Modifier.testTag(TAG), enabled = false) }
        }

        onNodeWithTag(TAG).assertIsNotEnabled().performClick()
        assertEquals(0, clicks)
    }

    @Test
    fun theSwitchRowIsOneSwitchWithItsStateThatToggles() = runComposeUiTest {
        var checked by mutableStateOf(false)
        setContent {
            Themed {
                AppSwitch(checked, onCheckedChange = { checked = it }, label = "Reminders", Modifier.testTag(TAG))
            }
        }

        val node = onNodeWithTag(TAG)
            .assertHeightIsAtLeast(MinTarget)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.ToggleableState, ToggleableState.Off))
        node.performClick()
        assertTrue(checked)
        node.assert(SemanticsMatcher.expectValue(SemanticsProperties.ToggleableState, ToggleableState.On))
    }

    @Test
    fun theTextFieldIsAtLeastTheTouchTargetAndReportsWhatIsTyped() = runComposeUiTest {
        var typed = ""
        setContent {
            Themed { AppTextField(value = "", onValueChange = { typed = it }, label = "Name", Modifier.testTag(TAG)) }
        }

        onNodeWithTag(TAG).assertHeightIsAtLeast(MinTarget).performTextReplacement("Ada")
        onNodeWithText("Name", useUnmergedTree = true).assertExists()
        assertEquals("Ada", typed)
    }

    @Test
    fun eachControlGrowsWithItsTextAtTwiceTheFontSize() {
        val controls = mapOf<String, @androidx.compose.runtime.Composable () -> Unit>(
            "button" to { AppButton(LONG_LABEL, onClick = {}, modifier = Modifier.testTag(TAG).width(NarrowWidth)) },
            "switch" to {
                AppSwitch(false, onCheckedChange = {}, label = LONG_LABEL, Modifier.testTag(TAG).width(NarrowWidth))
            },
            "text field" to {
                AppTextField(
                    value = LONG_LABEL,
                    onValueChange = {},
                    label = "Name",
                    modifier = Modifier.testTag(TAG).width(NarrowWidth),
                    options = AppTextFieldOptions(singleLine = false),
                )
            },
        )
        for ((name, control) in controls) {
            val normal = heightOf(fontScale = 1f, control)
            val large = heightOf(fontScale = 2f, control)
            assertTrue(large > normal, "$name: $large at 200% is not taller than $normal at 100%")
        }
    }

    @Test
    fun theSwitchLabelIsAtTheStartInBothDirections() {
        fun labelStartsLeft(direction: LayoutDirection): Boolean {
            var startsLeft = false
            runComposeUiTest {
                setContent {
                    Themed(language = direction.language) {
                        AppSwitch(false, onCheckedChange = {}, label = "Reminders", Modifier.testTag(TAG))
                    }
                }
                val row = onNodeWithTag(TAG).getBoundsInRoot()
                val label = onNodeWithText("Reminders", useUnmergedTree = true).getBoundsInRoot()
                startsLeft = label.left - row.left < row.right - label.right
            }
            return startsLeft
        }

        assertTrue(labelStartsLeft(LayoutDirection.Ltr))
        assertTrue(!labelStartsLeft(LayoutDirection.Rtl))
    }

    private fun heightOf(fontScale: Float, control: @androidx.compose.runtime.Composable () -> Unit): Dp {
        var height = 0.dp
        runComposeUiTest {
            setContent { Themed(fontScale = fontScale, content = control) }
            height = onNodeWithTag(TAG).getBoundsInRoot().height
        }
        return height
    }
}

/** The button's fill, read inside its rounded start, clear of the label and the edge. */
private fun fillOf(pixels: PixelMap): Color = pixels[pixels.height / 2, pixels.height / 2]

private const val ON_CARD_TAG = "onCard"
