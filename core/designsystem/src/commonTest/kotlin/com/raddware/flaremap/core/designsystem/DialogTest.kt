package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.navigationevent.DirectNavigationEventInput
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import com.raddware.flaremap.core.localization.AppLanguage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val BODY = "body"
private const val TITLE = "Crash record"
private const val CLOSE = "Close"

/**
 * The dialog (proof slice design c11, `HANDOFF.md` section 2.5; 480dp at both densities, b7; Material's dialog,
 * owner, 2026-12-04, UI-17; values from the frames are `REVIEW.md` d28 onwards): A11Y-01, A11Y-03, UI-05, UI-09 and
 * UI-15.
 */
class DialogTest {
    @Test
    fun itHasATitleAndANamedCloseThatClosesIt() = runComposeUiTest {
        var dismissed = 0
        setContent { Themed { Dialog(onDismiss = { dismissed++ }) } }

        onNodeWithText(TITLE).assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
        onNodeWithContentDescription(CLOSE)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .performClick()
        assertEquals(1, dismissed, "Close asks to dismiss the dialog")
    }

    @Test
    fun backClosesIt() = runComposeUiTest {
        var dismissed = 0
        val back = DirectNavigationEventInput()
        setContent {
            val dispatcher = LocalNavigationEventDispatcherOwner.current?.navigationEventDispatcher
            DisposableEffect(dispatcher) {
                dispatcher?.addInput(back)
                onDispose { dispatcher?.removeInput(back) }
            }
            Themed { Dialog(onDismiss = { dismissed++ }) }
        }

        runOnIdle { back.backCompleted() }
        assertEquals(1, dismissed, "Back (Escape on desktop, through the window's back input) dismisses the dialog")
    }

    /** A dialog that cannot be left says so: Close is off, and no other way out works. */
    @Test
    fun withItsCloseOffNothingClosesIt() = runComposeUiTest {
        var dismissed = 0
        var isOn by mutableStateOf(false)
        val back = DirectNavigationEventInput()
        setContent {
            val dispatcher = LocalNavigationEventDispatcherOwner.current?.navigationEventDispatcher
            DisposableEffect(dispatcher) {
                dispatcher?.addInput(back)
                onDispose { dispatcher?.removeInput(back) }
            }
            Themed { AppDialog(TITLE, AppModalClose(CLOSE, isOn) { dismissed++ }) {} }
        }

        onNodeWithContentDescription(CLOSE).assertIsNotEnabled().performClick()
        runOnIdle { back.backCompleted() }
        assertEquals(0, dismissed)

        isOn = true
        waitForIdle()
        onNodeWithContentDescription(CLOSE).assertIsEnabled()
        runOnIdle { back.backCompleted() }
        assertEquals(1, dismissed)
    }

    @Test
    fun itIs480WideAndCentredAtEveryWindowSize() = runComposeUiTest {
        var size by mutableStateOf(AppWindowSize.Compact)
        setContent { Themed { AppWindowSizeProvider(size) { Dialog() } } }

        for (windowSize in AppWindowSize.entries) {
            size = windowSize
            waitForIdle()
            val window = onNode(isDialog()).getBoundsInRoot()
            val dialog = dialogBounds()
            assertEquals(480.dp, dialog.right - dialog.left, "480dp wide on a $windowSize window (b7)")
            assertEquals((window.left + window.right) / 2, (dialog.left + dialog.right) / 2, "Centred across")
            assertEquals((window.top + window.bottom) / 2, (dialog.top + dialog.bottom) / 2, "Centred down")
            val close = onNodeWithContentDescription(CLOSE).getBoundsInRoot()
            assertEquals(48.dp, close.right - close.left, "Close is 48dp on a $windowSize window")
        }
    }

    @Test
    fun theTitleRowAndContentSitInsideTheSixteenPadding() = runComposeUiTest {
        setContent { Themed { Dialog() } }
        val dialog = dialogBounds()
        val title = rel(dialog, textBounds(TITLE))
        val close = rel(dialog, onNodeWithContentDescription(CLOSE).getBoundsInRoot())
        val body = rel(dialog, boundsOf(BODY))
        val width = dialog.right - dialog.left

        assertEquals(DpRect(width - 64.dp, 16.dp, width - 16.dp, 64.dp), close, "Close: 16dp in from the top and end")
        assertEquals(16.dp, title.left, "The title's start")
        assertEquals((close.top + close.bottom) / 2, (title.top + title.bottom) / 2, "The title is centred on Close")
        assertTrue(title.right <= close.left - 16.dp, "The title ends 16dp before Close")
        assertEquals(DpRect(16.dp, close.bottom + 8.dp, width - 16.dp, body.bottom), body, "The content")
        assertEquals(dialog.bottom - dialog.top - 16.dp, body.bottom, "16dp under the content")
    }

