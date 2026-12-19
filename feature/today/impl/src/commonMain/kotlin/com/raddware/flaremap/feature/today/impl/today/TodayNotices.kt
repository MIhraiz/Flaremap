package com.raddware.flaremap.feature.today.impl.today

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import com.raddware.flaremap.core.toast.Toast
import com.raddware.flaremap.core.toast.ToastAction
import com.raddware.flaremap.core.toast.ToastActionIcon

/**
 * The toast for this notice: an Error toast, which stays until closed, with "Try again", which sends `Retry` through
 * [onIntent], as the people list's is. [TodayToasts] dismisses it when Today's entry leaves the back stack.
 */
internal fun TodayNotice.toast(onIntent: (TodayIntent) -> Unit): Toast = when (this) {
    TodayNotice.RefreshFailed -> Toast.Error(
        message = TodayMessage.DidNotLoad,
        action = ToastAction(TodayMessage.TryAgain, ToastActionIcon.Retry) { onIntent(TodayIntent.Retry) },
    )
}

/**
 * Sends each [notice] through [toasts] once, then clears it with `DismissNotice`, so the notice stays State until the
 * toast has it (MVI-10). Drawn by the entry wrapper; it shows nothing itself.
 */
@Composable
internal fun SendTodayNotice(notice: TodayNotice?, toasts: TodayToasts, onIntent: (TodayIntent) -> Unit) {
    val currentToasts by rememberUpdatedState(toasts)
    val send by rememberUpdatedState(onIntent)
    DisposableEffect(notice) {
        if (notice != null) {
            currentToasts.show(notice.toast(send))
            send(TodayIntent.DismissNotice)
        }
        onDispose {}
    }
}

/**
 * Withdraws the toast [SendTodayNotice] sent once the person has loaded again ([isOutOfDate] is false), because an
 * Error toast stays until it is closed and would go on saying that they did not load (S972).
 */
@Composable
internal fun WithdrawTodayNotice(isOutOfDate: Boolean, toasts: TodayToasts) {
    val currentToasts by rememberUpdatedState(toasts)
    DisposableEffect(isOutOfDate) {
        if (!isOutOfDate) currentToasts.close()
        onDispose {}
    }
}
