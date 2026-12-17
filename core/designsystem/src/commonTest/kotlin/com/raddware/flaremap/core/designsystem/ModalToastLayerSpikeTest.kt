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
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.swipeDown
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
import kotlin.test.assertTrue

private const val WINDOW = "window"
private const val FIRST = "first"
private const val SECOND = "second"
private const val MESSAGE = "Entry deleted"
private const val UNDO = "Undo"
private const val DISMISS = "Dismiss"

/**
 * The spike of ADR 0011's layer amendment (S537, S650): what Compose's own layers do with a toast drawn by a Material
 * sheet or dialog, on the canvas-layers scene that desktop uses by default and that these tests run on. Nothing here
 * is production code: the toasts are `AppToast` cards placed by hand, and [TopLayer] is a sketch of the slot the
 * amendment proposes. Android's dialog windows and iOS's layer views are read in the sources, not run
 * (`UNVERIFIED.md`).
 */
@OptIn(ExperimentalMaterial3Api::class)
class ModalToastLayerSpikeTest {
    @Test
    fun aPopupComposedInsideTheDialogTakesItsTapsAndTheDialogStaysOpen() = runComposeUiTest {
        val taps = Taps()
        setContent { Themed { Window { DialogWithToast(taps, toastInDialog = true) } } }

        onNodeWithText(UNDO).performClick()
        onNodeWithContentDescription(DISMISS).performClick()
        assertEquals(1, taps.undo, "Undo, at the window's bottom, outside the dialog's own bounds")
        assertEquals(1, taps.close, "Close")
        assertEquals(0, taps.dismissed, "A tap on the toast is not a tap on the scrim")

        onNodeWithTag(FIRST).performClick()
        assertEquals(1, taps.first, "The dialog's own controls still take taps")
        onNodeWithTag(WINDOW).performTouchInput { click(Offset(8f, 8f)) }
        assertEquals(1, taps.dismissed, "A tap on the scrim outside both still closes the dialog")
    }

    /** The control: the same toast in the window's own content, under the dialog's scrim, as the app draws it today. */
    @Test
    fun aPopupComposedInTheWindowBeforeTheDialogIsUnderItsScrim() = runComposeUiTest {
        val taps = Taps()
        var open by mutableStateOf(false)
        setContent {
            Themed {
                Window {
                    ToastAtWindowBottom(taps)
                    if (open) DialogWithToast(taps, toastInDialog = false)
                }
            }
        }
        open = true
        waitForIdle()

        onNodeWithText(UNDO).performClick()
        assertEquals(0, taps.undo, "The toast does not get the tap")
        assertEquals(1, taps.dismissed, "The scrim gets it and the dialog closes")
    }

    /** Why the amendment's popup is as large as the stack and no larger: a popup takes every tap inside its bounds. */
    @Test
    fun aPopupThatFillsTheWindowTakesTheDialogsTapsToo() = runComposeUiTest {
        val taps = Taps()
        setContent {
            Themed {
                Window {
                    ModalDialogContainer(onDismissRequest = { taps.dismissed++ }, modifier = Modifier.width(480.dp)) {
                        Column(Modifier.padding(16.dp)) { Control(FIRST) { taps.first++ } }
                        Popup(popupPositionProvider = WindowBottom) { Box(Modifier.fillMaxSize()) }
                    }
                }
            }
        }

        onNodeWithTag(FIRST).performClick()
        assertEquals(0, taps.first, "The dialog's control is under the popup's bounds")
        assertEquals(0, taps.dismissed, "Nor does the scrim see the tap")
    }

    /**
     * S601: the dialog keeps the keyboard. Keys go to the dialog's layer, the one focused layer, wherever they are
     * sent: Tab stays in the dialog and Enter never reaches the toast. Found by the spike: the popup has its own focus
     * owner, and a tap on a toast's control focuses that control there while the dialog's control stays focused too;
     * the toast's own focus report (17-b4) would then read it as focused (S652).
     */
    @Test
    fun overADialogKeysStayInTheDialogButATapFocusesTheControlInThePopup() = runComposeUiTest {
        val taps = Taps()
        setContent { Themed { Window { DialogWithToast(taps, toastInDialog = true) } } }

        onNodeWithTag(FIRST).requestFocus()
        onNodeWithText(UNDO).assertIsNotFocused()
        onNodeWithText(UNDO).performClick()
        onNodeWithTag(FIRST).assertIsFocused()
        onNodeWithText(UNDO).assertIsFocused()

        onNodeWithTag(FIRST).performKeyInput { pressKey(Key.Tab) }
        onNodeWithTag(SECOND).assertIsFocused()
        onNodeWithTag(SECOND).performKeyInput { pressKey(Key.Tab) }
        onNodeWithTag(FIRST).assertIsFocused()
        onNodeWithText(UNDO).performKeyInput { pressKey(Key.Enter) }
        assertEquals(1, taps.undo, "Only the tap acted; Enter, sent to the toast's node, went to the dialog")
    }

