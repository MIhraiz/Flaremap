package com.raddware.flaremap.feature.settings.impl.list

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import com.raddware.flaremap.core.toast.Toast
import com.raddware.flaremap.core.toast.ToastAction
import com.raddware.flaremap.core.toast.ToastActionIcon
import com.raddware.flaremap.feature.settings.impl.NoticeEntry
import com.raddware.flaremap.feature.settings.impl.SettingDidNotChange
import com.raddware.flaremap.feature.settings.impl.SettingsMessage
import com.raddware.flaremap.feature.settings.impl.SettingsToasts
import com.raddware.flaremap.feature.settings.impl.choice.SettingChange
import com.raddware.flaremap.feature.settings.impl.unsentNotices

/**
 * The toast for this notice, an Error toast that stays until closed, with the Retry icon (S408). "Settings did not
 * update" retries the load. "Haptics did not turn off" names the change and "Try again" sends the same position again
 * (owner, 2026-12-13, S520).
 */
internal fun SettingsListNotice.toast(onIntent: (SettingsListIntent) -> Unit): Toast = when (this) {
    SettingsListNotice.RefreshFailed -> Toast.Error(
        message = SettingsMessage.DidNotUpdate,
        action = ToastAction(SettingsMessage.TryAgain, ToastActionIcon.Retry) { onIntent(SettingsListIntent.Retry) },
    )

    is SettingsListNotice.DidNotSave -> Toast.Error(
        message = SettingDidNotChange(change),
        action = ToastAction(SettingsMessage.TryAgain, ToastActionIcon.Retry) {
            onIntent(SettingsListIntent.SetHaptics(change.on))
        },
    )
}

/**
 * The Error toast of a failed Haptics save to [change]: it names the change and "Try again" sends the same position
 * again (owner, 2026-12-13, S520). The Processor sends it (ADR 0011, decision 8).
 */
internal fun didNotSaveToast(change: SettingChange.Haptics, toasts: SettingsToasts<SettingsListIntent>): Toast =
    Toast.Error(
        message = SettingDidNotChange(change),
        action = ToastAction(SettingsMessage.TryAgain, ToastActionIcon.Retry) {
            toasts.tryAgain(SettingsListIntent.SetHaptics(change.on))
        },
    )

/**
 * Sends each of [notices] through [toasts] once, then removes it with `DismissNotice(id)`, so a notice stays State
 * until the toast has it and one that arrives meanwhile is not lost (MVI-10). A failed save is not a notice: the
 * Processor sends its toast. A save that threw is. Drawn by the entry wrapper; it shows nothing itself.
 */
@Composable
internal fun SendSettingsListNotices(
    notices: List<NoticeEntry<SettingsListNotice>>,
    toasts: SettingsToasts<SettingsListIntent>,
    onIntent: (SettingsListIntent) -> Unit,
) {
    val currentToasts by rememberUpdatedState(toasts)
    val send by rememberUpdatedState(onIntent)
    val sent = remember { mutableSetOf<Int>() }
    SideEffect {
        for (entry in unsentNotices(notices, sent)) {
            currentToasts.show(entry.notice.toast(send))
            send(SettingsListIntent.DismissNotice(entry.id))
        }
    }
}
