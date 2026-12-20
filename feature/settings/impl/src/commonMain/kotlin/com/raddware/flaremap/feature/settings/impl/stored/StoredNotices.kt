package com.raddware.flaremap.feature.settings.impl.stored

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import com.raddware.flaremap.core.toast.Toast
import com.raddware.flaremap.core.toast.ToastAction
import com.raddware.flaremap.core.toast.ToastActionIcon
import com.raddware.flaremap.feature.settings.impl.NoticeEntry
import com.raddware.flaremap.feature.settings.impl.SettingsMessage
import com.raddware.flaremap.feature.settings.impl.SettingsToasts
import com.raddware.flaremap.feature.settings.impl.unsentNotices

/** The toast for this notice: an Error toast that stays until closed, whose "Try again" loads again (S408). */
internal fun StoredNotice.toast(onIntent: (StoredIntent) -> Unit): Toast = when (this) {
    StoredNotice.RefreshFailed -> Toast.Error(
        message = StoredMessage.DidNotUpdate,
        action = ToastAction(SettingsMessage.TryAgain, ToastActionIcon.Retry) { onIntent(StoredIntent.Retry) },
    )
}

/**
 * Sends each of [notices] through [toasts] once, then removes it with `DismissNotice(id)`, so a notice stays State
 * until the toast has it and one that arrives meanwhile is not lost (MVI-10). Drawn by the entry wrapper; it shows
 * nothing itself.
 */
@Composable
internal fun SendStoredNotices(
    notices: List<NoticeEntry<StoredNotice>>,
    toasts: SettingsToasts<StoredIntent>,
    onIntent: (StoredIntent) -> Unit,
) {
    val currentToasts by rememberUpdatedState(toasts)
    val send by rememberUpdatedState(onIntent)
    val sent = remember { mutableSetOf<Int>() }
    SideEffect {
        for (entry in unsentNotices(notices, sent)) {
            currentToasts.show(entry.notice.toast(send))
            send(StoredIntent.DismissNotice(entry.id))
        }
    }
}
