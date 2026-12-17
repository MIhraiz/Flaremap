package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

private const val MESSAGE = "Entry deleted"
private const val UNDO = "Undo"
private const val DISMISS = "Dismiss"
private const val FIRST = "first"
private const val SECOND = "second"
private const val SHEET_FIRST = "sheet first"
private const val SHEET_SECOND = "sheet second"
private const val MENU_FIRST = "menu first"
private const val MENU_SECOND = "menu second"
private const val MENU_LAST = "menu last"

/** Enough rows that the menu scrolls and covers the window, the toast's place included. */
private const val MENU_ROWS = 30

/** The depth of a dialog opened in a sheet, and of its content. */
private const val DIALOG_DEPTH = 2

/** Deeper than any sheet or dialog the tests open. */
private const val COVER_DEPTH = 99
private const val FRAMES = 30
private const val DRAG_PX = 150f

/** How far below the window's top edge the tap beside the toast lands, centred: on the scrim, clear of the toast. */
private const val BESIDE_PX = 10f

/** [LayerApp.changes]' index of the dialog closing. */
private const val CLOSE_DIALOG = 2

/** The frames a closing dialog's exit takes on desktop (`Dialog.skiko.kt`, about 130 ms at 60 frames a second). */
private const val DIALOG_EXIT_FRAMES = 10

/** Fewer colours than this in the message's bounds: no text is drawn there, only a plain surface or scrim. */
private const val TEXT_COLOURS = 8

/**
 * The window's toast layer (ADR 0011, layer amendment, as accepted: option A′, S656): every open surface draws the one
 * stack, only the topmost shows it, in the window's place, and the hidden copies are out of the semantics tree and
 * report no room. Converted from the spikes of 2026-12-17 (`ModalToastLayerSpikeTest`, `AppLevelToastSpikeTest`).
 */
@OptIn(ExperimentalMaterial3Api::class)
class ToastLayerTest {
    @Test
    fun theToastKeepsItsPlaceThroughASheetADialogAndTheirClosing() = runComposeUiTest {
        val app = LayerApp()
        setContent { Themed { app.Content() } }
        waitForIdle()

        val start = onNodeWithText(MESSAGE).inWindow()
        for ((index, change) in app.changes.withIndex()) {
            change()
            waitForIdle()
            assertEquals(app.sheet, isInPopup(), "Change $index: shown by the top surface's popup while one is open")
            assertEquals(start, onNodeWithText(MESSAGE).inWindow(), "Change $index: shown in the same place")
        }
    }

    /** One copy is in the semantics tree at a time: screen readers find the toast once (S656). */
    @Test
    fun theHiddenCopiesAreOutOfTheSemanticsTree() = runComposeUiTest {
        val app = LayerApp()
        setContent { Themed { app.Content() } }
        waitForIdle()

        onAllNodesWithText(MESSAGE).assertCountEquals(1, "window")
        for ((index, change) in app.changes.withIndex()) {
            change()
            waitForIdle()
            onAllNodesWithText(MESSAGE).assertCountEquals(1, "after change $index")
        }
    }

    @Test
    fun whileTheSheetIsDraggedTheToastStaysPut() = runComposeUiTest {
        val app = LayerApp()
        app.sheet = true
        setContent { Themed { app.Content() } }
        waitForIdle()
        val toast = onNodeWithText(MESSAGE).inWindow()
        val sheetTop = sheet().inWindow().top

        sheet().performTouchInput {
            down(Offset(centerX, 8f))
            moveBy(Offset(0f, DRAG_PX))
        }
        waitForIdle()
        assertNotEquals(sheetTop, sheet().inWindow().top, "The sheet follows the finger")
        assertTrue(isInPopup(), "Shown by the sheet")
        assertEquals(toast, onNodeWithText(MESSAGE).inWindow(), "The toast does not")
    }

