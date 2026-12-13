package com.raddware.flaremap.feature.settings.impl.appearance

import com.raddware.flaremap.core.mvi.Reducer
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.feature.settings.impl.NoticeEntry

/**
 * Appearance's only State writer (MVI-05). A failure with the choices shown keeps them in `Content` and is the refresh
 * notice (MVI-02). Loading again with the choices shown keeps them as they are. No phase change clears a notice; only
 * `NoticeCleared` does. A failed save keeps the choice in [AppearanceState.kept]. The kept choice of a setting ends
 * when that setting is saved, or when the toast of its latest failure ends (owner, 2026-12-13, S520); another
 * setting's failure leaves it alone.
 */
internal object AppearanceReducer : Reducer<AppearanceState, AppearancePartial> {
    override fun reduce(state: AppearanceState, partial: AppearancePartial): AppearanceState = when (partial) {
        AppearancePartial.Loading ->
            if (state.phase is ScreenPhase.Content) state else state.copy(phase = ScreenPhase.Loading)

        is AppearancePartial.Loaded -> state.copy(
            phase = ScreenPhase.Content(),
            theme = partial.values.theme,
            language = partial.values.language,
            displaySize = partial.values.displaySize,
            motion = partial.values.motion,
        )

        is AppearancePartial.Failed ->
            if (state.phase is ScreenPhase.Content) {
                state.raising(AppearanceNotice.RefreshFailed)
            } else {
                state.copy(phase = ScreenPhase.Error(partial.error))
            }

        is AppearancePartial.Saved -> state.copy(kept = state.kept - partial.change.key)

        is AppearancePartial.SaveFailed ->
            state.copy(kept = state.kept + (partial.change.key to KeptChoice(partial.change, partial.toast)))

        is AppearancePartial.SaveThrew ->
            state.copy(kept = state.kept - partial.change.key).raising(AppearanceNotice.DidNotSave(partial.change))

        is AppearancePartial.KeptReleased ->
            if (state.kept[partial.change.key] == KeptChoice(partial.change, partial.toast)) {
                state.copy(kept = state.kept - partial.change.key)
            } else {
                state
            }

        AppearancePartial.LanguageSheetOpened -> state.copy(languageSheetOpen = true)

        AppearancePartial.LanguageSheetClosed -> state.copy(languageSheetOpen = false)

        is AppearancePartial.NoticeCleared -> state.copy(notices = state.notices.filterNot { it.id == partial.id })

        AppearancePartial.RefreshNoticesCleared ->
            state.copy(notices = state.notices.filterNot { it.notice == AppearanceNotice.RefreshFailed })
    }
}

/** [notice] after the others, with the next sequence number (MVI-10). */
private fun AppearanceState.raising(notice: AppearanceNotice) =
    copy(notices = notices + NoticeEntry(noticeCount, notice), noticeCount = noticeCount + 1)
