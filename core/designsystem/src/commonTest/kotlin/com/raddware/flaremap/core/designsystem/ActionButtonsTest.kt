package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo.Companion.Indeterminate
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
import androidx.compose.ui.unit.height
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

private const val PRIMARY = "primary"
private const val DESTRUCTIVE = "destructive"
private val NarrowWidth = 200.dp

/** A11Y-01, A11Y-03, A11Y-05, UI-10, UI-11 and UI-15 for the primary, the busy and the destructive button. */
class ActionButtonsTest {
    @Test
    fun theButtonsAreButtonsOfAtLeastTheTouchTargetThatClick() = runComposeUiTest {
        var primary = 0
        var destructive = 0
        setContent {
            Themed {
                Column {
                    PrimaryAppButton("Save", onClick = { primary++ }, modifier = Modifier.testTag(PRIMARY))
                    DestructiveAppButton("Delete", { destructive++ }, Modifier.testTag(DESTRUCTIVE))
                }
            }
        }

        for (tag in listOf(PRIMARY, DESTRUCTIVE)) {
            onNodeWithTag(tag)
                .assertHeightIsAtLeast(48.dp)
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
                .performClick()
        }
        assertEquals(1, primary, "primary")
        assertEquals(1, destructive, "destructive")
    }

    @Test
    fun thePrimaryButtonIsPrimaryAndTheDestructiveOneIsError() = runComposeUiTest {
        var colors: AppColors? = null
        setContent {
            Themed {
                colors = AppTheme.colors
                Column {
                    PrimaryAppButton("Save", onClick = {}, modifier = Modifier.testTag(PRIMARY))
                    DestructiveAppButton("Delete", onClick = {}, modifier = Modifier.testTag(DESTRUCTIVE))
                }
            }
        }
        val theme = assertNotNull(colors)

        val primary = onNodeWithTag(PRIMARY).captureToImage().toPixelMap()
        val destructive = onNodeWithTag(DESTRUCTIVE).captureToImage().toPixelMap()
        assertTrue(primary[primary.height / 2, primary.height / 2].isNear(theme.primary, FILL_TOLERANCE), "primary")
        assertTrue(
            destructive[destructive.height / 2, destructive.height / 2].isNear(theme.error, FILL_TOLERANCE),
            "error",
        )
    }

    @Test
    fun aBusyButtonIsADisabledButtonReadAsAProgressWithItsSilentIndicatorBeforeTheLabel() = runComposeUiTest {
        mainClock.autoAdvance = false
        setContent { Themed { BusyPrimaryAppButton("Saving", Modifier.testTag(PRIMARY)) } }

        onNodeWithTag(PRIMARY)
            .assertIsNotEnabled()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.ProgressBarRangeInfo, Indeterminate))
            .assert(hasText("Saving"))
        val indicator = onNodeWithTag(BUTTON_BUSY_TAG, useUnmergedTree = true)
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.ContentDescription))
            .getBoundsInRoot()
        val label = onNodeWithText("Saving", useUnmergedTree = true).getBoundsInRoot()
        assertEquals(20.dp, indicator.right - indicator.left, "the small indicator")
        assertTrue(indicator.right <= label.left, "the indicator before the label")
    }

    /** The busy tonal button ("Saving") and the busy destructive one ("Deleting"), read as the busy primary one. */
    @Test
    fun theBusyTonalAndDestructiveButtonsAreDisabledProgressesWithTheIndicatorBeforeTheLabel() {
        val busyButtons = mapOf<String, @Composable () -> Unit>(
            "Saving" to { BusyAppButton("Saving", Modifier.testTag(PRIMARY)) },
            "Deleting" to { BusyDestructiveAppButton("Deleting", Modifier.testTag(PRIMARY)) },
        )
        for ((label, button) in busyButtons) {
            runComposeUiTest {
                mainClock.autoAdvance = false
                setContent { Themed { button() } }

                onNodeWithTag(PRIMARY)
                    .assertIsNotEnabled()
                    .assertHeightIsAtLeast(48.dp)
                    .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
                    .assert(SemanticsMatcher.expectValue(SemanticsProperties.ProgressBarRangeInfo, Indeterminate))
                    .assert(hasText(label))
                val indicator = onNodeWithTag(BUTTON_BUSY_TAG, useUnmergedTree = true)
                    .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.ContentDescription))
                    .getBoundsInRoot()
                val text = onNodeWithText(label, useUnmergedTree = true).getBoundsInRoot()
                assertEquals(20.dp, indicator.right - indicator.left, "$label: the small indicator")
                assertTrue(indicator.right <= text.left, "$label: the indicator before the label")
            }
        }
    }

    /** Busy, the destructive button is Material's disabled button, not `error`: nothing red is left to tap. */
    @Test
    fun theBusyDestructiveButtonIsNoLongerInError() = runComposeUiTest {
        mainClock.autoAdvance = false
        setContent { Themed { BusyDestructiveAppButton("Deleting", Modifier.testTag(PRIMARY)) } }

        val pixels = onNodeWithTag(PRIMARY).captureToImage().toPixelMap()
        val fill = pixels[pixels.height / 2, pixels.height / 2]
        assertFalse(fill.isNear(LightColors.error, FILL_TOLERANCE), "not error while busy")
    }

    @Test
    fun aDisabledButtonIgnoresClicks() = runComposeUiTest {
        var clicks = 0
        setContent {
            Themed {
                Column {
                    PrimaryAppButton("Save", onClick = { clicks++ }, Modifier.testTag(PRIMARY), enabled = false)
                    DestructiveAppButton("Delete", { clicks++ }, Modifier.testTag(DESTRUCTIVE), enabled = false)
                }
            }
        }

        onNodeWithTag(PRIMARY).assertIsNotEnabled().performClick()
        onNodeWithTag(DESTRUCTIVE).assertIsNotEnabled().performClick()
        assertEquals(0, clicks)
    }

    @Test
    fun theButtonsGrowWithTheirLabelAt200Percent() {
        fun heightOf(fontScale: Float, destructive: Boolean): Float {
            var height = 0f
            runComposeUiTest {
                setContent {
                    Themed(fontScale = fontScale) {
                        val modifier = Modifier.testTag(PRIMARY).width(NarrowWidth)
                        if (destructive) {
                            DestructiveAppButton(LONG_LABEL, onClick = {}, modifier = modifier)
                        } else {
                            PrimaryAppButton(LONG_LABEL, onClick = {}, modifier = modifier)
                        }
                    }
                }
                height = onNodeWithTag(PRIMARY).getBoundsInRoot().height.value
            }
            return height
        }

        for (destructive in listOf(false, true)) {
            assertTrue(heightOf(2f, destructive) > heightOf(1f, destructive), "destructive = $destructive")
        }
    }
}
