package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import com.raddware.flaremap.core.localization.AppLanguage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val BODY = "body"
private const val TITLE = "Crash record"
private const val CLOSE = "Close"
private const val HANDLE = "Drag handle"

/** The scrim's opacity over the window (`DESIGN_SYSTEM.md` section 3.2). */
private const val LIGHT_SCRIM = 0.35f
private const val DARK_SCRIM = 0.55f

/**
 * The bottom sheet (proof slice design c11, `HANDOFF.md` section 2.5; Material's sheet, owner, 2026-12-04, UI-17;
 * values from the frames are `REVIEW.md` d21 onwards): A11Y-01, A11Y-03, UI-05, UI-09 and UI-15.
 */
class BottomSheetTest {
    @Test
    fun itHasATitleAndANamedCloseThatClosesIt() = runComposeUiTest {
        var dismissed = 0
        setContent { Themed { Sheet(onDismiss = { dismissed++ }) } }

        onNodeWithText(TITLE).assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
        onNodeWithContentDescription(CLOSE)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .performClick()
        waitForIdle()
        assertEquals(1, dismissed, "Close hides the sheet, then asks to dismiss it")
    }

    @Test
    fun closeIsThereAtEveryWindowSize() = runComposeUiTest {
        var size by mutableStateOf(AppWindowSize.Compact)
        setContent { Themed { AppWindowSizeProvider(size) { Sheet() } } }

        for (windowSize in AppWindowSize.entries) {
            size = windowSize
            waitForIdle()
            val close = onNodeWithContentDescription(CLOSE).getBoundsInRoot()
            assertEquals(48.dp, close.right - close.left, "Close is 48dp on a $windowSize window (n4)")
        }
    }

    @Test
    fun theTitleRowSitsUnderTheHandleWithCloseAtTheEnd() = runComposeUiTest {
        setContent { Themed { Sheet() } }
        val sheet = sheetBounds()
        val title = rel(sheet, textBounds(TITLE))
        val close = rel(sheet, onNodeWithContentDescription(CLOSE).getBoundsInRoot())
        val body = rel(sheet, boundsOf(BODY))
        val width = sheet.right - sheet.left

        // The handle area is 32dp: 12, the 4dp handle, 16 (d25); Close is 48dp, 16dp from the end (d22).
        assertEquals(DpRect(width - 64.dp, 32.dp, width - 16.dp, 80.dp), close, "Close")
        assertEquals(16.dp, title.left, "The title's start")
        assertEquals((close.top + close.bottom) / 2, (title.top + title.bottom) / 2, "The title is centred on Close")
        assertTrue(title.right <= close.left - 16.dp, "The title ends 16dp before Close (d23)")
        assertEquals(DpRect(16.dp, close.bottom + 8.dp, width - 16.dp, body.bottom), body, "The content (d24)")
        assertEquals(sheet.bottom - sheet.top - 16.dp, body.bottom, "16dp under the content")
    }

    @Test
    fun rightToLeftCloseIsAtTheLeft() = runComposeUiTest {
        setContent { Themed(language = AppLanguage.Arabic) { Sheet() } }
        val sheet = sheetBounds()
        val close = rel(sheet, onNodeWithContentDescription(CLOSE).getBoundsInRoot())
        val title = rel(sheet, textBounds(TITLE))

        assertEquals(16.dp, close.left, "Close is 16dp from the left")
        assertEquals(sheet.right - sheet.left - 16.dp, title.right, "The title starts at the right")
    }

    @Test
    fun aShortSheetMeetsTheWindowsBottomEdge() = runComposeUiTest {
        setContent { Themed { Sheet() } }

        val window = onNode(isDialog()).getBoundsInRoot()
        assertEquals(window.bottom, sheetBounds().bottom, "The sheet rests on the window's bottom edge")
        assertTrue(sheetBounds().top > window.top + 40.dp, "A short sheet is only as tall as its content")
    }

    @Test
    fun tallContentStopsFortyBelowTheWindowTop() = runComposeUiTest {
        setContent { Themed { Sheet(bodyHeight = 4000.dp) } }

        val window = onNode(isDialog()).getBoundsInRoot()
        assertEquals(window.top + 40.dp, sheetBounds().top, "The sheet stops 40dp below the window's top edge")
    }

    @Test
    fun itIsSurfaceContainerLowWithRoundedTopCorners() = runComposeUiTest {
        setContent { Themed { Sheet() } }
        val colors = AppThemeSpec.light.colors
        val pixels = sheet().captureToImage().toPixelMap()

        val fill = pixels[pixels.width / 2, pixels.height - 2]
        assertTrue(fill.isNear(colors.surfaceContainerLow, FILL_TOLERANCE), "Fill")
        assertFalse(pixels[1, 1].isNear(colors.surfaceContainerLow, FILL_TOLERANCE), "The top corner is rounded")
        assertTrue(
            pixels[pixels.width - 2, pixels.height - 2].isNear(colors.surfaceContainerLow, FILL_TOLERANCE),
            "The bottom corner is square",
        )
    }

