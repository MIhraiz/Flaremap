package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val ROW = "row"
private const val LABEL = "I understand everything will be deleted"
private val IsCheckbox = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Checkbox)
private val NARROW = 240.dp
private val FramePadding = 8.dp

/** A11Y-01, A11Y-03, A11Y-05 and UI-15 for the tick-box row (start-error draft, sections 8 and 9). */
class CheckboxRowTest {
    @Test
    fun theRowIsOneCheckboxNamedByItsLabelAndATapAnywhereTicksIt() = runComposeUiTest {
        var ticked by mutableStateOf(false)
        setContent {
            Themed { AppCheckboxRow(LABEL, ticked, onCheckedChange = { ticked = it }, Modifier.testTag(ROW)) }
        }

        onAllNodes(IsCheckbox).assertCountEquals(1)
        onNodeWithTag(ROW).assert(IsCheckbox).assert(hasText(LABEL)).assertIsOff()
        onNodeWithText(LABEL, useUnmergedTree = true).performClick()
        waitForIdle()

        assertTrue(ticked, "a tap on the label ticks")
        onNodeWithTag(ROW).assertIsOn().performClick()
        waitForIdle()
        assertFalse(ticked, "a second tap unticks")
    }

    @Test
    fun theBoxSitsInATouchTargetAtTheStartAndTheLabelFollows4dpAfterIt() = runComposeUiTest {
        var appDensity by mutableStateOf(AppDensity.Default)
        var direction by mutableStateOf(LayoutDirection.Ltr)
        setContent {
            Themed(language = direction.language, appDensity = appDensity) {
                AppCheckboxRow(LABEL, checked = false, onCheckedChange = {}, Modifier.testTag(ROW))
            }
        }

        for ((profile, target) in listOf(AppDensity.Default to 48.dp, AppDensity.Compact to 40.dp)) {
            for (way in LayoutDirection.entries) {
                appDensity = profile
                direction = way
                waitForIdle()
                val row = onNodeWithTag(ROW).getBoundsInRoot()
                val circle = onNodeWithTag(CHECKBOX_TARGET_TAG, useUnmergedTree = true).getBoundsInRoot()
                val label = onNodeWithText(LABEL, useUnmergedTree = true).getBoundsInRoot()
                assertEquals(target, row.height, "$profile $way: one line is the touch target high")
                assertEquals(target - 8.dp, circle.width, "$profile $way: the ring's circle")
                assertEquals(4.dp, fromStart(row, circle, way), "$profile $way: the circle 4dp inside the target")
                assertEquals(target + 4.dp, fromStart(row, label, way), "$profile $way: the label 4dp after it")
            }
        }
    }

    @Test
    fun tickedTheBoxIsPrimaryAndUntickedItsLineIsOutline() = runComposeUiTest {
        var ticked by mutableStateOf(false)
        setContent { Themed { AppCheckboxRow(LABEL, ticked, onCheckedChange = {}) } }

        fun ink() = onNodeWithTag(CHECKBOX_TAG, useUnmergedTree = true).captureToImage().toPixelMap().let { pixels ->
            (0 until pixels.width).flatMap { x -> (0 until pixels.height).map { y -> pixels[x, y] } }
        }
        val unticked = ink()
        assertTrue(unticked.any { it.isNear(LightColors.outline, FILL_TOLERANCE) }, "unticked: an outline line")
        assertFalse(unticked.any { it.isNear(LightColors.primary, FILL_TOLERANCE) }, "unticked: no primary")

        ticked = true
        waitForIdle()
        assertTrue(ink().any { it.isNear(LightColors.primary, FILL_TOLERANCE) }, "ticked: a primary box")
    }

    @Test
    fun disabledItDoesNotTick() = runComposeUiTest {
        var changes = 0
        setContent {
            Themed {
                AppCheckboxRow(
                    LABEL,
                    checked = true,
                    onCheckedChange = { changes++ },
                    modifier = Modifier.testTag(ROW),
                    enabled = false,
                )
            }
        }

        onNodeWithTag(ROW).assertIsNotEnabled().assertIsOn().performClick()
        assertEquals(0, changes)
    }

    @Test
    fun keyboardFocusDrawsTheRingJustInsideTheBoxTarget() = runComposeUiTest {
        setContent {
            Themed {
                Box(Modifier.testTag(FRAME_TAG).background(AppTheme.colors.surface).padding(FramePadding)) {
                    AppCheckboxRow(LABEL, checked = false, onCheckedChange = {}, Modifier.testTag(ROW))
                }
            }
        }

        assertFalse(ringAroundTheCircle(), "no ring before focus")
        onNodeWithTag(ROW).requestFocus()
        waitForIdle()
        assertTrue(ringAroundTheCircle(), "the ring after focus")
    }

    @Test
    fun theRowGrowsWithItsLabel() = runComposeUiTest {
        var scale by mutableFloatStateOf(1f)
        setContent {
            Themed(fontScale = scale) {
                Box(Modifier.width(NARROW)) {
                    AppCheckboxRow(LONG_LABEL, checked = false, onCheckedChange = {}, Modifier.testTag(ROW))
                }
            }
        }
        val normal = onNodeWithTag(ROW).getBoundsInRoot().height

        scale = 2f
        waitForIdle()

        assertTrue(onNodeWithTag(ROW).getBoundsInRoot().height > normal, "taller at 200%")
    }

    /**
     * Whether the light `onSurface` ring is painted [FocusRingOffset] plus half its width outside the start of the
     * ring's circle, at its vertical middle (left to right).
     */
    private fun ComposeUiTest.ringAroundTheCircle(): Boolean {
        val frame = onNodeWithTag(FRAME_TAG).getBoundsInRoot()
        val circle = onNodeWithTag(CHECKBOX_TARGET_TAG, useUnmergedTree = true).getBoundsInRoot()
        val pixels = onNodeWithTag(FRAME_TAG).captureToImage().toPixelMap()
        val scale = pixels.width / frame.width.value
        val x = ((circle.left - frame.left - FocusRingOffset - FocusRingWidth / 2).value * scale).roundToInt()
        val y = ((circle.top - frame.top + circle.height / 2).value * scale).roundToInt()
        return pixels[x, y].isNear(LightColors.onSurface, EDGE_TOLERANCE)
    }
}
