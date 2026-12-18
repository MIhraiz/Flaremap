package com.raddware.flaremap.feature.illnesses.impl.templates

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import com.raddware.flaremap.core.toast.Toast
import com.raddware.flaremap.core.toast.ToastAction
import com.raddware.flaremap.core.toast.ToastActionIcon

/**
 * The toast for this notice, whose action sends `Retry` through [onIntent]. A failed refresh is "Templates did not
 * update" with "Try again", an Error toast that stays until closed, with the Retry icon, as the list's "Illnesses did
 * not update" is (S461, S745). [TemplatesToasts] dismisses it when the screen's entry leaves the back stack.
 */
internal fun TemplatesNotice.toast(onIntent: (TemplatesIntent) -> Unit): Toast = when (this) {
    TemplatesNotice.RefreshFailed -> Toast.Error(
        message = TemplatesMessage.DidNotUpdate,
        action = ToastAction(TemplatesMessage.TryAgain, ToastActionIcon.Retry) { onIntent(TemplatesIntent.Retry) },
    )
}

/**
 * Sends each [notice] through [toasts] once, then clears it with `DismissNotice`, so the notice stays State until the
 * toast has it (MVI-10). Drawn by the entry wrapper; it shows nothing itself.
 */
@Composable
internal fun SendTemplatesNotice(
    notice: TemplatesNotice?,
    toasts: TemplatesToasts,
    onIntent: (TemplatesIntent) -> Unit,
) {
    val currentToasts by rememberUpdatedState(toasts)
    val send by rememberUpdatedState(onIntent)
    DisposableEffect(notice) {
        if (notice != null) {
            currentToasts.show(notice.toast(send))
            send(TemplatesIntent.DismissNotice)
        }
        onDispose {}
    }
}
