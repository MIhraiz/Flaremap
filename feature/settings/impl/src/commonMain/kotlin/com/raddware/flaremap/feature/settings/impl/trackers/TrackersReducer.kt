package com.raddware.flaremap.feature.settings.impl.trackers

import com.raddware.flaremap.core.mvi.Reducer
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.feature.settings.impl.NoticeEntry

/**
 * Trackers' only State writer (MVI-05). A failure with the switches shown keeps them in `Content` and is the refresh
 * notice (MVI-02). Loading again with the switches shown keeps them as they are. No phase change clears a notice; only
 * `NoticeCleared` does. A failed save keeps the position in [TrackersState.kept]. The kept position of a switch ends
 * when that switch is saved, or when the toast of its latest failure ends (owner, 2026-12-13, S520); another switch's
 * failure, or another person's, leaves it alone.
 */
internal object TrackersReducer : Reducer<TrackersState, TrackersPartial> {
    override fun reduce(state: TrackersState, partial: TrackersPartial): TrackersState = when (partial) {
        TrackersPartial.Loading ->
            if (state.phase is ScreenPhase.Content) state else state.copy(phase = ScreenPhase.Loading)

        is TrackersPartial.Loaded -> state.copy(
            phase = ScreenPhase.Content(),
            person = partial.values.person,
            trackers = partial.values.trackers,
            enabled = partial.values.enabled,
        )

        is TrackersPartial.Failed ->
            if (state.phase is ScreenPhase.Content) {
                state.raising(TrackersNotice.RefreshFailed)
            } else {
                state.copy(phase = ScreenPhase.Error(partial.error))
            }

        is TrackersPartial.Saved -> state.copy(kept = state.kept - partial.change.slot)

        is TrackersPartial.SaveFailed ->
            state.copy(kept = state.kept + (partial.change.slot to KeptSwitch(partial.change, partial.toast)))

        is TrackersPartial.SaveThrew ->
            state.copy(kept = state.kept - partial.change.slot).raising(TrackersNotice.DidNotSave(partial.change))

        is TrackersPartial.KeptReleased ->
            if (state.kept[partial.change.slot] == KeptSwitch(partial.change, partial.toast)) {
                state.copy(kept = state.kept - partial.change.slot)
            } else {
                state
            }

        is TrackersPartial.NoticeCleared -> state.copy(notices = state.notices.filterNot { it.id == partial.id })

        TrackersPartial.RefreshNoticesCleared ->
            state.copy(notices = state.notices.filterNot { it.notice == TrackersNotice.RefreshFailed })
    }
}

/** [notice] after the others, with the next sequence number (MVI-10). */
private fun TrackersState.raising(notice: TrackersNotice) =
    copy(notices = notices + NoticeEntry(noticeCount, notice), noticeCount = noticeCount + 1)