    @Test
    fun overASheetTheToastIsPartOfTheSheetAndATapOnItLeavesTheSheetOpen() = runComposeUiTest {
        val taps = Taps()
        setContent { Themed { Window { SheetWithToast(taps) } } }

        onNodeWithText(UNDO).performClick()
        onNodeWithContentDescription(DISMISS).performClick()
        waitForIdle()
        assertEquals(1, taps.undo)
        assertEquals(1, taps.close)
        assertEquals(0, taps.dismissed, "The toast's taps do not reach the scrim")
    }

    /** Over a sheet the keyboard reaches the toast: it comes after the sheet's own controls. */
    @Test
    fun overASheetTabGoesFromTheSheetsControlsToTheToast() = runComposeUiTest {
        val taps = Taps()
        setContent { Themed { Window { SheetWithToast(taps) } } }

        onNodeWithTag(SECOND).requestFocus()
        onNodeWithTag(SECOND).performKeyInput { pressKey(Key.Tab) }
        onNodeWithText(UNDO).assertIsFocused()
    }

    /**
     * Found by the spike: in the modal scenes the form sits in a box that turns an Escape key press nothing used into a
     * back (ADR 0004), and the toast closes on the key's release. A toast inside that box closes the form with it.
     * Desktop's window does the same for an Escape press nothing used (`ComposeSceneMediator`); see the next test.
     */
    @Test
    fun escapeOnAToastInsideTheFormsEscapeBoxAlsoClosesTheSheet() = runComposeUiTest {
        val taps = Taps()
        setContent { Themed { Window { SheetWithToast(taps, toastInsideEscapeBox = true) } } }

        onNodeWithContentDescription(DISMISS).requestFocus()
        onNodeWithContentDescription(DISMISS).performKeyInput { pressKey(Key.Escape) }
        waitForIdle()
        assertEquals(1, taps.close, "The toast closes on the key's release")
        assertEquals(1, taps.dismissed, "The key's press went on as a back, and the sheet closed")
    }

    /**
     * Beside the box the test's sheet stays open, but only because a test has no window: the key's press leaves the
     * sheet's layer unused, and desktop's window turns an unused Escape press into a back (`ComposeSceneMediator`), so
     * in a window the sheet would close here too. The card uses only the release.
     */
    @Test
    fun escapeOnAToastBesideTheFormsEscapeBoxStillLeavesThePressUnused() = runComposeUiTest {
        val taps = Taps()
        setContent { Themed { Window { SheetWithToast(taps, toastInsideEscapeBox = false) } } }

        onNodeWithContentDescription(DISMISS).requestFocus()
        onNodeWithContentDescription(DISMISS).performKeyInput { pressKey(Key.Escape) }
        waitForIdle()
        assertEquals(1, taps.close)
        assertEquals(1, taps.unusedEscapes, "The press reached the top of the sheet's content unused")
    }

    /** The card's swipe is sideways, so a drag down that starts on a toast inside the sheet drags the sheet. */
    @Test
    fun aDragDownThatStartsOnAToastInTheSheetDragsTheSheet() = runComposeUiTest {
        val taps = Taps()
        setContent { Themed { Window { SheetWithToast(taps) } } }

        onNodeWithText(MESSAGE).performTouchInput { swipeDown(startY = centerY, endY = centerY + DRAG_PX) }
        waitForIdle()
        assertEquals(1, taps.dismissed, "The sheet followed the drag and closed")
    }

    /** S652: a popup whose content takes no focus still passes the tap on, and leaves nothing focused. */
    @Test
    fun overADialogAToastThatTakesNoFocusStillTakesItsTap() = runComposeUiTest {
        val taps = Taps()
        setContent {
            Themed {
                Window {
                    ModalDialogContainer(onDismissRequest = { taps.dismissed++ }, modifier = Modifier.width(480.dp)) {
                        Column(Modifier.padding(16.dp)) { Control(FIRST) { taps.first++ } }
                        Popup(popupPositionProvider = WindowBottom) {
                            Box(Modifier.focusProperties { canFocus = false }) { Toast(taps) }
                        }
                    }
                }
            }
        }

        onNodeWithText(UNDO).performClick()
        assertEquals(1, taps.undo)
        assertEquals(0, taps.dismissed)
        onNodeWithText(UNDO).assertIsNotFocused()
    }

