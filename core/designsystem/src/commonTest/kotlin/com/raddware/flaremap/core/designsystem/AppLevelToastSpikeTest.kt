package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

private const val WINDOW_SURFACE = "window"
private const val SHEET_SURFACE = "sheet"
private const val DIALOG_SURFACE = "dialog"
private const val MESSAGE = "Entry deleted"
private const val UNDO = "Undo"
private const val DISMISS = "Dismiss"
private const val FRAMES = 30
private const val HIDDEN = "hidden:"
private const val BOTTOM_PX = 16
private const val DRAG_PX = 150f

/**
 * The spike of A′ (ADR 0011, layer amendment, "Option A′ spiked"; owner, 2026-12-17): the one app-level list of toasts
 * drawn by every open surface (the window, each sheet and dialog) in a popup that takes no focus, pinned to the same
 * window coordinates; only the topmost surface shows it, decided in the draw phase, so the hand-off from one surface
 * to the next happens in one frame with no frame showing none or two. Test-only sketch: the toasts are `AppToast`
 * cards and [Surfaces] stands for the slot the plan would build.
 */
@OptIn(ExperimentalMaterial3Api::class)
class AppLevelToastSpikeTest {
    @Test
    fun theToastKeepsItsWindowPlaceThroughASheetADialogAndTheirClosing() = runComposeUiTest {
        val app = App()
        setContent { Themed { app.Content() } }

        val start = shownBounds(app)
        for (change in listOf(
            { app.sheet = true },
            { app.dialog = true },
            { app.dialog = false },
            { app.sheet = false },
        )) {
            change()
            waitForIdle()
            assertEquals(start, shownBounds(app), "Shown by the ${app.surfaces.top}, in the same place")
        }
    }

    @Test
    fun whileTheSheetIsDraggedTheToastStaysPut() = runComposeUiTest {
        val app = App()
        app.sheet = true
        setContent { Themed { app.Content() } }
        waitForIdle()
        val toast = shownBounds(app)
        val sheetTop = sheetTop()

        sheet().performTouchInput {
            down(Offset(centerX, 8f))
            moveBy(Offset(0f, DRAG_PX))
        }
        waitForIdle()
        assertNotEquals(sheetTop, sheetTop(), "The sheet follows the finger")
        assertEquals(toast, shownBounds(app), "The toast does not")
    }

    /** Every frame through the four changes, exactly one surface draws the toast: never none, never two. */
    @Test
    fun everyFrameExactlyOneSurfaceDrawsTheToast() = runComposeUiTest {
        val app = App()
        mainClock.autoAdvance = false
        setContent { Themed { app.Content() } }

        val frames = mutableListOf<List<String>>()
        // The window drew the toast when the content was set; each change below hands it on.
        val changes = listOf({ app.sheet = true }, { app.dialog = true }, { app.dialog = false }, { app.sheet = false })
        for (change in changes) {
            change()
            repeat(FRAMES) {
                app.drawn.clear()
                mainClock.advanceTimeByFrame()
                frames += app.drawn.toList()
            }
        }
        // A frame in which no toast drawing ran redrew nothing of the toasts, so the last one shown stays on screen.
        val redrawn = frames.filter { it.isNotEmpty() }
        val shown = redrawn.map { frame -> frame.filterNot { it.startsWith(HIDDEN) } }
        assertTrue(redrawn.size >= changes.size, "The test draws frames: $frames")
        assertTrue(shown.all { it.size == 1 }, "Every redrawn frame shows the toast once, never none or two: $redrawn")
        assertEquals(
            listOf(SHEET_SURFACE, DIALOG_SURFACE, SHEET_SURFACE, WINDOW_SURFACE),
            shown.map { it.single() }.fold(emptyList<String>()) { runs, s ->
                if (runs.lastOrNull() == s) runs else runs + s
            },
            "Handed from surface to surface in order",
        )
    }

    @Test
    fun overASheetTheToastsPopupTakesItsTapsAndTheSheetStaysOpen() = runComposeUiTest {
        val app = App()
        app.sheet = true
        setContent { Themed { app.Content() } }
        waitForIdle()

        onNode(hasText(UNDO) and hasAnyAncestor(hasTestTag(toastTag(SHEET_SURFACE)))).performClick()
        waitForIdle()
        assertEquals(1, app.undo)
        assertEquals(0, app.sheetDismissed)
    }

