package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.ResolvedTextDirection
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.raddware.flaremap.core.localization.AppLanguage
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val BLOCK = "block"
private const val LABEL = "Stack trace"
private val BlockWidth = 328.dp

/** A trace long and wide enough to scroll both ways. */
private val LongTrace = buildString {
    append("java.lang.IllegalStateException: sample failure")
    repeat(40) { append("\n    at example.alpha.First.one(First.kt:$it) in a frame long enough to run past the block") }
}

private const val SHORT_TRACE = "first\nsecond\nthird"

/** A trace whose first strong character is Arabic, as a masked message could be. */
private const val MIXED_TRACE = "نص IllegalStateException\nsecond"

/**
 * The code block (proof slice design c12, `HANDOFF.md` section 2.5; its cap is the owner's, `REVIEW.md` d31; built
 * from Material's `Surface` and `Text`, UI-17): A11Y-05, UI-05 and UI-15.
 */
class CodeBlockTest {
    @Test
    fun aLongTraceStopsAt208() = runComposeUiTest {
        setContent { Themed { Block(LongTrace) } }

        assertEquals(208.dp, height(boundsOf(BLOCK)), "12 lines of 16 and the 12dp padding (d31)")
    }

    @Test
    fun aShortTraceIsAsTallAsItsLinesAndPadding() = runComposeUiTest {
        setContent { Themed { Block(SHORT_TRACE) } }

        assertEquals(72.dp, height(boundsOf(BLOCK)), "Three 16dp lines and 12dp above and below")
    }

    @Test
    fun theTextIsMonospace12On16AndSits12In() = runComposeUiTest {
        setContent { Themed { Block(SHORT_TRACE) } }
        val block = boundsOf(BLOCK)
        val text = boundsOf(CODE_BLOCK_TEXT_TAG)
        val style = layout().layoutInput.style

        assertEquals(FontFamily.Monospace, style.fontFamily, "The platform's monospace")
        assertEquals(12.sp, style.fontSize, "12")
        assertEquals(16.sp, style.lineHeight, "16")
        assertEquals(block.left + 12.dp, text.left, "12dp in from the start")
        assertEquals(block.top + 12.dp, text.top, "12dp in from the top")
    }