    /**
     * Frame by frame through the sheet and the dialog opening and closing, the toast's message looks on screen as it
     * did in the window before: never missing, never under a scrim or a sheet, and never moved (S656, S660). The one
     * exception is the platform's: a closing dialog fades its scrim out over everything below it, the toast included,
     * for its exit (S661); the message is still drawn, in its place.
     */
    @Test
    fun inEveryFrameTheToastLooksAsItDidInTheWindow() = runComposeUiTest {
        val app = LayerApp()
        setContent { Themed { app.Content() } }
        waitForIdle()
        val message = onNodeWithText(MESSAGE, useUnmergedTree = true).fetchSemanticsNode().boundsInWindow
        val before = pixels(message)
        mainClock.autoAdvance = false

        for ((index, change) in app.changes.withIndex()) {
            change()
            repeat(FRAMES) { frame ->
                mainClock.advanceTimeByFrame()
                val now = pixels(message)
                if (index == CLOSE_DIALOG && frame < DIALOG_EXIT_FRAMES) {
                    assertTrue(now.distinct().size >= TEXT_COLOURS, "Change $index, frame $frame: the message is drawn")
                } else {
                    assertTrue(before.contentEquals(now), "Change $index, frame $frame")
                }
            }
        }
    }

    @Test
    fun overASheetATapOnTheToastActsAndTheSheetStaysOpen() = runComposeUiTest {
        val app = LayerApp()
        app.sheet = true
        setContent { Themed { app.Content() } }
        waitForIdle()

        onNodeWithText(UNDO).performClick()
        waitForIdle()
        assertEquals(1, app.undo)
        assertEquals(0, app.sheetDismissed)
        onNodeWithText(UNDO).assertIsNotFocused()
    }

    /** Over a dialog a tap on the toast acts and leaves nothing focused (S659); the dialog stays open. */
    @Test
    fun overADialogATapOnTheToastActsAndTakesNoFocus() = runComposeUiTest {
        val app = LayerApp()
        app.sheet = true
        setContent { Themed { app.Content() } }
        waitForIdle()
        app.dialog = true
        waitForIdle()

        onNodeWithText(UNDO).performClick()
        waitForIdle()
        assertEquals(1, app.undo)
        assertEquals(0, app.dialogDismissed)
        onNodeWithText(UNDO).assertIsNotFocused()
    }

    /** S659: while a dialog is open, Tab goes round its own controls and never reaches the toast. */
    @Test
    fun overADialogTabNeverReachesTheToast() = runComposeUiTest {
        val app = LayerApp()
        app.sheet = true
        setContent { Themed { app.Content() } }
        waitForIdle()
        app.dialog = true
        waitForIdle()

        onNodeWithTag(FIRST).requestFocus()
        repeat(4) {
            onNode(isFocused()).performKeyInput { pressKey(Key.Tab) }
            waitForIdle()
            onNodeWithText(UNDO).assertIsNotFocused()
        }
        onNodeWithTag(FIRST).requestFocus().assertIsFocused()
    }

    /** Room (S604) is the window's copy's to measure: every report comes from the window's layout, none from a copy. */
    @Test
    fun aSurfacesCopyReportsNoRoom() = runComposeUiTest {
        val app = LayerApp()
        app.sheet = true
        setContent { Themed { app.Content() } }
        waitForIdle()
        app.dialog = true
        waitForIdle()
        assertTrue(app.rooms.isNotEmpty(), "The window's copy reported room")
        app.rooms.clear()

        app.toasts = listOf(1L, 2L)
        waitForIdle()
        assertTrue(app.rooms.isNotEmpty(), "The window's copy reported the new stack")
        assertTrue(app.rooms.all { it }, "Each made while the window's host was laid out: ${app.rooms}")
    }

    /**
     * PROC-08: a sheet and the dialog in it composed in the same pass (as after an Android activity is recreated).
     * The dialog's copy takes a tap on the toast, and the depth wiring is in place: the sheet's content reads the
     * layer one level deeper, so the dialog's surface is the top at depth 2, and the dialog's content reads depth 2, so
     * a surface opened in it would be deeper still.
     */
    @Test
    fun aDialogOpenedInTheSamePassAsItsSheetShowsTheToasts() = runComposeUiTest {
        val app = LayerApp()
        app.sheet = true
        app.dialog = true
        setContent { Themed { app.Content() } }
        waitForIdle()

        assertEquals(DIALOG_DEPTH, app.layer?.top?.depth, "The dialog's surface is the top, two levels deep")
        assertEquals(DIALOG_DEPTH, app.dialogContentDepth, "The dialog's content reads the layer at its own depth")
        onNodeWithText(UNDO).performClick()
        waitForIdle()
        assertEquals(1, app.undo, "The dialog's copy took the tap")
        assertEquals(0, app.dialogDismissed)
    }

