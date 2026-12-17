package com.raddware.flaremap.core.designsystem

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** How far a toast slides in and out (hand-off section 2.5). */
private val SlideDistance = 16.dp

/**
 * Where toasts sit, how wide they grow and how the stack moves (`DESIGN_SYSTEM.md` section 11; hand-off sections 2.3
 * and 2.5; 17-b10 with proof slice d21; 21-n8; ADR 0011, "toasts stack", rules 11 to 16). It fills its parent, which
 * is the window's content, and lets every touch outside the toasts reach what is behind. It never pushes content.
 * Inside an [AppToastLayer] an open sheet or dialog draws the same toasts above its scrim, in the same place, and
 * this copy then draws nothing and is out of the semantics tree (ADR 0011, layer amendment, as accepted, S656).
 *
 * [stack] holds the visible toasts in the order they were shown, the oldest first. They stack as a column of the same
 * cards (Material has no stack of cards, UI-17): the oldest at the bottom, at the place a single toast has, each newer
 * one 8dp above the one before. On a compact window a toast fills the width less 16dp on each side and the stack sits
 * 16dp above the system bar, or 8dp above the shell's floating navigation pill when [clearance] is given: the space
 * from the system bar to the top of the pill, which the shell knows (12 + 64 on a phone). On a wider window it is
 * centred in the content area beside the shell's rail, which takes [startInset] at the start (17-b10, S129), at most
 * [AppToastDefaults.MaxWidth] wide and 24dp from the bottom. An open keyboard lifts it to 8dp above the keyboard.
 *
 * A toast that becomes visible slides up 16dp and fades in at the top; one that ends slides down and fades out, and
 * the toasts above it move down to close the gap with the spatial motion. With reduced motion the two only fade and
 * the others take their new place at once (A11Y-06). The stack is drawn and read from the top: Tab and a screen
 * reader go from the newest to the oldest, and when the toast that holds focus ends, focus goes to the nearest toast
 * below that can take it, else the nearest above, else it leaves the stack. No toast takes focus by appearing.
 *
 * Each time it lays the stack out, and when the keyboard opens or closes, it calls [AppToastStack.onRoom] with the
 * stack's [AppToastStack.count] and whether the stack is no taller than half of the space between the top and bottom
 * insets, the keyboard included ([toastStackFits]), so the caller can tell a report for the current stack from one for
 * an older stack. [toast] draws one toast.
 */
@Composable
public fun <T : Any> AppToastHost(
    stack: AppToastStack<T>,
    modifier: Modifier = Modifier,
    clearance: Dp? = null,
    startInset: Dp? = null,
    toast: @Composable (T) -> Unit,
) {
    val insets = ToastInsets(
        navigationBar = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
        keyboard = WindowInsets.ime.asPaddingValues().calculateBottomPadding(),
        top = WindowInsets.safeDrawing.asPaddingValues().calculateTopPadding(),
    )
    ToastHostLayout(stack, ToastPlacement(clearance, startInset), insets, modifier, toast)
}

/** Where the shell's pill and rail leave the toasts their place: [AppToastHost]'s clearance and start inset. */
internal class ToastPlacement(val clearance: Dp? = null, val startInset: Dp? = null)

/** The window's insets the stack sits within: the system bar and the open keyboard at the bottom, and the top inset. */
internal data class ToastInsets(val navigationBar: Dp = 0.dp, val keyboard: Dp = 0.dp, val top: Dp = 0.dp) {
    /** The bottom inset: the open keyboard when it is taller than the system bar. */
    val bottom: Dp get() = maxOf(navigationBar, keyboard)
}

