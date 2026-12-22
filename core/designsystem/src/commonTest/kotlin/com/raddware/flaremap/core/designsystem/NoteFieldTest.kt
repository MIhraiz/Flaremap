package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val FIELD = "note"
private const val LABEL = "Note"
private const val LINE = "A line of a note\n"
private val WIDE = 320.dp

/** A11Y-01, A11Y-03, A11Y-05, UI-05, UI-12 and UI-15 for the note field (`DESIGN_SYSTEM.md` section 11). */
class NoteFieldTest {
    @Test
    fun theFieldShowsItsLabelAndTextAndReportsWhatIsTyped() = runComposeUiTest {
        var text by mutableStateOf("")
        val reported = mutableListOf<String>()
        setContent {
            Themed {
                AppNoteField(text, onTextChange = {
                    reported += it
                    text = it
                }, label = LABEL)
            }
        }

        onNodeWithText(LABEL, useUnmergedTree = true).assertExists()
        onNode(hasSetTextAction()).performTextInput("Worse at night")

        assertEquals(listOf("Worse at night"), reported)
        onNodeWithText("Worse at night").assertExists()
    }

    @Test
    fun anEmptyFieldIsThreeLinesHighAndGrowsToSixThenStops() = runComposeUiTest {
        var text by mutableStateOf("")
        setContent {
            Themed { AppNoteField(text, onTextChange = {}, label = LABEL, modifier = Modifier.testTag(FIELD)) }
        }

        val line = fieldHeight()
        assertTrue(line >= 24.dp * 3, "Three lines of 24dp text: $line")
        text = LINE.repeat(6)
        waitForIdle()
        val six = fieldHeight()
        assertTrue(six > line, "Six lines are taller: $six against $line")
        text = LINE.repeat(40)
        waitForIdle()
        assertEquals(six, fieldHeight(), "It stops growing at six lines")
    }

    @Test
    fun aDisabledFieldIgnoresInput() = runComposeUiTest {
        val reported = mutableListOf<String>()
        setContent {
            Themed { AppNoteField("Kept", onTextChange = { reported += it }, label = LABEL, enabled = false) }
        }

        val field = onNode(hasText("Kept"))
        field.assertIsNotEnabled()
        field.assert(SemanticsMatcher.keyNotDefined(SemanticsActions.SetText))
        field.performClick()
        field.performKeyInput {
            keyDown(Key.X)
            keyUp(Key.X)
        }

        assertEquals(emptyList(), reported)
        field.assert(hasText("Kept"))
    }

    @Test
    fun theBorderIsOutlineWhenNotFocused() = runComposeUiTest {
        setContent { Themed { AppNoteField("", onTextChange = {}, label = LABEL, modifier = Modifier.testTag(FIELD)) } }

        val pixels = onNodeWithTag(FIELD).captureToImage().toPixelMap()
        val edge = (0..3).map { pixels[it, pixels.height / 2] }
        assertTrue(edge.any { it.isNear(LightColors.outline, EDGE_TOLERANCE) }, "Border on the start side: $edge")
    }

    @Test
    fun theFieldIsAtLeastAsHighAsTheThemesTargetAtBothDensities() = runComposeUiTest {
        var density by mutableStateOf(AppDensity.Default)
        setContent {
            Themed(appDensity = density) {
                AppNoteField("", onTextChange = {}, label = LABEL, modifier = Modifier.testTag(FIELD))
            }
        }

        for ((profile, target) in listOf(AppDensity.Default to 48.dp, AppDensity.Compact to 40.dp)) {
            density = profile
            waitForIdle()
            assertTrue(fieldHeight() >= target, "$profile: ${fieldHeight()}")
        }
    }

    @Test
    fun theFieldGrowsAtTwiceTheTextSizeAndTheLabelStaysInside() = runComposeUiTest {
        var scale by mutableFloatStateOf(1f)
        setContent {
            Themed(fontScale = scale) {
                Box(Modifier.width(WIDE)) {
                    AppNoteField("", onTextChange = {}, label = LABEL, modifier = Modifier.testTag(FIELD))
                }
            }
        }
        val normal = fieldHeight()

        scale = 2f
        waitForIdle()

        assertTrue(fieldHeight() > normal, "Taller at 200%: ${fieldHeight()} against $normal")
        val field = onNodeWithTag(FIELD).getUnclippedBoundsInRoot()
        val label = onNodeWithText(LABEL, useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertTrue(label.left >= field.left && label.right <= field.right, "The label is inside: $label in $field")
    }

    @Test
    fun theLabelStartsAtTheStartInBothDirections() = runComposeUiTest {
        var direction by mutableStateOf(LayoutDirection.Ltr)
        setContent {
            Themed(language = direction.language) {
                Box(Modifier.width(WIDE)) { AppNoteField("", {}, LABEL, Modifier.testTag(FIELD)) }
            }
        }

        for (way in LayoutDirection.entries) {
            direction = way
            waitForIdle()
            val field = onNodeWithTag(FIELD).getUnclippedBoundsInRoot()
            val label = onNodeWithText(LABEL, useUnmergedTree = true).getUnclippedBoundsInRoot()
            assertTrue(fromStart(field, label, way) < fromEnd(field, label, way), "$way")
        }
    }

    private fun ComposeUiTest.fieldHeight(): Dp =
        onNodeWithTag(FIELD).getUnclippedBoundsInRoot().let { it.bottom - it.top }
}
