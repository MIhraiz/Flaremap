package com.raddware.flaremap.feature.people.impl.list

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import com.raddware.flaremap.core.toast.Toast
import com.raddware.flaremap.core.toast.ToastAction
import com.raddware.flaremap.core.toast.ToastActionIcon
import com.raddware.flaremap.core.toast.Toaster

/**
 * The toast for [notice] (owner, 2026-12-13, "Toast with Try again"): an Error toast "People did not update", which
 * stays until closed, with "Try again", which sends `Retry` through [onIntent]. Once the screen has left, the Store
 * ignores it (NAV-05).
 */
internal fun PeopleListNotice.toast(onIntent: (PeopleListIntent) -> Unit): Toast = when (this) {
    PeopleListNotice.RefreshFailed -> Toast.Error(
        message = PeopleListMessage.DidNotUpdate,
        action = ToastAction(PeopleListMessage.TryAgain, ToastActionIcon.Retry) { onIntent(PeopleListIntent.Retry) },
    )
}

/**
 * Sends each [notice] to [toaster] once, then clears it with `DismissNotice`, so the notice stays State until the toast
 * has it (MVI-10). Drawn by the entry wrapper; it shows nothing itself.
 */
@Composable
internal fun SendPeopleListNotice(notice: PeopleListNotice?, toaster: Toaster, onIntent: (PeopleListIntent) -> Unit) {
    val currentToaster by rememberUpdatedState(toaster)
    val send by rememberUpdatedState(onIntent)
    DisposableEffect(notice) {
        if (notice != null) {
            currentToaster.show(notice.toast(send))
            send(PeopleListIntent.DismissNotice)
        }
        onDispose {}
    }
}
