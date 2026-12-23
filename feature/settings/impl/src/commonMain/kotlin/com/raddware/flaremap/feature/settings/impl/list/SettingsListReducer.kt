package com.raddware.flaremap.feature.settings.impl.list

import com.raddware.flaremap.core.mvi.Reducer
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.feature.settings.impl.NoticeEntry
import com.raddware.flaremap.feature.settings.impl.choice.SettingChange

/**
 * The Settings list's only State writer (MVI-05). A failure with the settings shown keeps them in `Content` and is the
 * refresh notice (MVI-02). Loading again with the settings shown keeps them as they are. No phase change clears a
 * notice; only `NoticeCleared` does. A failed Haptics save keeps the switch position in
 * [SettingsListState.keptHaptics] and the kept position ends when Haptics are saved, or when the toast of the latest
 * failure ends (owner, 2026-12-13, S520).
 */
internal object SettingsListReducer : Reducer<SettingsListState, SettingsListPartial> {
    override fun reduce(state: SettingsListState, partial: SettingsListPartial): SettingsListState = when (partial) {
        SettingsListPartial.Loading ->
            if (state.phase is ScreenPhase.Content) state else state.copy(phase = ScreenPhase.Loading)

        is SettingsListPartial.Loaded ->
            state.copy(
                phase = ScreenPhase.Content(),
                theme = partial.theme,
                haptics = partial.haptics,
                lockOn = partial.lockOn,
                logOn = partial.logOn,
            )

        is SettingsListPartial.Failed ->
            if (state.phase is ScreenPhase.Content) {
                state.raising(SettingsListNotice.RefreshFailed)
            } else {
                state.copy(phase = ScreenPhase.Error(partial.error))
            }

        is SettingsListPartial.SectionChanged -> state.copy(openSection = partial.section)

        SettingsListPartial.HapticsSaved -> state.copy(keptHaptics = null, keptToast = null)

        is SettingsListPartial.HapticsSaveFailed ->
            state.copy(keptHaptics = partial.on, keptToast = partial.toast)

        is SettingsListPartial.HapticsSaveThrew ->
            state.copy(keptHaptics = null, keptToast = null)
                .raising(SettingsListNotice.DidNotSave(SettingChange.Haptics(partial.on)))

        is SettingsListPartial.KeptReleased ->
            if (state.keptHaptics == partial.on && state.keptToast === partial.toast) {
                state.copy(keptHaptics = null, keptToast = null)
            } else {
                state
            }

        is SettingsListPartial.NoticeCleared -> state.copy(notices = state.notices.filterNot { it.id == partial.id })

        SettingsListPartial.RefreshNoticesCleared ->
            state.copy(notices = state.notices.filterNot { it.notice == SettingsListNotice.RefreshFailed })
    }
}

/** [notice] after the others, with the next sequence number (MVI-10). */
private fun SettingsListState.raising(notice: SettingsListNotice) =
    copy(notices = notices + NoticeEntry(noticeCount, notice), noticeCount = noticeCount + 1)
