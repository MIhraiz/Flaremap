package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import com.raddware.flaremap.core.localization.AppLanguage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val BANNER = "banner"
private const val ACTION = "action"
private const val BODY = "body"
private const val BLOCK = "block"
private const val TITLE = "Something crashed"
private const val LINE = "IllegalStateException: sample failure"
private const val DISMISS = "Dismiss"
private const val CLOSE = "Close"
private const val MODAL_TITLE = "Crash record"
private const val TRACE_LABEL = "Stack trace"

/** The thumb is a flat fill, so only a close match is the thumb and not an edge of the text. */
private const val THUMB_TOLERANCE = 0.02f

private val NarrowBannerWidth = 400.dp
private val WideBannerWidth = 560.dp
private val BlockWidth = 328.dp

/** Many short lines: overflows down only. */
private val TallTrace = (1..40).joinToString("\n") { "line $it" }

/** Two lines, one far wider than the block: overflows across only. */
private val WideTrace = "first\n" + "x".repeat(200)

/**
 * The banner, the sheet, the dialog and the code block at Compact density (`DESIGN_SYSTEM.md` section 6.1; proof slice
 * `HANDOFF-21.md` 3.4, 3.5; `REVIEW.md` d40, d41): the sizes follow the density and nothing else moves (UI-09).
 */
class CompactOverlaysTest {
    @Test
    fun theTwoRowBannerHasTheCompactPaddingIconAndTargets() = runComposeUiTest {
        setContent { Themed(appDensity = AppDensity.Compact) { Banner(Modifier.width(NarrowBannerWidth)) } }
        val banner = boundsOf(BANNER)
        val icon = rel(banner, boundsOf(BANNER_ICON_TAG))
        val title = rel(banner, textBounds(TITLE))
        val line = rel(banner, textBounds(LINE))
        val dismiss = rel(banner, onNodeWithContentDescription(DISMISS).getBoundsInRoot())
        val action = rel(banner, boundsOf(ACTION))

        // Dismiss: a 36dp circle 8dp from the top and end edges, in a 40dp target.
        assertEquals(DpRect(NarrowBannerWidth - 44.dp, 8.dp, NarrowBannerWidth - 8.dp, 44.dp), dismiss, "Dismiss")
        // The padding is 12; the 20dp icon is centred on the title's first line, which is centred on Dismiss.
        assertEquals(DpRect(12.dp, 16.dp, 32.dp, 36.dp), icon, "The icon")
        assertEquals((dismiss.top + dismiss.bottom) / 2, title.top + 10.dp, "The first line is centred on Dismiss")
        assertEquals(44.dp, title.left, "The text starts 12dp after the icon")
        assertEquals(title.bottom, line.top, "The line is straight under the title")
        // The action: 6dp under the text, 40dp high, 12dp from the end; 12dp under it.
        assertEquals(line.bottom + 6.dp, action.top, "The action's top")
        assertEquals(40.dp, action.bottom - action.top, "The action's height")
        assertEquals(NarrowBannerWidth - 12.dp, action.right, "The action's end")
        assertEquals(banner.height - 12.dp, action.bottom, "The padding under the action")
    }

    @Test
    fun theOneRowBannerHasTheCompactGapsAndIsCentred() = runComposeUiTest {
        setContent {
            Themed(appDensity = AppDensity.Compact) {
                AppWindowSizeProvider(AppWindowSize.Expanded) { Banner(Modifier.width(WideBannerWidth)) }
            }
        }
        val banner = boundsOf(BANNER)
        val icon = rel(banner, boundsOf(BANNER_ICON_TAG))
        val title = rel(banner, textBounds(TITLE))
        val dismiss = rel(banner, onNodeWithContentDescription(DISMISS).getBoundsInRoot())
        val action = rel(banner, boundsOf(ACTION))
        val text = rel(banner, boundsOf(BANNER_TEXT_TAG))

        assertEquals(62.dp, banner.height, "12 above and below a 20dp title and an 18dp line")
        assertEquals(12.dp, icon.left, "The icon's start")
        assertEquals(44.dp, title.left, "The title's start")
        assertEquals(WideBannerWidth - 8.dp, dismiss.right, "Dismiss's circle is 8dp from the end")
        assertEquals(dismiss.left - 12.dp, action.right, "The action ends 12dp before Dismiss")
        assertEquals(action.left - 12.dp, text.right, "The text ends 12dp before the action")
        for ((name, part) in mapOf("icon" to icon, "action" to action, "dismiss" to dismiss)) {
            assertEquals(banner.height / 2, (part.top + part.bottom) / 2, "The $name is centred on the row")
        }
    }

