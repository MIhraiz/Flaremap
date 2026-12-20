package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.round
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties

/**
 * The window's one toast layer (ADR 0011, layer amendment, as accepted: option A′; owner, 2026-12-17, S656). Put
 * around the window's content, with the window's [AppToastHost] inside it, it lets every open sheet and dialog draw
 * the same toasts above its scrim, in the place they have in the window, so the toasts never move when a sheet or
 * dialog opens or closes, or while a sheet is dragged.
 *
 * Every open surface draws the stack: the window in its content, each sheet and dialog in a popup that takes no focus.
 * Only the topmost shows it, and that is decided when drawing, so no frame shows none. A sheet or dialog shows it from
 * the first time its popup has drawn, so the window's toasts stay on screen until the copy above them is (S660). The
 * copies below draw nothing, are out of the semantics tree and report no room; the window's copy alone measures room
 * (S604) and stays in the window's Tab order. Without a layer, the window's host draws as it always did and sheets
 * and dialogs draw no toasts.
 */
@Composable
public fun AppToastLayer(content: @Composable () -> Unit) {
    val nest = remember { ToastLayerNest(ToastLayer(), depth = 0) }
    CompositionLocalProvider(LocalAppToastLayer provides nest, content = content)
}

/** The layer [AppToastLayer] provides, with how deep in sheets and dialogs it is read; null outside one. */
internal val LocalAppToastLayer = staticCompositionLocalOf<ToastLayerNest?> { null }

/** The [layer], read [depth] sheets and dialogs deep: 0 in the window's content, 1 in a sheet's, 2 in its dialog's. */
@Immutable
internal class ToastLayerNest(val layer: ToastLayer, val depth: Int)

/**
 * Gives [content], a sheet's or dialog's own content, the layer one level deeper, so a sheet or dialog opened inside
 * it is above it whatever order the two are composed in (PROC-08).
 */
@Composable
internal fun ToastLayerNested(content: @Composable () -> Unit) {
    val nest = LocalAppToastLayer.current
    if (nest == null) {
        content()
    } else {
        val inner = remember(nest) { ToastLayerNest(nest.layer, nest.depth + 1) }
        CompositionLocalProvider(LocalAppToastLayer provides inner, content = content)
    }
}

/**
 * Keeps the sheets and dialogs of [content] above every other one, for a question about all that is open (ADR 0004,
 * amendment of 2026-12-20). Which of two is above is the order they opened in, and a window that is recreated or
 * resized opens its own again in any order; [content] is then composed anew, so it opens last. It is inside the
 * window's [AppToastLayer], and its sheets and dialogs show the toasts over all others.
 */
@Composable
public fun AppTopLayer(content: @Composable () -> Unit) {
    val layer = LocalAppToastLayer.current?.layer
    val nest = remember(layer) { layer?.let { ToastLayerNest(it, TOP_LAYER_DEPTH) } }
    CompositionLocalProvider(LocalAppToastLayer provides nest) { key(layer?.openedBelowTop) { content() } }
}

/** Deeper than sheets and dialogs are ever nested, for what [AppTopLayer] holds. */
private const val TOP_LAYER_DEPTH = 100

/** The open sheets and dialogs, and what the window's host published for them to draw. */
@Stable
internal class ToastLayer {
    private val surfaces = mutableStateListOf<ToastSurface>()

    /** How many surfaces have opened outside an [AppTopLayer], which composes its content anew for each. */
    var openedBelowTop by mutableIntStateOf(0)
        private set

    /** The window's stack, for a surface's copy to draw the same; null while the window has no host. */
    var stack: (@Composable () -> Unit)? by mutableStateOf(null)

    /** Where the window's toasts are on the screen; null until its host is placed. */
    var place: ToastPlace? by mutableStateOf(null)

    /**
     * The surface that shows the toasts: of those whose copy has drawn, the deepest, and of those as deep, the last
     * opened; null for the window. Depth, not the order the surfaces open in, puts a dialog above the sheet it is in
     * when both are composed in one pass.
     */
    val top: ToastSurface?
        get() = surfaces.withIndex()
            .filter { it.value.ready }
            .maxWithOrNull(compareBy({ it.value.depth }, { it.index }))
            ?.value

    fun open(surface: ToastSurface) {
        surfaces += surface
        if (surface.depth <= TOP_LAYER_DEPTH) openedBelowTop++
    }

    fun close(surface: ToastSurface) {
        surfaces -= surface
    }
}

/** One open sheet or dialog, [depth] sheets and dialogs deep (1 for one opened from the window's content). */
@Stable
internal class ToastSurface(val depth: Int = 1) {
    /** Its copy has drawn once; it can show the toasts from then on. */
    var ready by mutableStateOf(false)
}

/** The window's stack on the screen: its bottom left corner, in pixels, and its width. */
@Immutable
internal data class ToastPlace(val bottomLeft: Offset, val width: Int)

/** [local] on the screen, or in the window where the platform cannot tell the screen. */
internal fun LayoutCoordinates.onScreen(local: Offset = Offset.Zero): Offset =
    localToScreen(local).takeIf { it.isSpecified } ?: localToWindow(local)

/**
 * Where a surface's popup puts the stack, in the coordinates its own window gives [anchorBounds]: with the bottom left
 * corner at [place]'s, though the surface's window may not start where the app's does (a dialog's window on Android is
 * smaller than the screen and centred). [anchorOnScreen] is the popup's anchor on the screen; [height] is the stack's.
 */