    /** A tap beside the toast still reaches the dialog's scrim and closes it: the copy is only the stack's size. */
    @Test
    fun aTapBesideTheToastStillClosesTheDialog() = runComposeUiTest {
        val app = LayerApp()
        app.sheet = true
        setContent { Themed { app.Content() } }
        waitForIdle()
        app.dialog = true
        waitForIdle()

        onAllNodes(isRoot()).onFirst().performTouchInput { click(Offset(centerX, BESIDE_PX)) }
        waitForIdle()
        assertEquals(1, app.dialogDismissed)
        assertEquals(0, app.undo)
    }

    /** The same over a sheet: a tap on its scrim, beside the toast, closes it. */
    @Test
    fun aTapBesideTheToastStillClosesTheSheet() = runComposeUiTest {
        val app = LayerApp()
        app.sheet = true
        setContent { Themed { app.Content() } }
        waitForIdle()

        onAllNodes(isRoot()).onFirst().performTouchInput { click(Offset(centerX, BESIDE_PX)) }
        waitForIdle()
        assertEquals(1, app.sheetDismissed)
        assertEquals(0, app.undo)
    }

    /** S659: while a sheet is open, Tab goes round its own controls and never reaches the toast. */
    @Test
    fun overASheetTabNeverReachesTheToast() = runComposeUiTest {
        val app = LayerApp()
        app.sheet = true
        setContent { Themed { app.Content() } }
        waitForIdle()

        onNodeWithTag(SHEET_FIRST).requestFocus()
        repeat(4) {
            onNode(isFocused()).performKeyInput { pressKey(Key.Tab) }
            waitForIdle()
            onNodeWithText(UNDO).assertIsNotFocused()
        }
    }

    /** S664: focus requested in the toast over a sheet is cleared, so it holds no pause. */
    @Test
    fun overASheetFocusThatLandsInTheToastIsCleared() = runComposeUiTest {
        val app = LayerApp()
        app.sheet = true
        setContent { Themed { app.Content() } }
        waitForIdle()

        onNodeWithText(UNDO).requestFocus()
        waitForIdle()
        onNodeWithText(UNDO).assertIsNotFocused()
    }

    /** A hidden window copy draws nothing: with every copy hidden, no message is on screen where the toast was. */
    @Test
    fun aHiddenWindowCopyDrawsNothing() = runComposeUiTest {
        val app = LayerApp()
        setContent { Themed { app.Content() } }
        waitForIdle()
        val message = onNodeWithText(MESSAGE, useUnmergedTree = true).fetchSemanticsNode().boundsInWindow
        assertTrue(pixels(message).distinct().size >= TEXT_COLOURS, "Drawn while shown")

        app.covered = true
        waitForIdle()
        assertTrue(pixels(message).distinct().size < TEXT_COLOURS, "Nothing drawn while hidden")
    }

    /** A hidden sheet copy draws nothing either: the sheet's own surface is all that shows where the toast was. */
    @Test
    fun aHiddenSheetCopyDrawsNothing() = runComposeUiTest {
        val app = LayerApp()
        app.sheet = true
        setContent { Themed { app.Content() } }
        waitForIdle()
        val message = onNodeWithText(MESSAGE).fetchSemanticsNode().boundsInWindow
        assertTrue(isInPopup(), "Shown by the sheet")
        assertTrue(pixels(message).distinct().size >= TEXT_COLOURS, "Drawn while shown")

        app.covered = true
        waitForIdle()
        assertTrue(pixels(message).distinct().size < TEXT_COLOURS, "Nothing drawn while hidden")
    }

    /**
     * S660 with real composition: a surface whose copy has not drawn (here, never placed) leaves the window's copy
     * showing the toast, in place.
     */
    @Test
    fun aSurfaceWhoseCopyHasNotDrawnLeavesTheWindowsToastShown() = runComposeUiTest {
        val app = LayerApp()
        setContent { Themed { app.Content() } }
        waitForIdle()
        val message = onNodeWithText(MESSAGE, useUnmergedTree = true).fetchSemanticsNode().boundsInWindow
        val before = pixels(message)

        app.unplacedSurface = true
        waitForIdle()
        assertTrue(before.contentEquals(pixels(message)), "The window's toast is still drawn")
        assertEquals(false, isInPopup(), "and is the one in the semantics tree")
    }

