package com.raddware.flaremap.feature.settings.impl.appearance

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
 * update" retries the load. "Theme did not change to Dark" names the change and "Try again" sends the same change
 * again (owner, 2026-12-13, S520; wording S562).
 */
internal fun AppearanceNotice.toast(onIntent: (AppearanceIntent) -> Unit): Toast = when (this) {
    AppearanceNotice.RefreshFailed -> Toast.Error(
        message = SettingsMessage.DidNotUpdate,
        action = ToastAction(SettingsMessage.TryAgain, ToastActionIcon.Retry) { onIntent(AppearanceIntent.Retry) },
    )

    is AppearanceNotice.DidNotSave -> Toast.Error(
        message = SettingDidNotChange(change),
        action = ToastAction(SettingsMessage.TryAgain, ToastActionIcon.Retry) {
            onIntent(AppearanceIntent.Choose(change))
        },
    )
}

/**
 * The Error toast of a failed save of [change]: it names the change and "Try again" sends the same change again
 * (owner, 2026-12-13, S520; wording S562). The Processor sends it (ADR 0011, decision 8).
 */
internal fun didNotSaveToast(change: SettingChange, toasts: SettingsToasts<AppearanceIntent>): Toast = Toast.Error(
    message = SettingDidNotChange(change),
    action = ToastAction(SettingsMessage.TryAgain, ToastActionIcon.Retry) {
        toasts.tryAgain(AppearanceIntent.Choose(change))
    },
)

/**
 * Sends each of [notices] through [toasts] once, then removes it with `DismissNotice(id)`, so a notice stays State
 * until the toast has it and one that arrives meanwhile is not lost (MVI-10). A failed save is not a notice: the
 * Processor sends its toast. A save that threw is. Drawn by the entry wrapper; it shows nothing itself.
 */
@Composable
internal fun SendAppearanceNotices(
    notices: List<NoticeEntry<AppearanceNotice>>,
    toasts: SettingsToasts<AppearanceIntent>,
    onIntent: (AppearanceIntent) -> Unit,
) {
    val currentToasts by rememberUpdatedState(toasts)
    val send by rememberUpdatedState(onIntent)
    val sent = remember { mutableSetOf<Int>() }
    SideEffect {
        for (entry in unsentNotices(notices, sent)) {
            currentToasts.show(entry.notice.toast(send))
            send(AppearanceIntent.DismissNotice(entry.id))
        }
    }
}
