package com.raddware.flaremap.feature.illnesses.impl.list

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import com.raddware.flaremap.core.toast.Toast
import com.raddware.flaremap.core.toast.ToastAction
import com.raddware.flaremap.core.toast.ToastActionIcon

/**
 * The toast for this notice, whose action sends `Retry` through [onIntent]. The messages and actions are the owner's
 * (S463): a failed refresh is "Illnesses did not update" with "Try again", and a tapped illness that is gone is "This
 * illness was removed" with "Reload". The kinds and icons are the integrator's choice (S461): the first is an Error
 * toast, which stays until closed, as the people list's "People did not update" is; the second is a Warning toast; both
 * actions carry the Retry icon. [IllnessesToasts] dismisses them when the list's entry leaves the back stack.
 */
internal fun IllnessesNotice.toast(onIntent: (IllnessesIntent) -> Unit): Toast = when (this) {
    IllnessesNotice.RefreshFailed -> Toast.Error(
        message = IllnessesMessage.DidNotUpdate,
        action = ToastAction(IllnessesMessage.TryAgain, ToastActionIcon.Retry) { onIntent(IllnessesIntent.Retry) },
    )

    IllnessesNotice.IllnessGone -> Toast.Warning(
        message = IllnessesMessage.IllnessRemoved,
        action = ToastAction(IllnessesMessage.Reload, ToastActionIcon.Retry) { onIntent(IllnessesIntent.Retry) },
    )
}

/**
 * Sends each [notice] through [toasts] once, then clears it with `DismissNotice`, so the notice stays State until the
 * toast has it (MVI-10). Drawn by the entry wrapper; it shows nothing itself.
 */
@Composable
internal fun SendIllnessesNotice(
    notice: IllnessesNotice?,
    toasts: IllnessesToasts,
    onIntent: (IllnessesIntent) -> Unit,
) {
    val currentToasts by rememberUpdatedState(toasts)
    val send by rememberUpdatedState(onIntent)
    DisposableEffect(notice) {
        if (notice != null) {
            currentToasts.show(notice.toast(send))
            send(IllnessesIntent.DismissNotice)
        }
        onDispose {}
    }
}