    /** ADR 0004, amendment of 2026-12-17, section 8: a menu is a surface of the layer. */
    @Test
    fun whileAMenuIsOpenItShowsTheToastInItsPlace() = runComposeUiTest {
        val app = LayerApp()
        setContent { Themed { app.Content() } }
        waitForIdle()
        val start = onNodeWithText(MESSAGE).inWindow()

        app.menu = true
        waitForIdle()
        assertTrue(isInPopup(), "Shown by the menu's copy")
        assertEquals(start, onNodeWithText(MESSAGE).inWindow(), "In the same place")
        onAllNodesWithText(MESSAGE).assertCountEquals(1, "with the menu open")

        app.menu = false
        waitForIdle()
        assertEquals(false, isInPopup(), "Shown by the window again")
        assertEquals(start, onNodeWithText(MESSAGE).inWindow(), "In the same place")
    }

    /** Frame by frame through a menu opening and closing, the toast looks as it did, drawn once in every frame. */
    @Test
    fun inEveryFrameOfAMenuTheToastLooksAsItDidInTheWindow() = runComposeUiTest {
        val app = LayerApp()
        setContent { Themed { app.Content() } }
        waitForIdle()
        val message = onNodeWithText(MESSAGE, useUnmergedTree = true).fetchSemanticsNode().boundsInWindow
        val before = pixels(message)
        mainClock.autoAdvance = false

        for ((index, change) in listOf({ app.menu = true }, { app.menu = false }).withIndex()) {
            change()
            repeat(FRAMES) { frame ->
                mainClock.advanceTimeByFrame()
                assertTrue(before.contentEquals(pixels(message)), "Change $index, frame $frame")
            }
        }
    }

    @Test
    fun overAMenuATapOnTheToastActsAndTheMenuStaysOpen() = runComposeUiTest {
        val app = LayerApp()
        app.menu = true
        setContent { Themed { app.Content() } }
        waitForIdle()

        onNodeWithText(UNDO).performClick()
        waitForIdle()
        assertEquals(1, app.undo)
        assertEquals(0, app.menuDismissed, "The menu was not asked to close")
        onNodeWithTag(MENU_FIRST).assertExists()
    }

    /** A menu opened over a dialog, as deep as the dialog, shows the toasts: the last opened of two as deep. */
    @Test
    fun aMenuOverADialogShowsTheToasts() = runComposeUiTest {
        val app = LayerApp()
        setContent { Themed { app.Content() } }
        waitForIdle()
        app.windowDialog = true
        waitForIdle()
        val dialogs = app.layer?.top

        app.menu = true
        waitForIdle()
        val top = assertNotNull(app.layer?.top, "The menu's surface is the top")
        assertTrue(top !== dialogs, "The menu's surface is the top")
        assertEquals(1, top.depth, "As deep as the dialog")
        onNodeWithText(UNDO).performClick()
        waitForIdle()
        assertEquals(1, app.undo)
        assertEquals(0, app.menuDismissed)
    }

    /** A dialog opened from a menu's content is a level deeper, so it shows the toasts whatever order they open in. */
    @Test
    fun aDialogOpenedFromAMenuShowsTheToasts() = runComposeUiTest {
        val app = LayerApp()
        app.menu = true
        app.dialogInMenu = true
        setContent { Themed { app.Content() } }
        waitForIdle()

        assertEquals(1, app.menuContentDepth, "The menu's content reads the layer one level deeper")
        assertEquals(DIALOG_DEPTH, app.layer?.top?.depth, "The dialog's surface is the top, two levels deep")
    }

    /** The copy sits inside the menu's scrolling rows; scrolling them moves its anchor, never the toast. */
    @Test
    fun scrollingTheMenusRowsLeavesTheToastWhereItIs() = runComposeUiTest {
        val app = LayerApp()
        setContent { Themed { app.Content() } }
        waitForIdle()
        val start = onNodeWithText(MESSAGE).inWindow()
        app.manyMenuRows = true
        app.menu = true
        waitForIdle()
        assertTrue(isInPopup(), "Shown by the menu's copy")

        onNodeWithTag(MENU_LAST).performScrollTo()
        waitForIdle()
        assertEquals(start, onNodeWithText(MESSAGE).inWindow(), "The toast did not move")
        assertTrue(isInPopup(), "Still shown by the menu's copy")
    }

    /** S720: while a menu is open, Tab goes round its rows and never reaches the toast. */
    @Test
    fun overAMenuTabNeverReachesTheToast() = runComposeUiTest {
        val app = LayerApp()
        app.menu = true
        setContent { Themed { app.Content() } }
        waitForIdle()

        onNodeWithTag(MENU_FIRST).requestFocus()
        repeat(4) {
            onNode(isFocused()).performKeyInput { pressKey(Key.Tab) }
            waitForIdle()
            onNodeWithText(UNDO).assertIsNotFocused()
        }
    }

