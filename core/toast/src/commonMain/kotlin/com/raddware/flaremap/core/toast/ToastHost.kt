package com.raddware.flaremap.core.toast

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.unit.Dp
import com.raddware.flaremap.core.designsystem.AppIcons
import com.raddware.flaremap.core.designsystem.AppToast
import com.raddware.flaremap.core.designsystem.AppToastAction
import com.raddware.flaremap.core.designsystem.AppToastClose
import com.raddware.flaremap.core.designsystem.AppToastContent
import com.raddware.flaremap.core.designsystem.AppToastHost
import com.raddware.flaremap.core.designsystem.AppToastKind
import com.raddware.flaremap.core.designsystem.AppToastPause
import com.raddware.flaremap.core.designsystem.AppToastSlot
import flaremap.core.toast.generated.resources.Res
import flaremap.core.toast.generated.resources.toast_dismiss
import flaremap.core.toast.generated.resources.toast_kind_error
import flaremap.core.toast.generated.resources.toast_kind_offline
import flaremap.core.toast.generated.resources.toast_kind_warning
import flaremap.core.toast.generated.resources.toast_undo
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/** The shortest wait before the host looks at the clock again, so a clock that lags cannot spin it. */
private val MIN_TICK = 50.milliseconds

/**
 * The window's toasts: one per window, drawn in the window's own content so a sheet or dialog covers it with its scrim
 * (proof slice d21). It draws what [center] holds, a plain toast above an action toast, and drives the rest: it tells
 * the store when a toast is on screen, so its timer starts then (17-b4), reports pauses, and ends toasts when their
 * time is up. [clearance] is the space from the system bar to the top of the shell's floating navigation pill, or null
 * when there is none (`DESIGN_SYSTEM.md` section 11); [startInset] is the space the shell's rail takes at the start of
 * a wider window, beside which the toasts are centred (17-b10).
 */
@Composable
public fun ToastHost(
    center: ToastCenter,
    modifier: Modifier = Modifier,
    clearance: Dp? = null,
    startInset: Dp? = null,
) {
    val queue by center.queue.collectAsState()
    ExpireWhenDue(center, queue.nextDeadline())
    AppToastHost(modifier, clearance, startInset) {
        AppToastSlot(queue.plain, key = { it.id }) { ToastView(it, center) }
        AppToastSlot(queue.action, key = { it.id }) { ToastView(it, center) }
    }
}

/** Ends what has timed out, each time the next deadline changes and when it comes. */
@Composable
private fun ExpireWhenDue(center: ToastCenter, deadline: Duration?) {
    LaunchedEffect(deadline) {
        // The deadline is the key: pausing, resuming or a repeat moves it, and the wait starts over.
        while (true) {
            val wait = center.untilNextDeadline() ?: break
            delay(maxOf(wait, MIN_TICK))
            center.expire()
        }
    }
}

@Composable
private fun ToastView(entry: ToastEntry, center: ToastCenter) {
    val toast = entry.toast
    val id = entry.id
    val message = stringResource(toast.message)
    val timeout = rememberTimeout(toast, message)
    // Idempotent: the store ignores it once the toast is shown, so the timer starts once. It waits for the text,
    // which resources may load after the first frame, because the text's length sets the time.
    SideEffect { if (message.isNotEmpty()) center.shown(id, timeout) }
    val action = toast.actionLabel()?.let { label ->
        AppToastAction(stringResource(label), toast.actionIcon()?.source()) { center.act(id) }
    }
    AppToast(
        content = AppToastContent(
            kind = toast.kind(),
            message = message,
            action = action,
            stays = baseTimeout(toast) == null,
            undoIcon = (toast as? Toast.Undo)?.icon?.source(),
            spokenKind = toast.spokenKind()?.let { stringResource(it) },
        ),
        close = AppToastClose(stringResource(Res.string.toast_dismiss)) { center.close(id) },
        onPause = { pause, active ->
            if (active) center.pause(id, pause.reason()) else center.resume(id, pause.reason())
        },
    )
}

/** The time on screen: base or platform time, whichever is longer, plus time for a long [message] (17-b4). */
@Composable
private fun rememberTimeout(toast: Toast, message: String): Duration? {
    val base = baseTimeout(toast)
    val manager = LocalAccessibilityManager.current
    val hasAction = toast.actionLabel() != null
    return remember(toast, manager, message) {
        base?.let {
            val recommended = manager?.calculateRecommendedTimeoutMillis(
                originalTimeoutMillis = it.inWholeMilliseconds,
                containsIcons = true,
                containsText = true,
                containsControls = hasAction,
            )
            toastTimeout(base, (recommended ?: 0L).milliseconds, message.length)
        }
    }
}

/** The label of the toast's action, which an undo offer always has. */
private fun Toast.actionLabel(): StringResource? = when (this) {
    is Toast.Undo -> Res.string.toast_undo
    is Toast.Info -> action?.label
    is Toast.Warning -> action?.label
    is Toast.Error -> action?.label
    is Toast.Offline -> action?.label
    is Toast.Confirmation -> null
}

private fun Toast.kind(): AppToastKind = when (this) {
    is Toast.Confirmation -> AppToastKind.Confirmation
    is Toast.Info -> AppToastKind.Info
    is Toast.Warning -> AppToastKind.Warning
    is Toast.Error -> AppToastKind.Error
    is Toast.Offline -> AppToastKind.Offline
    is Toast.Undo -> AppToastKind.Undo
}

/** What a screen reader says before the message, for the kinds that have a word (hand-off section 5). */
private fun Toast.spokenKind(): StringResource? = when (this) {
    is Toast.Warning -> Res.string.toast_kind_warning
    is Toast.Error -> Res.string.toast_kind_error
    is Toast.Offline -> Res.string.toast_kind_offline
    is Toast.Confirmation, is Toast.Info, is Toast.Undo -> null
}

/** The icon of the toast's own action, if it has one. */
private fun Toast.actionIcon(): ToastActionIcon? = when (this) {
    is Toast.Info -> action?.icon
    is Toast.Warning -> action?.icon
    is Toast.Error -> action?.icon
    is Toast.Offline -> action?.icon
    is Toast.Undo, is Toast.Confirmation -> null
}

private fun ToastActionIcon.source() = when (this) {
    ToastActionIcon.Retry -> AppIcons.Retry
}

private fun UndoIcon.source() = when (this) {
    UndoIcon.None -> null
    UndoIcon.Delete -> AppIcons.Delete
    UndoIcon.Archive -> AppIcons.Archive
}

private fun AppToastPause.reason(): ToastPause = when (this) {
    AppToastPause.Press -> ToastPause.Press
    AppToastPause.Hover -> ToastPause.Hover
    AppToastPause.Focus -> ToastPause.Focus
}