    @Test
    fun withoutALineOrAnActionTheCompactBannerKeepsItsPaddingUnderDismiss() = runComposeUiTest {
        setContent {
            Themed(appDensity = AppDensity.Compact) {
                AppBanner(TITLE, AppBannerDismiss(DISMISS) {}, Modifier.testTag(BANNER))
            }
        }

        assertEquals(58.dp, boundsOf(BANNER).height, "6 above the 40dp target, 12 under it")
    }

    @Test
    fun theCompactSheetsCloseKeepsTheDefaultPlaceWithAFortyDpTarget() = runComposeUiTest {
        setContent { Themed(appDensity = AppDensity.Compact) { Sheet() } }
        val sheet = layerBounds()
        val title = rel(sheet, textBounds(MODAL_TITLE))
        val close = rel(sheet, onNodeWithContentDescription(CLOSE).getBoundsInRoot())
        val body = rel(sheet, boundsOf(BODY))
        val width = sheet.right - sheet.left

        // The circle is where Default's is (16dp from the end, under the 32dp handle area); the row is 40dp tall.
        assertEquals(DpRect(width - 52.dp, 32.dp, width - 16.dp, 68.dp), close, "Close")
        assertEquals(16.dp, title.left, "The title's start")
        assertEquals((close.top + close.bottom) / 2, (title.top + title.bottom) / 2, "The title is centred on Close")
        assertEquals(32.dp + 40.dp + 8.dp, body.top, "The content is 8dp under a 40dp row")
    }

    @Test
    fun theCompactDialogIs480WideWithTheSameCloseAndPadding() = runComposeUiTest {
        setContent { Themed(appDensity = AppDensity.Compact) { Dialog() } }
        val dialog = layerBounds()
        val title = rel(dialog, textBounds(MODAL_TITLE))
        val close = rel(dialog, onNodeWithContentDescription(CLOSE).getBoundsInRoot())
        val body = rel(dialog, boundsOf(BODY))
        val width = dialog.right - dialog.left

        assertEquals(480.dp, width, "480dp wide at Compact too (b7)")
        assertEquals(DpRect(width - 52.dp, 16.dp, width - 16.dp, 52.dp), close, "Close: a 36dp circle, 16dp in")
        assertEquals(16.dp, title.left, "The title's start")
        assertEquals((close.top + close.bottom) / 2, (title.top + title.bottom) / 2, "The title is centred on Close")
        assertEquals(16.dp + 40.dp + 8.dp, body.top, "The content is 8dp under a 40dp row")
    }

    @Test
    fun rightToLeftTheCompactDialogsCloseIsAtTheLeftFlushWithThePadding() = runComposeUiTest {
        setContent { Themed(appDensity = AppDensity.Compact, language = AppLanguage.Arabic) { Dialog() } }
        val dialog = layerBounds()
        val close = rel(dialog, onNodeWithContentDescription(CLOSE).getBoundsInRoot())

        assertEquals(DpRect(16.dp, 16.dp, 52.dp, 52.dp), close, "Close's circle is 16dp from the left")
    }

    @Test
    fun atCompactTheTraceShowsAVerticalBarOnTheRightOnlyWhileItOverflowsDown() = runComposeUiTest {
        setContent { Themed(appDensity = AppDensity.Compact) { Block(TallTrace) } }
        val pixels = onNodeWithTag(BLOCK).captureToImage().toPixelMap()
        val scale = pixels.width / BlockWidth.value
        val outline = AppThemeSpec.light.colors.outline

        val column = (BlockWidth.value - 7f) * scale
        val rows = (0 until pixels.height).filter { pixels[column.toInt(), it].isNear(outline, THUMB_TOLERANCE) }
        assertTrue(rows.isNotEmpty(), "A thumb is drawn, 6dp wide and 4dp from the right edge")
        assertEquals(8f, rows.first() / scale, 1f, "It starts 8dp down")
        assertTrue(rows.last() / scale < 208f - 8f, "and stops short of the end")
        val edge = ((BlockWidth.value - 2f) * scale).toInt()
        assertTrue(
            (0 until pixels.height).none { pixels[edge, it].isNear(outline, THUMB_TOLERANCE) },
            "Nothing is drawn in the 4dp edge",
        )
        val bottom = (pixels.height - 7 * scale).toInt()
        assertTrue(
            (0 until pixels.width).none { pixels[it, bottom].isNear(outline, THUMB_TOLERANCE) },
            "There is no bar across: nothing overflows across",
        )
    }