    /** PROC-08: the deeper surface is on top whatever order the two open in; as deep, the last opened. */
    @Test
    fun theDeeperSurfaceIsOnTopWhateverOrderTheyOpenIn() {
        val layer = ToastLayer()
        val dialog = ToastSurface(depth = 2).apply { ready = true }
        val sheet = ToastSurface(depth = 1).apply { ready = true }
        val second = ToastSurface(depth = 2).apply { ready = true }

        layer.open(dialog)
        layer.open(sheet)
        assertSame(dialog, layer.top, "The dialog in the sheet, opened first")
        layer.open(second)
        assertSame(second, layer.top, "As deep: the last opened")
    }

    /**
     * S660: an open sheet or dialog shows the toasts only once its copy has drawn, so the window's copy stays on screen
     * until the one above it is (on Android a popup's window draws its first frame later than the window under it).
     */
    @Test
    fun aSurfaceShowsTheToastsOnlyOnceItsCopyHasDrawn() {
        val layer = ToastLayer()
        val sheet = ToastSurface()
        val dialog = ToastSurface()

        layer.open(sheet)
        assertNull(layer.top, "The window shows them until the sheet's copy has drawn")
        sheet.ready = true
        assertSame(sheet, layer.top)
        layer.open(dialog)
        assertSame(sheet, layer.top, "The sheet shows them until the dialog's copy has drawn")
        dialog.ready = true
        assertSame(dialog, layer.top)
        layer.close(dialog)
        assertSame(sheet, layer.top)
        layer.close(sheet)
        assertNull(layer.top)
    }

    /**
     * The popup's place in its own window's coordinates: on Android a dialog's window is centred and smaller than the
     * screen, so its anchor on the screen is not its place in its window.
     */
    @Test
    fun aPopupTakesTheWindowsPlaceWhereverItsOwnWindowStarts() {
        val place = ToastPlace(bottomLeft = Offset(100f, 900f), width = 400)
        val anchorBounds = IntRect(left = 20, top = 300, right = 420, bottom = 500)
        val anchorOnScreen = Offset(60f, 500f)

        val offset = toastPopupOffset(place, anchorBounds, anchorOnScreen, height = 80)

        assertEquals(IntOffset(20 + 40, 300 + 400 - 80), offset)
    }
}

private fun androidx.compose.ui.test.SemanticsNodeInteractionCollection.assertCountEquals(count: Int, step: String) =
    assertEquals(count, fetchSemanticsNodes().size, "Copies in the semantics tree, $step")

/** The window's pixels in [area], as the screen shows them with every layer drawn. */
private fun ComposeUiTest.pixels(area: Rect): IntArray {
    val image = onAllNodes(isRoot()).onFirst().captureToImage().toPixelMap(
        startX = area.left.toInt(),
        startY = area.top.toInt(),
        width = area.width.toInt(),
        height = area.height.toInt(),
    )
    return IntArray(image.width * image.height) { image[it % image.width, it / image.width].toArgb() }
}

/** Whether the toast shown is a surface's copy, in its popup. */
private fun ComposeUiTest.isInPopup() =
    onAllNodes(hasText(MESSAGE) and hasAnyAncestor(isPopup())).fetchSemanticsNodes().isNotEmpty()

/** The node's bounds in the window, which every layer shares. */
private fun SemanticsNodeInteraction.inWindow() = fetchSemanticsNode().boundsInWindow

/** Material's sheet surface, which carries the pane title; it moves with the sheet. */
private fun ComposeUiTest.sheet() = onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.PaneTitle))

/** A window in a toast layer, with a sheet and a dialog over the sheet, and the window's host drawing an undo toast. */
@OptIn(ExperimentalMaterial3Api::class)
private class LayerApp {
    var sheet by mutableStateOf(false)
    var dialog by mutableStateOf(false)
    var toasts by mutableStateOf(listOf(1L))
    var undo = 0
    var sheetDismissed = 0
    var dialogDismissed = 0

    /** A menu at the window's top-start, a dialog at the window's level, and a dialog opened from the menu. */
    var menu by mutableStateOf(false)
    var windowDialog by mutableStateOf(false)
    var dialogInMenu by mutableStateOf(false)
    var manyMenuRows by mutableStateOf(false)
    var menuDismissed = 0