internal fun toastPopupOffset(
    place: ToastPlace,
    anchorBounds: IntRect,
    anchorOnScreen: Offset,
    height: Int,
): IntOffset = anchorBounds.topLeft + (place.bottomLeft - anchorOnScreen).round() - IntOffset(0, height)

/** The window's copy's modifiers: [shown] on the stack, [place] where its own bounds are, inside its padding. */
internal class WindowToastCopy(val shown: Modifier, val place: Modifier)

/**
 * Publishes the window's [stack] to the layer, for the open surfaces to draw, and gives the window's copy its
 * modifiers. Under a sheet or dialog that shows the toasts the copy draws nothing and is out of the semantics tree, and
 * focus left in it is cleared, so its pause ends and the toast's time runs again (stack rule 5; S662). Outside a layer
 * the modifiers do nothing.
 */
@Composable
internal fun windowToastCopy(stack: @Composable () -> Unit): WindowToastCopy {
    val layer = LocalAppToastLayer.current?.layer ?: return WindowToastCopy(Modifier, Modifier)
    SideEffect { layer.stack = stack }
    DisposableEffect(layer) {
        onDispose {
            layer.stack = null
            layer.place = null
        }
    }
    val hidden = layer.top != null
    val focused = remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    if (hidden) {
        SideEffect { if (focused.value) focusManager.clearFocus(force = true) }
    }
    return WindowToastCopy(
        shown = Modifier
            .drawWithContent { if (layer.top == null) drawContent() }
            .onFocusChanged { focused.value = it.hasFocus }
            .then(if (hidden) Modifier.clearAndSetSemantics {} else Modifier),
        place = Modifier.onGloballyPositioned { coordinates ->
            layer.place = ToastPlace(
                bottomLeft = coordinates.onScreen(Offset(0f, coordinates.size.height.toFloat())),
                width = coordinates.size.width,
            )
        },
    )
}

/**
 * A sheet's or dialog's copy of the toasts, for [ModalSheetContainer] and [ModalDialogContainer] to compose inside
 * the surface, beside its content wrapped in [ToastLayerNested]. It registers the surface while composed, one level
 * deeper than where it is composed, and draws the window's stack in a popup that takes no focus,
 * the window's width, its bottom at the window's stack's bottom. Nothing outside an [AppToastLayer].
 */
@Composable
internal fun ToastSurfaceCopy(modifier: Modifier = Modifier) {
    val nest = LocalAppToastLayer.current ?: return
    val layer = nest.layer
    val surface = remember(nest) { ToastSurface(depth = nest.depth + 1) }
    DisposableEffect(layer, surface) {
        layer.open(surface)
        onDispose { layer.close(surface) }
    }
    val anchor = remember { mutableStateOf<Offset?>(null) }
    val stack = layer.stack
    Box(modifier.onGloballyPositioned { anchor.value = it.onScreen() }) {
        // Composed with the surface, not once the anchor is known: placed after the surface's own layout, the popup
        // can then draw in the surface's first frame.
        if (stack != null) {
            val position = remember(layer) { ToastPopupPosition(layer, anchor) }
            Popup(popupPositionProvider = position, properties = ToastPopupProperties) {
                SurfaceStack(layer, surface, stack, placed = { layer.place != null && anchor.value != null })
            }
        }
    }
}

/** No focus, nothing that closes it, and placed where the window's stack is even outside the surface's window. */
private val ToastPopupProperties = PopupProperties(
    focusable = false,
    dismissOnBackPress = false,
    dismissOnClickOutside = false,
    clippingEnabled = false,
)

/** [toastPopupOffset] with the layer's place and the anchor as they are when the popup is placed. */
private class ToastPopupPosition(private val layer: ToastLayer, private val anchor: MutableState<Offset?>) :
    PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val place = layer.place
        val anchorOnScreen = anchor.value
        return if (place != null && anchorOnScreen != null) {
            toastPopupOffset(place, anchorBounds, anchorOnScreen, popupContentSize.height)
        } else {
            anchorBounds.topLeft
        }
    }
}

/**
 * The stack in a surface's popup, at the window's stack's width. The popup takes no focus, so keys stay in the sheet
 * or dialog and Tab does not reach the toasts (S659), and focus that lands in it is cleared at once; it is shown only
 * while [surface] is the layer's top; hidden, it draws nothing and is out of the semantics tree. It draws nothing
 * until it is [placed] where the window's stack is.
 */
@Composable
private fun SurfaceStack(
    layer: ToastLayer,
    surface: ToastSurface,
    stack: @Composable () -> Unit,
    placed: () -> Boolean,
) {
    val shown = layer.top === surface
    val focusManager = LocalFocusManager.current
    Column(
        Modifier
            // Focus that lands here, from a request or a toast that ends handing it on, would hold the toast's pause
            // while keys cannot reach it (S664).
            .onFocusChanged { if (it.hasFocus) focusManager.clearFocus(force = true) }
            .drawWithContent {
                if (placed()) {
                    if (!surface.ready) surface.ready = true
                    if (layer.top === surface) drawContent()
                }
            }
            .then(if (shown) Modifier else Modifier.clearAndSetSemantics {})
            .layout { measurable, constraints ->
                val width = layer.place?.width ?: constraints.maxWidth
                val placeable = measurable.measure(
                    Constraints(minWidth = width, maxWidth = width, maxHeight = constraints.maxHeight),
                )
                layout(placeable.width, placeable.height) { placeable.place(0, 0) }
            },
    ) {
        stack()
    }
}