    /** Room (S604) can be measured inside the popup: its content is given the window's height. */
    @Test
    fun insideASurfacesPopupTheContentIsGivenTheWindowsHeight() = runComposeUiTest {
        var given = 0
        setContent {
            Themed {
                ModalDialogContainer(onDismissRequest = {}, modifier = Modifier.width(480.dp)) {
                    Box(Modifier.size(48.dp))
                    Popup(popupPositionProvider = PinnedBottom) {
                        Layout(content = {}) { _, constraints ->
                            given = constraints.maxHeight
                            layout(0, 0) {}
                        }
                    }
                }
            }
        }
        waitForIdle()
        val window = onNode(isDialog()).getBoundsInRoot()
        assertEquals(with(density) { (window.bottom - window.top).roundToPx() }, given)
    }
}

/** Material's sheet surface, which carries the pane title; it moves with the sheet. */
private fun ComposeUiTest.sheet() = onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.PaneTitle))

private fun ComposeUiTest.sheetTop() = sheet().getBoundsInRoot().top

/** The bounds of the toast the top surface shows. */
private fun ComposeUiTest.shownBounds(app: App) = onNodeWithTag(toastTag(app.surfaces.top)).getBoundsInRoot()

private fun toastTag(surface: String) = "toast.$surface"

/** The open surfaces, the window first; the last is on top. */
private class Surfaces {
    val open = mutableStateListOf(WINDOW_SURFACE)
    val top: String get() = open.last()
}

/** A window with a sheet and a dialog over it, each drawing the one toast as A′ does. */
@OptIn(ExperimentalMaterial3Api::class)
private class App {
    val surfaces = Surfaces()
    var sheet by mutableStateOf(false)
    var dialog by mutableStateOf(false)
    var undo = 0
    var sheetDismissed = 0

    /** The surfaces whose toast drawing ran in the last frame: those that drew it, and those that hid it. */
    val drawn = mutableListOf<String>()

    @Composable
    fun Content(modifier: Modifier = Modifier) {
        Box(modifier.fillMaxSize()) {
            Surface(WINDOW_SURFACE)
            if (sheet) {
                ModalSheetContainer(onDismissRequest = { sheetDismissed++ }, sheetState = rememberModalSheetState()) {
                    Column(Modifier.fillMaxWidth().padding(16.dp)) { Box(Modifier.size(200.dp)) }
                    Register(SHEET_SURFACE)
                    Surface(SHEET_SURFACE)
                    if (dialog) {
                        ModalDialogContainer(onDismissRequest = {}, modifier = Modifier.width(480.dp)) {
                            Box(Modifier.size(120.dp))
                            Register(DIALOG_SURFACE)
                            Surface(DIALOG_SURFACE)
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun Register(surface: String) {
        DisposableEffect(surface) {
            surfaces.open.add(surface)
            onDispose { surfaces.open.remove(surface) }
        }
    }

    /** The toast at the window's bottom, drawn only while [surface] is on top; decided when drawing. */
    @Composable
    private fun Surface(surface: String) {
        Popup(popupPositionProvider = PinnedBottom) {
            Box(
                Modifier
                    .testTag(toastTag(surface))
                    .drawWithContent {
                        if (surfaces.top == surface) {
                            drawn += surface
                            drawContent()
                        } else {
                            drawn += HIDDEN + surface
                        }
                    },
            ) {
                AppToast(
                    content = AppToastContent(
                        kind = AppToastKind.Undo,
                        message = MESSAGE,
                        action = AppToastAction(UNDO) { undo++ },
                        stays = true,
                    ),
                    close = AppToastClose(DISMISS) {},
                    modifier = Modifier.width(360.dp),
                )
            }
        }
    }
}

/** The window's bottom, centred, whatever surface composes the popup. */
private object PinnedBottom : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset = IntOffset(
        (windowSize.width - popupContentSize.width) / 2,
        windowSize.height - popupContentSize.height - BOTTOM_PX,
    )
}