    @Test
    fun atCompactTheTraceShowsABarAcrossAtTheBottomWhenALineIsWide() = runComposeUiTest {
        setContent { Themed(appDensity = AppDensity.Compact) { Block(WideTrace) } }
        val pixels = onNodeWithTag(BLOCK).captureToImage().toPixelMap()
        val scale = pixels.width / BlockWidth.value
        val outline = AppThemeSpec.light.colors.outline

        val row = (pixels.height - 7 * scale).toInt()
        val columns = (0 until pixels.width).filter { pixels[it, row].isNear(outline, THUMB_TOLERANCE) }
        assertTrue(columns.isNotEmpty(), "A thumb is drawn along the bottom, 4dp up")
        assertEquals(8f, columns.first() / scale, 1f, "It starts 8dp in from the start")
    }

    @Test
    fun theThumbFollowsTheScrollAndDefaultDensityHasNoBar() {
        for (appDensity in AppDensity.entries) {
            runComposeUiTest {
                setContent { Themed(appDensity = appDensity) { Block(TallTrace) } }
                val outline = AppThemeSpec.light.colors.outline

                fun thumbTop(): Float? {
                    val pixels = onNodeWithTag(BLOCK).captureToImage().toPixelMap()
                    val scale = pixels.width / BlockWidth.value
                    val column = ((BlockWidth.value - 7f) * scale).toInt()
                    val row =
                        (0 until pixels.height).firstOrNull { pixels[column, it].isNear(outline, THUMB_TOLERANCE) }
                    return row?.let { it / scale }
                }

                val before = thumbTop()
                onNodeWithTag(BLOCK).performTouchInput { swipeUp() }
                waitForIdle()
                val after = thumbTop()
                if (appDensity == AppDensity.Compact) {
                    assertTrue(before != null && after != null && after > before, "Compact: $before then $after")
                } else {
                    assertEquals(null to null, before to after, "Default has no scroll bar (touch)")
                }
            }
        }
    }

    @Test
    fun aShortTraceHasNoBar() = runComposeUiTest {
        setContent { Themed(appDensity = AppDensity.Compact) { Block("first\nsecond") } }
        val pixels = onNodeWithTag(BLOCK).captureToImage().toPixelMap()

        assertFalse(anyOutline(pixels), "Nothing overflows, so no bar")
    }

    private fun anyOutline(pixels: PixelMap): Boolean {
        val outline: Color = AppThemeSpec.light.colors.outline
        return (pixels.width / 2 until pixels.width).any { x ->
            (0 until pixels.height).any { y -> pixels[x, y].isNear(outline, THUMB_TOLERANCE) }
        }
    }

    /** Material's sheet or dialog box, which carries the pane title. */
    private fun ComposeUiTest.layerBounds(): DpRect =
        onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.PaneTitle)).getBoundsInRoot()

    private fun ComposeUiTest.textBounds(text: String): DpRect =
        onNodeWithText(text, useUnmergedTree = true).getBoundsInRoot()

    private fun ComposeUiTest.boundsOf(tag: String): DpRect =
        onNodeWithTag(tag, useUnmergedTree = true).getUnclippedBoundsInRoot()

    /** [part] relative to [outer]'s top-left corner. */
    private fun rel(outer: DpRect, part: DpRect): DpRect =
        DpRect(part.left - outer.left, part.top - outer.top, part.right - outer.left, part.bottom - outer.top)

    private val DpRect.height: Dp get() = bottom - top
}

@Composable
private fun Banner(modifier: Modifier = Modifier) {
    AppBanner(
        title = TITLE,
        dismiss = AppBannerDismiss(DISMISS) {},
        modifier = modifier.testTag(BANNER),
        line = LINE,
        action = { OnCardAppButton("Details", onClick = {}, modifier = Modifier.testTag(ACTION)) },
    )
}

@Composable
private fun Sheet() {
    AppBottomSheet(title = MODAL_TITLE, closeLabel = CLOSE, onDismissRequest = {}) {
        Box(Modifier.fillMaxWidth().height(120.dp).testTag(BODY))
    }
}

@Composable
private fun Dialog() {
    AppDialog(title = MODAL_TITLE, closeLabel = CLOSE, onDismissRequest = {}) {
        Box(Modifier.fillMaxWidth().height(120.dp).testTag(BODY))
    }
}

@Composable
private fun Block(text: String) {
    AppCodeBlock(text, TRACE_LABEL, Modifier.width(BlockWidth).testTag(BLOCK))
}