    @Test
    fun rightToLeftCloseIsAtTheLeft() = runComposeUiTest {
        setContent { Themed(language = AppLanguage.Arabic) { Dialog() } }
        val dialog = dialogBounds()
        val close = rel(dialog, onNodeWithContentDescription(CLOSE).getBoundsInRoot())
        val title = rel(dialog, textBounds(TITLE))

        assertEquals(16.dp, close.left, "Close is 16dp from the left")
        assertEquals(dialog.right - dialog.left - 16.dp, title.right, "The title starts at the right")
    }

    @Test
    fun itIsSurfaceContainerLowWithRoundedCorners() = runComposeUiTest {
        setContent { Themed { Dialog() } }
        val colors = AppThemeSpec.light.colors
        val pixels = dialog().captureToImage().toPixelMap()

        val fill = pixels[pixels.width / 2, pixels.height - 2]
        assertTrue(fill.isNear(colors.surfaceContainerLow, FILL_TOLERANCE), "Fill")
        val right = pixels.width - 2
        val bottom = pixels.height - 2
        for ((x, y) in listOf(1 to 1, right to 1, 1 to bottom, right to bottom)) {
            val corner = pixels[x, y]
            assertFalse(corner.isNear(colors.surfaceContainerLow, FILL_TOLERANCE), "The corner at $x, $y is rounded")
        }
        // Through the middle of the pixel row 1.5dp under the top edge, a 32dp corner (`extraLargeIncreased`) starts
        // its fill 32 - sqrt(32² - 30.5²), about 22.3dp in, and the first fully filled pixel is at 24 (a 28dp corner
        // gives 21, 16dp gives 11).
        val scale = pixels.width / 480f
        val row = (scale * 1.5f).toInt()
        val start = (0 until pixels.width).first { x ->
            pixels[x, row].isNear(colors.surfaceContainerLow, FILL_TOLERANCE)
        }
        assertEquals(24f, start / scale, 1f, "The corner's radius is 32dp")
    }

    @Test
    fun atTwiceTheFontSizeTheTitleIsNotCut() = runComposeUiTest {
        setContent { Themed(fontScale = 2f) { Dialog(title = LONG_LABEL) } }

        assertFalse(layoutOf(LONG_LABEL).hasVisualOverflow, "The title wraps")
        val close = onNodeWithContentDescription(CLOSE).getBoundsInRoot()
        assertTrue(textBounds(LONG_LABEL).right <= close.left, "The title stays clear of Close")
    }

    /** Material's dialog box, which carries the pane title. */
    private fun ComposeUiTest.dialog() = onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.PaneTitle))

    private fun ComposeUiTest.dialogBounds(): DpRect = dialog().getBoundsInRoot()

    private fun ComposeUiTest.boundsOf(tag: String): DpRect =
        onNodeWithTag(tag, useUnmergedTree = true).getBoundsInRoot()

    private fun ComposeUiTest.textBounds(text: String): DpRect =
        onNodeWithText(text, useUnmergedTree = true).getBoundsInRoot()

    /** [part] relative to [dialog]'s top-left corner. */
    private fun rel(dialog: DpRect, part: DpRect): DpRect =
        DpRect(part.left - dialog.left, part.top - dialog.top, part.right - dialog.left, part.bottom - dialog.top)

    private fun ComposeUiTest.layoutOf(text: String): TextLayoutResult {
        val results = mutableListOf<TextLayoutResult>()
        onNodeWithText(text, useUnmergedTree = true).assert(
            SemanticsMatcher("lays out") { node ->
                node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(results) == true
            },
        )
        return results.first()
    }
}

/** The dialog with [title], a 120dp body and a Close that ends in [onDismiss]. */
@Composable
private fun Dialog(onDismiss: () -> Unit = {}, title: String = TITLE) {
    AppDialog(title = title, closeLabel = CLOSE, onDismissRequest = onDismiss) {
        Box(Modifier.fillMaxWidth().height(120.dp).testTag(BODY))
    }
}
