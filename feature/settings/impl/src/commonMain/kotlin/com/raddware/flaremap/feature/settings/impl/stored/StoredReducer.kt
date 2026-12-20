package com.raddware.flaremap.feature.settings.impl.stored

import com.raddware.flaremap.core.mvi.Reducer
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.feature.settings.impl.NoticeEntry

/**
 * The screen's only State writer (MVI-05). A failure with the counts shown keeps them in `Content` and is the refresh
 * notice (MVI-02). Loading again with the counts shown keeps them as they are. The counts and the export do not touch
 * each other; progress counts only while an export runs.
 */
internal object StoredReducer : Reducer<StoredState, StoredPartial> {
    override fun reduce(state: StoredState, partial: StoredPartial): StoredState = when (partial) {
        StoredPartial.Loading ->
            if (state.phase is ScreenPhase.Content) state else state.copy(phase = ScreenPhase.Loading)

        is StoredPartial.Loaded -> state.copy(phase = ScreenPhase.Content(), counts = partial.counts)

        is StoredPartial.Failed ->
            if (state.phase is ScreenPhase.Content) {
                state.copy(
                    notices = state.notices + NoticeEntry(state.noticeCount, StoredNotice.RefreshFailed),
                    noticeCount = state.noticeCount + 1,
                )
            } else {
                state.copy(phase = ScreenPhase.Error(partial.error))
            }

        StoredPartial.ExportStarted -> state.copy(export = ExportStep.Running())

        is StoredPartial.ExportProgressed ->
            if (state.export is ExportStep.Running) {
                state.copy(export = ExportStep.Running(partial.progress))
            } else {
                state
            }

        StoredPartial.ExportEnded -> state.copy(export = ExportStep.Ready)

        StoredPartial.ExportFailed -> state.copy(export = ExportStep.Failed)

        is StoredPartial.NoticeCleared -> state.copy(notices = state.notices.filterNot { it.id == partial.id })

        StoredPartial.RefreshNoticesCleared ->
            state.copy(notices = state.notices.filterNot { it.notice == StoredNotice.RefreshFailed })
    }
}