    /**
     * `AppToastHost` as it is fills its parent: laid over a sheet's form it stretches the sheet to its top stop. It
     * still reports room there, since the sheet gives it a bounded height.
     */
    @Test
    fun theHostAsItIsStretchesTheSheetItIsLaidOver() = runComposeUiTest {
        val rooms = mutableListOf<Boolean>()
        var withHost by mutableStateOf(false)
        setContent {
            Themed {
                ModalSheetContainer(onDismissRequest = {}, sheetState = rememberModalSheetState()) {
                    Box(Modifier.fillMaxWidth()) {
                        Box(Modifier.padding(16.dp).size(200.dp))
                        if (withHost) {
                            val stack =
                                AppToastStack(listOf(1L), key = { it }, count = 1, onRoom = { _, f -> rooms += f })
                            ToastHostLayout(stack, ToastPlacement(), ToastInsets()) { Toast(Taps()) }
                        }
                    }
                }
            }
        }
        val short = sheetTop()
        withHost = true
        waitForIdle()

        assertTrue(short > SHEET_TOP_STOP, "Without the host the sheet is as tall as its form")
        assertEquals(SHEET_TOP_STOP, sheetTop(), "With it the sheet reaches its top stop")
        assertEquals(listOf(true), rooms.distinct(), "Room is reported")
    }

    /**
     * Option C on desktop's scene: one host in a window-level top layer (a popup composed in the window's content),
     * attached again each time a modal opens or closes, so it is always the last layer. Over a dialog it then takes
     * its taps as the popup inside the dialog does (finding 1); without being attached again it is under the scrim
     * (the control test above).
     */
    @Test
    fun optionCATopLayerAttachedAgainAfterTheDialogIsAboveIt() = runComposeUiTest {
        val taps = Taps()
        val top = TopLayer()
        var open by mutableStateOf(false)
        setContent {
            Themed {
                Window {
                    key(top.open.size) { ToastAtWindowBottom(taps) }
                    if (open) {
                        ModalDialogContainer(
                            onDismissRequest = { taps.dismissed++ },
                            modifier = Modifier.width(480.dp),
                        ) {
                            Column(Modifier.padding(16.dp)) { Control(FIRST) { taps.first++ } }
                            Register(top, DIALOG_LAYER)
                        }
                    }
                }
            }
        }
        open = true
        waitForIdle()

        onNodeWithText(UNDO).performClick()
        assertEquals(1, taps.undo, "The top layer, attached after the dialog, takes the tap")
        assertEquals(0, taps.dismissed)
        onNodeWithTag(WINDOW).performTouchInput { click(Offset(8f, 8f)) }
        assertEquals(1, taps.dismissed, "A tap outside it still reaches the scrim")
    }

    /** Option C over a sheet: the top layer is above the sheet, at the window's bottom, not inside the sheet. */
    @Test
    fun optionCOverASheetTheTopLayerSitsOverTheSheetsBottom() = runComposeUiTest {
        val taps = Taps()
        val top = TopLayer()
        var open by mutableStateOf(false)
        setContent {
            Themed {
                Window {
                    key(top.open.size) { ToastAtWindowBottom(taps) }
                    if (open) {
                        ModalSheetContainer(
                            onDismissRequest = { taps.dismissed++ },
                            sheetState = rememberModalSheetState(),
                        ) {
                            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                                Box(Modifier.size(160.dp))
                                Control(FIRST) { taps.first++ }
                            }
                            Register(top, SHEET_LAYER)
                        }
                    }
                }
            }
        }
        open = true
        waitForIdle()

