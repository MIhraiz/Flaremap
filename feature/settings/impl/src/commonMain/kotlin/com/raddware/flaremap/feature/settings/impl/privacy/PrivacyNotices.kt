package com.raddware.flaremap.feature.settings.impl.privacy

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

/**
 * The toast for this notice, an Error toast that stays until closed, with the Retry icon (S408). "Settings did not
 * update" retries the load; "App lock did not turn on" names the change and "Try again" makes it again (owner,
 * 2026-12-13, S520).
 */
internal fun PrivacyNotice.toast(onIntent: (PrivacyIntent) -> Unit): Toast = when (this) {
    PrivacyNotice.RefreshFailed -> Toast.Error(
        message = SettingsMessage.DidNotUpdate,
        action = ToastAction(SettingsMessage.TryAgain, ToastActionIcon.Retry) { onIntent(PrivacyIntent.Retry) },
    )

    is PrivacyNotice.DidNotSave -> Toast.Error(
        message = PrivacyDidNotChange(change),
        action = ToastAction(SettingsMessage.TryAgain, ToastActionIcon.Retry) {
            onIntent(PrivacyIntent.Change(change))
        },
    )
}

/**
 * The Error toast of a failed save of [change]: it names the change and "Try again" makes the same change again
 * (owner, 2026-12-13, S520); for the lock that asks for the device's unlock again. The Processor sends it (ADR 0011,
 * decision 8).
 */
internal fun didNotSaveToast(change: PrivacyChange, toasts: SettingsToasts<PrivacyIntent>): Toast = Toast.Error(
    message = PrivacyDidNotChange(change),
    action = ToastAction(SettingsMessage.TryAgain, ToastActionIcon.Retry) {
        toasts.tryAgain(PrivacyIntent.Change(change))
    },
)

/**
 * Sends each of [notices] through [toasts] once, then removes it with `DismissNotice(id)`, so a notice stays State
 * until the toast has it and one that arrives meanwhile is not lost (MVI-10). A failed save is not a notice: the
 * Processor sends its toast. A save that threw is. Drawn by the entry wrapper; it shows nothing itself.
 */
@Composable
internal fun SendPrivacyNotices(
    notices: List<NoticeEntry<PrivacyNotice>>,
    toasts: SettingsToasts<PrivacyIntent>,
    onIntent: (PrivacyIntent) -> Unit,
) {
    val currentToasts by rememberUpdatedState(toasts)
    val send by rememberUpdatedState(onIntent)
    val sent = remember { mutableSetOf<Int>() }
    SideEffect {
        for (entry in unsentNotices(notices, sent)) {
            currentToasts.show(entry.notice.toast(send))
            send(PrivacyIntent.DismissNotice(entry.id))
        }
    }
}