/** [AppToastHost] with its insets given, so a test can open and close the keyboard. */
@Composable
internal fun <T : Any> ToastHostLayout(
    stack: AppToastStack<T>,
    placement: ToastPlacement,
    insets: ToastInsets,
    modifier: Modifier = Modifier,
    toast: @Composable (T) -> Unit,
) {
    val spacing = AppTheme.spacing
    val bottom = toastBottomOffset(
        windowSize = AppTheme.windowSize,
        clearance = placement.clearance,
        navigationBar = insets.navigationBar,
        keyboard = insets.keyboard,
        spacing = spacing,
    )
    val gap = spacing.x2
    val current by rememberUpdatedState(stack)
    val currentInsets by rememberUpdatedState(insets)
    val copy = windowToastCopy { ToastStack(stack.toasts, stack.key, gap, toast) }
    Box(
        modifier.fillMaxSize().padding(start = placement.startInset ?: AppNavigationPillDefaults.None),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Column(
            modifier = Modifier
                .then(copy.shown)
                // Measures every layout, and reads the stack's count and the insets, so a new stack of the same height
                // and a keyboard that opens or closes are reported too.
                .layout { measurable, constraints ->
                    val placeable = measurable.measure(constraints)
                    if (constraints.hasBoundedHeight) {
                        val height = placeable.height - bottom.roundToPx()
                        val window = constraints.maxHeight
                        val fits = toastStackFits(
                            height,
                            window,
                            currentInsets.top.roundToPx(),
                            currentInsets.bottom.roundToPx(),
                        )
                        current.onRoom(current.count, fits)
                    }
                    layout(placeable.width, placeable.height) { placeable.place(0, 0) }
                }
                // Each toast carries the gap below it, so a leaving toast takes its gap with it.
                .padding(start = spacing.x4, end = spacing.x4, bottom = bottom - gap)
                .widthIn(max = AppToastDefaults.MaxWidth)
                .fillMaxWidth()
                .then(copy.place),
        ) {
            ToastStack(stack.toasts, stack.key, gap, toast)
        }
    }
}

/**
 * The toasts a host draws: [toasts], visible, in the order they were shown, the oldest first, told apart by [key].
 * [count] is the caller's count of this stack, which the host gives back to [onRoom] with whether the stack has room
 * for one more beside it (ADR 0011, stack rule 10).
 */
@Immutable
public class AppToastStack<T : Any>(
    public val toasts: List<T>,
    public val key: (T) -> Long,
    public val count: Long = 0,
    public val onRoom: (count: Long, fits: Boolean) -> Unit = { _, _ -> },
)

/**
 * Whether a stack [height] pixels tall has room for one more toast beside it: no taller than half of the space left in
 * the [window] once the [topInset] and the [bottomInset], which includes an open keyboard, are taken away (owner,
 * 2026-12-14, S604; ADR 0011, stack rule 10).
 */
internal fun toastStackFits(height: Int, window: Int, topInset: Int, bottomInset: Int): Boolean =
    height * 2 <= window - topInset - bottomInset

/**
 * The distance from the window's bottom edge to the toasts' bottom edge. Above the keyboard when it is open (taller
 * than the system bar), otherwise above the system bar by 8dp over the shell's [clearance], 16dp with none on a compact
 * window, and 24dp on a wider one (21-n8).
 */
internal fun toastBottomOffset(
    windowSize: AppWindowSize,
    clearance: Dp?,
    navigationBar: Dp,
    keyboard: Dp,
    spacing: AppSpacing,
): Dp {
    val base = when {
        windowSize != AppWindowSize.Compact -> spacing.x6
        clearance != null -> clearance + spacing.x2
        else -> spacing.x4
    }
    return if (keyboard > navigationBar) keyboard + spacing.x2 else navigationBar + base
}

/** The toasts, newest first, so the order they are drawn in is the order focus and screen readers take. */
@Composable
private fun <T : Any> ToastStack(toasts: List<T>, keyOf: (T) -> Long, gap: Dp, toast: @Composable (T) -> Unit) {
    val state = remember { ToastStackState<T>() }
    val items = state.next(toasts, keyOf)
    val enter = stackEnter()
    val exit = stackExit()
    SideEffect {
        state.commit(items)
        state.handOffFocus()
    }
    items.asReversed().forEach { item ->
        key(item.key) {
            AnimatedVisibility(visibleState = item.visibility, enter = enter, exit = exit) {
                Box(
                    Modifier
                        .padding(bottom = gap)
                        .focusRequester(item.focus)
                        .onFocusChanged { item.focused = it.hasFocus }
                        .focusGroup(),
                ) {
                    toast(item.value)
                }
            }
        }
    }
}

/** Slide up 16dp and fade in (hand-off section 2.5); a fade only with reduced motion. */
@Composable
private fun stackEnter(): EnterTransition {
    val motion = AppTheme.motion
    val distance = with(LocalDensity.current) { SlideDistance.roundToPx() }
    val fade = fadeIn(motion.effects())
    return if (motion.isReduced) fade else slideInVertically(motion.spatial()) { distance } + fade
}