    @Test
    fun longLinesDoNotWrapAndItScrollsBothWays() = runComposeUiTest {
        setContent { Themed { Block(LongTrace) } }
        val block = boundsOf(BLOCK)
        val before = boundsOf(CODE_BLOCK_TEXT_TAG)

        assertEquals(41, layout().lineCount, "One line per line of the trace")
        assertTrue(before.right > block.right, "A long line runs past the block")
        onNodeWithTag(BLOCK).performTouchInput { swipeLeft() }
        onNodeWithTag(BLOCK).performTouchInput { swipeUp() }
        val after = boundsOf(CODE_BLOCK_TEXT_TAG)
        assertTrue(after.left < before.left, "It scrolls across")
        assertTrue(after.top < before.top, "It scrolls down")
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun itIsATabStopThatScrollsFromTheKeyboard() = runComposeUiTest {
        setContent { Themed { Block(LongTrace) } }
        val before = boundsOf(CODE_BLOCK_TEXT_TAG)

        val trace = onNodeWithContentDescription(LABEL)
        trace.requestFocus().assertIsFocused()
        trace.performKeyInput { pressKey(Key.PageDown) }
        waitForIdle()
        val after = boundsOf(CODE_BLOCK_TEXT_TAG)
        assertTrue(after.top < before.top, "Page Down scrolls the trace, as Compose's scrollable does")
    }

    @Test
    fun itIsOneTabStopNamedByItsLabel() = runComposeUiTest {
        setContent { Themed { Block(SHORT_TRACE) } }

        val focusable = onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.RequestFocus)).fetchSemanticsNodes()
        assertEquals(1, focusable.size, "One tab stop")
        onNodeWithContentDescription(LABEL).assert(SemanticsMatcher.keyIsDefined(SemanticsActions.RequestFocus))
    }

    @Test
    fun focusDrawsTheRing() = runComposeUiTest {
        setContent {
            Themed {
                Box(Modifier.testTag(FRAME_TAG).background(AppTheme.colors.surface).padding(8.dp)) {
                    Block(SHORT_TRACE)
                }
            }
        }

        assertFalse(ringIsDrawn(BLOCK), "No ring before focus")
        onNodeWithContentDescription(LABEL).requestFocus()
        waitForIdle()
        assertTrue(ringIsDrawn(BLOCK), "The focus ring once focused")
    }

    @Test
    fun aStartPaddingFromTheCallerFollowsTheScreensDirection() = runComposeUiTest {
        setContent {
            Themed(language = AppLanguage.Arabic) {
                Box(Modifier.width(BlockWidth + 40.dp)) {
                    AppCodeBlock(SHORT_TRACE, LABEL, Modifier.padding(start = 40.dp).width(BlockWidth).testTag(BLOCK))
                }
            }
        }

        assertEquals(0.dp, boundsOf(BLOCK).left, "Right to left, the start padding is on the right")
    }

    @Test
    fun rightToLeftItStaysLeftToRight() = runComposeUiTest {
        setContent { Themed(language = AppLanguage.Arabic) { Block(MIXED_TRACE) } }
        val block = boundsOf(BLOCK)

        assertEquals(block.left + 12.dp, boundsOf(CODE_BLOCK_TEXT_TAG).left, "The text starts at the left")
        val direction = layout().getParagraphDirection(0)
        assertEquals(ResolvedTextDirection.Ltr, direction, "A line that starts in Arabic still reads left to right")
    }

    @Test
    fun atTwiceTheFontSizeTheCapHolds() = runComposeUiTest {
        setContent { Themed(fontScale = 2f) { Block(LongTrace) } }

        assertEquals(208.dp, height(boundsOf(BLOCK)), "The cap is in dp, so fewer, larger lines show")
        assertEquals(41, layout().lineCount, "The lines still do not wrap")
    }

    @Test
    fun itIsSurfaceContainerHighWithSmallCorners() = runComposeUiTest {
        setContent { Themed { Block(SHORT_TRACE) } }
        val colors = AppThemeSpec.light.colors
        val pixels = onNodeWithTag(BLOCK).captureToImage().toPixelMap()

        val fill = pixels[pixels.width - 4, pixels.height / 2]
        assertTrue(fill.isNear(colors.surfaceContainerHigh, FILL_TOLERANCE), "Fill: $fill")
        assertFalse(pixels[0, 0].isNear(colors.surfaceContainerHigh, FILL_TOLERANCE), "The corner is rounded")
        val scale = pixels.width / BlockWidth.value
        // 1.5dp down, an 8dp corner's fill starts about 3.3dp in (a 12dp one about 6.2dp in).
        val row = (scale * 1.5f).toInt()
        val fillStart = (0 until pixels.width).first {
            pixels[it, row].isNear(colors.surfaceContainerHigh, FILL_TOLERANCE)
        } / scale
        assertTrue(abs(fillStart - 3.3f) <= 1f, "The corner is `small`, 8dp: fill starts ${fillStart}dp in")
    }

    /** Where [tag] lies, scrolled or not, whether or not the block clips it. */
    private fun ComposeUiTest.boundsOf(tag: String): DpRect =
        onNodeWithTag(tag, useUnmergedTree = true).getUnclippedBoundsInRoot()

    private fun height(rect: DpRect) = rect.bottom - rect.top

    private fun ComposeUiTest.layout(): TextLayoutResult {
        val results = mutableListOf<TextLayoutResult>()
        onNodeWithTag(CODE_BLOCK_TEXT_TAG, useUnmergedTree = true).assert(
            SemanticsMatcher("lays out") { node ->
                node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(results) == true
            },
        )
        return results.first()
    }
}

@Composable
private fun Block(text: String) {
    AppCodeBlock(text, LABEL, Modifier.width(BlockWidth).testTag(BLOCK))
}