        onNodeWithText(UNDO).performClick()
        assertEquals(1, taps.undo)
        assertEquals(0, taps.dismissed)
        val toast = onNodeWithText(MESSAGE).getBoundsInRoot()
        val button = onNodeWithTag(FIRST).getBoundsInRoot()
        assertTrue(toast.bottom > button.top, "It covers the sheet's bottom row, where the hand-off puts the buttons")
    }

    /**
     * Option C's layer takes no keys: with no modal open, Tab from the window's content never reaches a toast in it,
     * where today's host, drawn in the window's content, is in the Tab order (stack rule 15).
     */
    @Test
    fun optionCTheTopLayerIsOutOfTheTabOrderEvenWithNoModal() = runComposeUiTest {
        val taps = Taps()
        setContent {
            Themed {
                Window {
                    Column {
                        Control(FIRST) {}
                        Control(SECOND) {}
                    }
                    ToastAtWindowBottom(taps)
                }
            }
        }

        onNodeWithTag(FIRST).requestFocus()
        repeat(TABS) { onNodeWithTag(WINDOW).performKeyInput { pressKey(Key.Tab) } }
        onNodeWithText(UNDO).assertIsNotFocused()
        onNodeWithContentDescription(DISMISS).assertIsNotFocused()
    }

    /** Option C attaching its layer again: frame by frame through a sheet and a dialog over it, one host throughout. */
    @Test
    fun optionCAttachingTheTopLayerAgainLeavesNoFrameWithoutTheHost() = runComposeUiTest {
        val top = TopLayer()
        val hosts = HostCount()
        var sheet by mutableStateOf(false)
        var dialog by mutableStateOf(false)
        mainClock.autoAdvance = false
        setContent {
            Themed {
                Window {
                    key(top.open.size) { Popup(popupPositionProvider = WindowBottom) { CountedHost(hosts, WINDOW) } }
                    if (sheet) {
                        ModalSheetContainer(onDismissRequest = {}, sheetState = rememberModalSheetState()) {
                            Box(Modifier.fillMaxWidth().size(200.dp)) {
                                Register(top, SHEET_LAYER)
                                if (dialog) {
                                    ModalDialogContainer(onDismissRequest = {}, modifier = Modifier.width(480.dp)) {
                                        Register(top, DIALOG_LAYER)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        for (change in listOf({ sheet = true }, { dialog = true }, { dialog = false }, { sheet = false })) {
            change()
            repeat(FRAMES) {
                mainClock.advanceTimeByFrame()
                hosts.frame()
            }
        }
        assertEquals(1, hosts.most, "Never two")
        assertEquals(0, hosts.emptyFrames, "Never none")
    }

    /**
     * The slot the amendment proposes, sketched: only the topmost open modal draws the host, and the window draws it
     * when none is open. Frame by frame, through a sheet, a dialog over it, and both closing, at most one host exists,
     * and the frames with none are counted.
     */
    @Test
    fun onlyTheTopmostModalDrawsTheHostAndNeverTwoAtOnce() = runComposeUiTest {
        val taps = Taps()
        val top = TopLayer()
        val hosts = HostCount()
        var sheet by mutableStateOf(false)
        var dialog by mutableStateOf(false)
        mainClock.autoAdvance = false
        setContent {
            Themed {
                Window {
                    if (top.open.isEmpty()) CountedHost(hosts, WINDOW)
                    if (sheet) {
                        ModalSheetContainer(onDismissRequest = {}, sheetState = rememberModalSheetState()) {
                            Box(Modifier.fillMaxWidth().size(200.dp)) {
                                LayerSlot(top, SHEET_LAYER) { CountedHost(hosts, SHEET_LAYER) }
                                if (dialog) {
                                    ModalDialogContainer(onDismissRequest = {}, modifier = Modifier.width(480.dp)) {
                                        Control(FIRST) { taps.first++ }
                                        LayerSlot(top, DIALOG_LAYER) { CountedHost(hosts, DIALOG_LAYER) }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Returns the frames in which no host was composed.
        fun step(change: () -> Unit, expected: String): Int {
            val before = hosts.emptyFrames
            change()
            repeat(FRAMES) {
                mainClock.advanceTimeByFrame()
                hosts.frame()
            }
            assertEquals(listOf(expected), hosts.alive, "The host ends in the $expected")
            return hosts.emptyFrames - before
        }
        assertEquals(0, step({}, WINDOW))
        assertEquals(0, step({ sheet = true }, SHEET_LAYER), "Opening: the window's host stays until the sheet's comes")
        assertEquals(0, step({ dialog = true }, DIALOG_LAYER), "The same for a dialog over the sheet")
        assertEquals(1, step({ dialog = false }, SHEET_LAYER), "Closing: one frame with no host")
        assertEquals(1, step({ sheet = false }, WINDOW), "The same when the sheet closes")
        assertEquals(1, hosts.most, "Never two hosts at once")
    }
}

private const val SHEET_LAYER = "sheet"
private const val DIALOG_LAYER = "dialog"
private const val FRAMES = 30
private const val DRAG_PX = 1500f
private const val TABS = 4

/** The sheet's top edge at its highest: 40dp below the window's top (`AppBottomSheet`). */
private val SHEET_TOP_STOP = 40.dp

/** The top edge of Material's sheet surface, which carries the pane title. */
private fun ComposeUiTest.sheetTop() =
    onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.PaneTitle)).getBoundsInRoot().top

/** What the taps reached. */
private class Taps {
    var undo = 0
    var close = 0
    var first = 0
    var dismissed = 0

    /** Escape presses that reached the top of a sheet's content unused. */
    var unusedEscapes = 0
}

@Composable
private fun Window(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().testTag(WINDOW)) { content() }
}

/** A focusable, clickable square, as a dialog's button is. */
@Composable
private fun Control(tag: String, onClick: () -> Unit) {
    Box(Modifier.size(48.dp).testTag(tag).clickable(onClick = onClick))
}

@Composable
private fun Toast(taps: Taps) {
    AppToast(
        content = AppToastContent(
            kind = AppToastKind.Undo,
            message = MESSAGE,
            action = AppToastAction(UNDO) { taps.undo++ },
            stays = true,
        ),
        close = AppToastClose(DISMISS) { taps.close++ },
        modifier = Modifier.width(360.dp),
    )
}

/** Places a popup at the window's bottom, centred, 16dp up: outside the dialog that composes it. */
private object WindowBottom : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset = IntOffset(
        (windowSize.width - popupContentSize.width) / 2,
        windowSize.height - popupContentSize.height - BOTTOM_MARGIN_PX,
    )
}

private const val BOTTOM_MARGIN_PX = 16

@Composable
private fun ToastAtWindowBottom(taps: Taps) {
    Popup(popupPositionProvider = WindowBottom) { Toast(taps) }
}

/** A dialog with two controls; with [toastInDialog] it composes the toast's popup inside its own content. */
@Composable
private fun DialogWithToast(taps: Taps, toastInDialog: Boolean) {
    ModalDialogContainer(onDismissRequest = { taps.dismissed++ }, modifier = Modifier.width(480.dp)) {
        Column(Modifier.padding(16.dp)) {
            Control(FIRST) { taps.first++ }
            Control(SECOND) {}
        }
        if (toastInDialog) ToastAtWindowBottom(taps)
    }
}

/**
 * A sheet whose form sits in the modal scenes' Escape box (`AppModalSceneStrategy`), with the toast laid over the form
 * at the sheet's bottom: inside that box, or beside it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SheetWithToast(taps: Taps, toastInsideEscapeBox: Boolean = false) {
    ModalSheetContainer(onDismissRequest = { taps.dismissed++ }, sheetState = rememberModalSheetState()) {
        Box(
            Modifier.fillMaxWidth().onKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown && event.key == Key.Escape) taps.unusedEscapes++
                false
            },
        ) {
            Box(Modifier.onKeyEvent(rememberBackOnEscape(enabled = true))) {
                Column(Modifier.fillMaxWidth().padding(16.dp)) {
                    Control(FIRST) { taps.first++ }
                    Control(SECOND) {}
                    Box(Modifier.size(160.dp))
                }
                if (toastInsideEscapeBox) {
                    Box(Modifier.matchParentSize(), contentAlignment = Alignment.BottomCenter) { Toast(taps) }
                }
            }
            if (!toastInsideEscapeBox) {
                Box(Modifier.matchParentSize(), contentAlignment = Alignment.BottomCenter) { Toast(taps) }
            }
        }
    }
}

/** The open modals, in the order they opened; the last is on top. */
private class TopLayer {
    val open = mutableStateListOf<String>()
}

/** Registers [layer] while it is composed, and draws [content] only while it is the top one. */
@Composable
private fun LayerSlot(top: TopLayer, layer: String, content: @Composable () -> Unit) {
    DisposableEffect(layer) {
        top.open.add(layer)
        onDispose { top.open.remove(layer) }
    }
    if (top.open.lastOrNull() == layer) content()
}

/** Registers [layer] as open while it is composed, without drawing anything. */
@Composable
private fun Register(top: TopLayer, layer: String) {
    DisposableEffect(layer) {
        top.open.add(layer)
        onDispose { top.open.remove(layer) }
    }
}

/** The hosts alive at the end of each frame. */
private class HostCount {
    val alive = mutableListOf<String>()
    var most = 0
    var emptyFrames = 0

    fun frame() {
        most = maxOf(most, alive.size)
        if (alive.isEmpty()) emptyFrames++
    }
}

@Composable
private fun CountedHost(hosts: HostCount, layer: String) {
    DisposableEffect(layer) {
        hosts.alive.add(layer)
        onDispose { hosts.alive.remove(layer) }
    }
}