    @Test
    fun theHandleIsOutlineVariant() = runComposeUiTest {
        setContent { Themed { Sheet() } }
        val pixels = sheet().captureToImage().toPixelMap()
        val scale = pixels.width / (sheetBounds().right - sheetBounds().left).value

        val handle = AppThemeSpec.light.colors.outlineVariant
        val column = (0 until pixels.height).filter { y -> pixels[pixels.width / 2, y].isNear(handle, FILL_TOLERANCE) }
        // 4dp of handle, 12dp under the sheet's top edge (d25).
        assertEquals(12f, column.first() / scale, 0.5f, "The handle's top")
        assertEquals(16f, (column.last() + 1) / scale, 0.5f, "The handle's bottom")
        val row = (0 until pixels.width).filter { x -> pixels[x, (scale * 14).toInt()].isNear(handle, FILL_TOLERANCE) }
        // Its rounded ends are antialiased, so a pixel at each end may miss the flat fill.
        assertEquals(36f, row.size / scale, 2f, "The handle is 36dp wide")
    }

    @Test
    fun theHandleKeepsMaterialsNameAndDismissAction() = runComposeUiTest {
        var dismissed = 0
        setContent { Themed { Sheet(onDismiss = { dismissed++ }) } }

        onNodeWithContentDescription(HANDLE)
            .assert(SemanticsMatcher.keyIsDefined(SemanticsActions.Dismiss))
            .performSemanticsAction(SemanticsActions.Dismiss)
        waitForIdle()
        assertEquals(1, dismissed, "The handle's dismiss action closes the sheet")
    }

    @Test
    fun theScrimIs35PercentInLightAnd55InDark() = runComposeUiTest {
        var dark by mutableStateOf(false)
        setContent { AppTheme(darkTheme = dark) { Sheet() } }

        for ((isDark, opacity) in listOf(false to LIGHT_SCRIM, true to DARK_SCRIM)) {
            dark = isDark
            waitForIdle()
            val palette = if (isDark) AppThemeSpec.dark else AppThemeSpec.light
            val window = onNode(isDialog()).captureToImage().toPixelMap()
            val expected = palette.colors.scrim.copy(alpha = opacity).compositeOver(Color.White)
            val drawn = window[window.width / 2, 2].compositeOver(Color.White)
            assertTrue(drawn.isNear(expected, EDGE_TOLERANCE), "The scrim at $opacity: $drawn")
        }
    }

    @Test
    fun draggingItDownClosesIt() = runComposeUiTest {
        var dismissed = 0
        setContent { Themed { Sheet(onDismiss = { dismissed++ }) } }

        sheet().performTouchInput { swipeDown(startY = top + 4f, endY = bottom + height) }
        waitForIdle()
        assertEquals(1, dismissed, "Dragging the sheet down dismisses it")
    }

    @Test
    fun atTwiceTheFontSizeTheTitleIsNotCut() = runComposeUiTest {
        setContent { Themed(fontScale = 2f) { Sheet(title = LONG_LABEL) } }

        assertFalse(layoutOf(LONG_LABEL).hasVisualOverflow, "The title wraps")
        val close = onNodeWithContentDescription(CLOSE).getBoundsInRoot()
        assertTrue(textBounds(LONG_LABEL).right <= close.left, "The title stays clear of Close")
    }

    /** Material's sheet surface, which carries the pane title; it moves with the sheet. */
    private fun ComposeUiTest.sheet() = onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.PaneTitle))

    private fun ComposeUiTest.sheetBounds(): DpRect = sheet().getBoundsInRoot()

    private fun ComposeUiTest.boundsOf(tag: String): DpRect =
        onNodeWithTag(tag, useUnmergedTree = true).getBoundsInRoot()

    private fun ComposeUiTest.textBounds(text: String): DpRect =
        onNodeWithText(text, useUnmergedTree = true).getBoundsInRoot()

    /** [part] relative to [sheet]'s top-left corner. */
    private fun rel(sheet: DpRect, part: DpRect): DpRect =
        DpRect(part.left - sheet.left, part.top - sheet.top, part.right - sheet.left, part.bottom - sheet.top)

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

/** The sheet with [title], a body [bodyHeight] tall and a Close that ends in [onDismiss]. */
@Composable
private fun Sheet(onDismiss: () -> Unit = {}, title: String = TITLE, bodyHeight: Dp = 120.dp) {
    AppBottomSheet(title = title, closeLabel = CLOSE, onDismissRequest = onDismiss) {
        Box(Modifier.fillMaxWidth().height(bodyHeight).testTag(BODY))
    }
}
