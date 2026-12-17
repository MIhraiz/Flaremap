package com.raddware.flaremap.feature.settings.impl.trackers

import com.raddware.flaremap.core.toast.Toast
import com.raddware.flaremap.core.toast.ToastAction
import com.raddware.flaremap.core.toast.ToastActionIcon
import com.raddware.flaremap.feature.settings.impl.SettingsMessage
import com.raddware.flaremap.feature.settings.impl.SettingsToasts

/**
 * The toast for this notice, an Error toast that stays until closed, with the Retry icon (S408). "Settings did not
 * update" retries the load; "Stress did not turn on" names the switch and "Try again" sends the same change again
 * (owner, 2026-12-13, S520).
 */
internal fun TrackersNotice.toast(onIntent: (TrackersIntent) -> Unit): Toast = when (this) {
    TrackersNotice.RefreshFailed -> Toast.Error(
        message = SettingsMessage.DidNotUpdate,
        action = ToastAction(SettingsMessage.TryAgain, ToastActionIcon.Retry) { onIntent(TrackersIntent.Retry) },
    )

    is TrackersNotice.DidNotSave -> Toast.Error(
        message = TrackerDidNotChange(change),
        action = ToastAction(SettingsMessage.TryAgain, ToastActionIcon.Retry) {
            onIntent(TrackersIntent.Switch(change))
        },
    )
}

/**
 * The Error toast of a failed save of [change]: it names the switch and "Try again" sends the same change again
 * (owner, 2026-12-13, S520). The Processor sends it (ADR 0011, decision 8).
 */
internal fun didNotSaveToast(change: TrackerChange, toasts: SettingsToasts<TrackersIntent>): Toast = Toast.Error(
    message = TrackerDidNotChange(change),
    action = ToastAction(SettingsMessage.TryAgain, ToastActionIcon.Retry) {
        toasts.tryAgain(TrackersIntent.Switch(change))
    },
)