    /** How deep the menu's own content reads the layer. */
    var menuContentDepth: Int? = null

    /** For each room report, whether it was made while the window's host was laid out. */
    val rooms = mutableListOf<Boolean>()
    private var inWindowLayout = false

    /** A surface above all others that shows the toasts but draws no copy, so every copy here is hidden. */
    var covered by mutableStateOf(false)

    /** A surface whose copy is composed but never placed, so it never draws. */
    var unplacedSurface by mutableStateOf(false)

    @Composable
    private fun Cover() {
        val nest = LocalAppToastLayer.current
        DisposableEffect(nest) {
            val cover = ToastSurface(depth = COVER_DEPTH).apply { ready = true }
            nest?.layer?.open(cover)
            onDispose { nest?.layer?.close(cover) }
        }
    }

    @Composable
    private fun UnplacedSurface() {
        Layout(content = { ToastSurfaceCopy() }) { measurables, constraints ->
            measurables.forEach { it.measure(constraints) }
            layout(0, 0) {}
        }
    }

    /** Open the sheet, the dialog over it, then close them again. */
    val changes = listOf({ sheet = true }, { dialog = true }, { dialog = false }, { sheet = false })

    /** The layer, read through its local as [Cover] does. */
    var layer: ToastLayer? = null

    /** How deep the dialog's own content reads the layer. */
    var dialogContentDepth: Int? = null

    @Composable
    fun Content(modifier: Modifier = Modifier) {
        AppToastLayer {
            layer = LocalAppToastLayer.current?.layer
            Box(modifier.fillMaxSize()) {
                if (sheet) {
                    val state = rememberModalSheetState()
                    ModalSheetContainer(onDismissRequest = { sheetDismissed++ }, sheetState = state) {
                        Column(Modifier.fillMaxWidth().padding(16.dp)) {
                            Control(SHEET_FIRST)
                            Control(SHEET_SECOND)
                            Box(Modifier.size(104.dp))
                        }
                        if (dialog) {
                            ModalDialogContainer(onDismissRequest = { dialogDismissed++ }, Modifier.width(480.dp)) {
                                dialogContentDepth = LocalAppToastLayer.current?.depth
                                Column(Modifier.padding(16.dp)) {
                                    Control(FIRST)
                                    Control(SECOND)
                                }
                            }
                        }
                    }
                }
                if (windowDialog) {
                    ModalDialogContainer(onDismissRequest = {}, Modifier.width(480.dp)) { Control(FIRST) }
                }
                Box { Menu() }
                if (covered) Cover()
                if (unplacedSurface) UnplacedSurface()
                val stack = AppToastStack(toasts, key = { it }, onRoom = { _, _ -> rooms += inWindowLayout })
                AppToastHost(stack, Modifier.whileMeasured { inWindowLayout = it }) { id -> Toast(id) }
            }
        }
    }

    @Composable
    private fun Menu() {
        ModalMenuContainer(expanded = menu, onDismissRequest = { menuDismissed++ }) {
            menuContentDepth = LocalAppToastLayer.current?.depth
            Control(MENU_FIRST)
            Control(MENU_SECOND)
            if (manyMenuRows) {
                repeat(MENU_ROWS) { Box(Modifier.size(48.dp)) }
                Box(Modifier.size(48.dp).testTag(MENU_LAST))
            }
            if (dialogInMenu) {
                ModalDialogContainer(onDismissRequest = {}, Modifier.width(480.dp)) { Control(SECOND) }
            }
        }
    }

    @Composable
    private fun Toast(id: Long) {
        AppToast(
            content = AppToastContent(
                kind = AppToastKind.Undo,
                message = if (id == 1L) MESSAGE else "$MESSAGE $id",
                action = AppToastAction(if (id == 1L) UNDO else "$UNDO $id") { undo++ },
                stays = true,
            ),
            close = AppToastClose(DISMISS) {},
        )
    }
}

/** A focusable, clickable square, as a dialog's button is. */
@Composable
private fun Control(tag: String) {
    Box(Modifier.size(48.dp).testTag(tag).clickable {})
}

/** Tells [measuring] when the host's measuring starts and ends. */
private fun Modifier.whileMeasured(measuring: (Boolean) -> Unit) = this.then(
    Modifier.layout { measurable, constraints ->
        measuring(true)
        val placeable = measurable.measure(constraints)
        measuring(false)
        layout(placeable.width, placeable.height) { placeable.place(0, 0) }
    },
)
