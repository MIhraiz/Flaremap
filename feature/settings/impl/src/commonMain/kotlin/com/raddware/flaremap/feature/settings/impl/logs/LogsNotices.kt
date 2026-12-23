package com.raddware.flaremap.feature.settings.impl.logs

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

/** The toast for this notice: an Error toast that stays until closed, with the Retry icon (S408). */
internal fun LogsNotice.toast(onIntent: (LogsIntent) -> Unit): Toast = when (this) {
    LogsNotice.RefreshFailed -> Toast.Error(
        message = SettingsMessage.DidNotUpdate,
        action = ToastAction(SettingsMessage.TryAgain, ToastActionIcon.Retry) { onIntent(LogsIntent.Retry) },
    )

    is LogsNotice.DidNotSave -> Toast.Error(
        message = SettingDidNotChange(SettingChange.Logging(on)),
        action = ToastAction(SettingsMessage.TryAgain, ToastActionIcon.Retry) { onIntent(LogsIntent.SetLogging(on)) },
    )

    LogsNotice.DidNotDelete -> didNotDeleteToast { onIntent(LogsIntent.ConfirmDelete) }
}

/** The Error toast of a failed save of the switch; "Try again" sends the same position again (S520). */
internal fun didNotSaveToast(change: SettingChange.Logging, toasts: SettingsToasts<LogsIntent>): Toast = Toast.Error(
    message = SettingDidNotChange(change),
    action = ToastAction(SettingsMessage.TryAgain, ToastActionIcon.Retry) {
        toasts.tryAgain(LogsIntent.SetLogging(change.on))
    },
)

/** The Error toast of a log that was not deleted. */
internal fun didNotDeleteToast(tryAgain: () -> Unit): Toast = Toast.Error(
    message = LogsMessage.LogNotDeleted,
    action = ToastAction(SettingsMessage.TryAgain, ToastActionIcon.Retry, tryAgain),
)

/** Sends each of [notices] through [toasts] once, then removes it with `DismissNotice(id)` (MVI-10). */
@Composable
internal fun SendLogsNotices(
    notices: List<NoticeEntry<LogsNotice>>,
    toasts: SettingsToasts<LogsIntent>,
    onIntent: (LogsIntent) -> Unit,
) {
    val currentToasts by rememberUpdatedState(toasts)
    val send by rememberUpdatedState(onIntent)
    val sent = remember { mutableSetOf<Int>() }
    SideEffect {
        for (entry in unsentNotices(notices, sent)) {
            currentToasts.show(entry.notice.toast(send))
            send(LogsIntent.DismissNotice(entry.id))
        }
    }
}
