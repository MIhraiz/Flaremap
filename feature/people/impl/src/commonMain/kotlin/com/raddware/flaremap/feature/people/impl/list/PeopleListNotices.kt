package com.raddware.flaremap.feature.people.impl.list

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import com.raddware.flaremap.core.toast.Toast
import com.raddware.flaremap.core.toast.ToastAction
import com.raddware.flaremap.core.toast.ToastActionIcon

/**
 * The toast for this notice: "People did not update" with "Try again", which sends `Retry` through [onIntent] (owner,
 * 2026-12-13, "Toast with Try again"). It is an Error toast, which stays until closed, with the Retry icon (S408,
 * integrator's choice); [PeopleListToasts] dismisses it when the list's entry leaves the back stack.
 */
internal fun PeopleListNotice.toast(onIntent: (PeopleListIntent) -> Unit): Toast = when (this) {
    PeopleListNotice.RefreshFailed -> Toast.Error(
        message = PeopleListMessage.DidNotUpdate,
        action = ToastAction(PeopleListMessage.TryAgain, ToastActionIcon.Retry) { onIntent(PeopleListIntent.Retry) },
    )
}

/**
 * Sends each [notice] through [toasts] once, then clears it with `DismissNotice`, so the notice stays State until the
 * toast has it (MVI-10). Drawn by the entry wrapper; it shows nothing itself.
 */
@Composable
internal fun SendPeopleListNotice(
    notice: PeopleListNotice?,
    toasts: PeopleListToasts,
    onIntent: (PeopleListIntent) -> Unit,
) {
    val currentToasts by rememberUpdatedState(toasts)
    val send by rememberUpdatedState(onIntent)
    DisposableEffect(notice) {
        if (notice != null) {
            currentToasts.show(notice.toast(send))
            send(PeopleListIntent.DismissNotice)
        }
        onDispose {}
    }
}