/**
 * Slide down 16dp and fade out while the toast's own height closes, so the toasts above move down with the spatial
 * motion. With reduced motion a fade only: the others take their new place when it has gone.
 */
@Composable
private fun stackExit(): ExitTransition {
    val motion = AppTheme.motion
    val distance = with(LocalDensity.current) { SlideDistance.roundToPx() }
    val fade = fadeOut(motion.effects(MotionSpeed.Fast))
    return if (motion.isReduced) {
        fade
    } else {
        slideOutVertically(motion.spatial(MotionSpeed.Fast)) { distance } + fade +
            shrinkVertically(motion.spatial())
    }
}

/** One toast in the stack, kept while it leaves; it enters unless it was already there when the host was composed. */
private class StackItem<T>(val key: Long, value: T, entering: Boolean) {
    /** The toast's latest value; snapshot state, so a discarded composition leaves it as it was. */
    var value by mutableStateOf(value)

    val visibility = MutableTransitionState(!entering).apply { targetState = true }
    val focus = FocusRequester()

    /** Whether focus is inside this toast; written by its focus modifier. */
    var focused = false

    val leaving: Boolean get() = !visibility.targetState

    /** It has left and its exit has finished. */
    val gone: Boolean get() = visibility.isIdle && !visibility.currentState
}

/**
 * The toasts the stack draws, the oldest first: the visible ones and those still leaving, each in its place. A toast
 * never moves in the stack (stack rule 4), so a new one is always added on top.
 *
 * The list is worked out during composition by [next] and kept only by [commit], which runs once the composition is
 * applied, so a composition that is thrown away changes nothing here.
 */
private class ToastStackState<T : Any> {
    private var items: List<StackItem<T>> = emptyList()

    /** False until the first commit: toasts already visible then are drawn in place, without entering (S625). */
    private var started = false

    /** The items for [toasts]: those kept, with their values and visibility brought up to date, then the new ones. */
    fun next(toasts: List<T>, keyOf: (T) -> Long): List<StackItem<T>> {
        val current = toasts.associateBy(keyOf)
        val kept = items.filter { it.key in current || !it.gone }
        kept.forEach { item ->
            val value = current[item.key]
            if (value != null) item.value = value
            item.visibility.targetState = value != null
        }
        val known = kept.mapTo(HashSet()) { it.key }
        val added = toasts.filter { keyOf(it) !in known }
        return kept + added.map { StackItem(keyOf(it), it, entering = started) }
    }

    /** Keeps [applied], the items of a composition that was applied. */
    fun commit(applied: List<StackItem<T>>) {
        items = applied
        started = true
    }

    /** Moves focus out of a leaving toast: to the nearest toast below that takes it, else the nearest above. */
    fun handOffFocus() {
        items.forEachIndexed { index, item ->
            if (item.leaving && item.focused) {
                val below = items.subList(0, index).asReversed()
                val above = items.subList(index + 1, items.size)
                (below + above).filterNot { it.leaving }.firstOrNull { it.focus.requestFocus() }
            }
        }
    }
}

/** A stack of three: the oldest at the bottom (ADR 0011, stack rule 11). */
@Preview
@Composable
private fun AppToastHostPreview(@PreviewParameter(PreviewConfigProvider::class) config: PreviewConfig) {
    AppPreview(config) {
        val strings = currentDesignSystemStrings()
        val toasts = listOf(
            StackPreviewToast(1, AppToastKind.Error, strings.sampleBannerTitle, strings.sampleDetails),
            StackPreviewToast(2, AppToastKind.Info, strings.sampleRowTitle, null),
            StackPreviewToast(3, AppToastKind.Confirmation, strings.sampleRowTitleSecond, null),
        )
        Box(Modifier.size(width = 360.dp, height = 640.dp)) {
            AppToastHost(AppToastStack(toasts, key = { it.id })) { toast ->
                AppToast(
                    content = AppToastContent(
                        kind = toast.kind,
                        message = toast.message,
                        action = toast.action?.let { AppToastAction(it, onClick = {}) },
                        stays = toast.kind == AppToastKind.Error,
                    ),
                    close = AppToastClose(strings.sampleBannerDismiss, onClick = {}),
                )
            }
        }
    }
}

/** A toast of the preview. */
private class StackPreviewToast(val id: Long, val kind: AppToastKind, val message: String, val action: String?)
