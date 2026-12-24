package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val FORM = "form"
private const val BODY_END = "body-end"
private const val FOOTER = "footer"
private const val TITLE = "Check-in"
private const val CLOSE = "Close"
private const val LAST = "last"
private const val RING_TOLERANCE = 0.3f

/** The form's content contract (DS2): a title row, a body that scrolls and a footer that does not. */
class ModalFormTest {
    @Test
    fun itHasAHeadingAndANamedCloseThatCallsTheFeature() = runComposeUiTest {
        var closed = 0
        setContent { Themed { Form(onClose = { closed++ }) } }

        onNodeWithText(TITLE).assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
        onNodeWithContentDescription(CLOSE)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .performClick()
        assertEquals(1, closed, "Close is the feature's to handle")
    }

    @Test
    fun aShortFormIsAsTallAsItsContent() = runComposeUiTest {
        setContent { Themed { Box(Modifier.width(400.dp).heightIn(max = 600.dp)) { Form(bodyHeight = 100.dp) } } }

        val form = boundsOf(FORM)
        val footer = boundsOf(FOOTER)
        assertTrue(form.bottom < 600.dp, "Only as tall as its content: $form")
        assertEquals(244.dp, form.height, "Title row, 8dp, the body, 16dp, the footer and 16dp")
        assertEquals(form.bottom - 16.dp, footer.bottom, "The footer, 16dp above the bottom")
        assertEquals(boundsOf(BODY_END).bottom + 16.dp, footer.top, "The footer, 16dp under the body")
    }

    @Test
    fun itsCloseCanBeOff() = runComposeUiTest {
        var closed = 0
        setContent {
            Themed { AppModalForm(TITLE, AppModalClose(CLOSE, enabled = false) { closed++ }, footer = {}) {} }
        }

        onNodeWithContentDescription(CLOSE).assertIsNotEnabled().performClick()
        assertEquals(0, closed)
    }

    @Test
    fun aTallBodyScrollsUnderAFixedFooter() = runComposeUiTest {
        setContent { Themed { Box(Modifier.width(400.dp).heightIn(max = 600.dp)) { Form(bodyHeight = 4000.dp) } } }

        assertEquals(600.dp, boundsOf(FORM).bottom, "The form stops at the container")
        assertEquals(584.dp, boundsOf(FOOTER).bottom, "The footer stays in view")
        onNodeWithTag(BODY_END).performScrollTo()
        assertEquals(584.dp, boundsOf(FOOTER).bottom, "Scrolling moves the body only")
        assertTrue(boundsOf(BODY_END).bottom <= boundsOf(FOOTER).top, "The body's end comes into view above it")
    }

    @Test
    fun inATallerContainerTheFooterSitsAtTheBottom() = runComposeUiTest {
        setContent {
            Themed {
                Box(Modifier.size(400.dp, 600.dp), propagateMinConstraints = true) { Form(bodyHeight = 100.dp) }
            }
        }

        assertEquals(584.dp, boundsOf(FOOTER).bottom, "As in the supporting pane")
        assertTrue(boundsOf(BODY_END).bottom + 16.dp < boundsOf(FOOTER).top, "The body stays at the top")
    }

    /** `DESIGN_SYSTEM.md` section 12: the body clips where it scrolls, so it leaves its last control's ring room. */
    @Test
    fun theFocusRingOfTheLastControlInTheBodyIsNotCut() = runComposeUiTest {
        var density by mutableStateOf(AppDensity.Default)
        setContent {
            Themed(appDensity = density) {
                Box(Modifier.width(400.dp).heightIn(max = 600.dp)) {
                    Box(Modifier.testTag(FRAME_TAG).background(AppTheme.colors.surface)) {
                        AppModalForm(TITLE, AppModalClose(CLOSE, onClick = {}), footer = {}) {
                            Box(Modifier.fillMaxWidth().height(100.dp))
                            AppButton("Add", onClick = {}, modifier = Modifier.fillMaxWidth().testTag(LAST))
                        }
                    }
                }
            }
        }

        for (profile in AppDensity.entries) {
            density = profile
            waitForIdle()
            onNodeWithTag(LAST).requestFocus()
            waitForIdle()
            assertEquals(emptyList(), cutSides(), "$profile: sides where the ring is cut")
        }
    }

    /** The sides of the last control whose focus ring is not painted at their middle. */
    private fun ComposeUiTest.cutSides(): List<String> {
        val frame = boundsOf(FRAME_TAG)
        val control = boundsOf(LAST)
        val pixels = onNodeWithTag(FRAME_TAG).captureToImage().toPixelMap()
        val scale = pixels.width / frame.width.value
        val out = FocusRingOffset + FocusRingWidth / 2
        val middleX = control.left + control.width / 2
        val middleY = control.top + control.height / 2
        val points = mapOf(
            "top" to (middleX to control.top - out),
            "bottom" to (middleX to control.bottom + out),
            "left" to (control.left - out to middleY),
            "right" to (control.right + out to middleY),
        )
        return points.filterNot { (_, point) ->
            val x = ((point.first - frame.left).value * scale).toInt()
            val y = ((point.second - frame.top).value * scale).toInt()
            y < pixels.height && pixels[x, y].isNear(LightColors.onSurface, RING_TOLERANCE)
        }.keys.toList()
    }

    private fun ComposeUiTest.boundsOf(tag: String): DpRect = onNodeWithTag(tag).getUnclippedBoundsInRoot()
}

@Composable
private fun Form(onClose: () -> Unit = {}, bodyHeight: Dp = 100.dp) {
    AppModalForm(
        title = TITLE,
        close = AppModalClose(CLOSE, onClick = onClose),
        footer = { AppButton("Save", onClick = {}, modifier = Modifier.testTag(FOOTER)) },
        modifier = Modifier.testTag(FORM),
    ) {
        Box(Modifier.fillMaxWidth().height(bodyHeight))
        Box(Modifier.fillMaxWidth().height(8.dp).testTag(BODY_END))
    }
}
