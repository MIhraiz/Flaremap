package com.raddware.flaremap.feature.settings.impl.privacy

import com.raddware.flaremap.core.mvi.Reducer
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.feature.settings.impl.NoticeEntry

/**
 * Privacy's only State writer (MVI-05). A failure with the settings shown keeps them in `Content` and is the refresh
 * notice (MVI-02). Loading again with the settings shown keeps them as they are. No phase change clears a notice; only
 * `NoticeCleared` does. A failed save keeps the choice in [PrivacyState.kept]. A control's kept choice ends when that
 * control is saved, or when the toast of its latest failure ends (owner, 2026-12-13, S520); another control's failure
 * leaves it alone. The lock-off question opens and closes only on its own partials. The device's lock read again
 * changes only what it offers (S796).
 */
internal object PrivacyReducer : Reducer<PrivacyState, PrivacyPartial> {
    override fun reduce(state: PrivacyState, partial: PrivacyPartial): PrivacyState = when (partial) {
        PrivacyPartial.Loading ->
            if (state.phase is ScreenPhase.Content) state else state.copy(phase = ScreenPhase.Loading)

        is PrivacyPartial.Loaded -> state.copy(
            phase = ScreenPhase.Content(),
            lock = partial.values.lock,
            masking = partial.values.masking,
            lockOn = partial.values.lockOn,
            timeout = partial.values.timeout,
            masked = partial.values.masked,
            people = partial.values.people,
        )

        is PrivacyPartial.LockRead -> state.copy(lock = partial.lock)

        is PrivacyPartial.Failed ->
            if (state.phase is ScreenPhase.Content) {
                state.raising(PrivacyNotice.RefreshFailed)
            } else {
                state.copy(phase = ScreenPhase.Error(partial.error))
            }

        is PrivacyPartial.Saved -> state.copy(kept = state.kept - partial.change.slot)

        is PrivacyPartial.SaveFailed ->
            state.copy(kept = state.kept + (partial.change.slot to KeptPrivacy(partial.change, partial.toast)))

        is PrivacyPartial.SaveThrew ->
            state.copy(kept = state.kept - partial.change.slot).raising(PrivacyNotice.DidNotSave(partial.change))

        is PrivacyPartial.KeptReleased ->
            if (state.kept[partial.change.slot] == KeptPrivacy(partial.change, partial.toast)) {
                state.copy(kept = state.kept - partial.change.slot)
            } else {
                state
            }

        is PrivacyPartial.LockOffAsked -> state.copy(lockOffQuestion = partial.question)

        PrivacyPartial.LockOffClosed -> state.copy(lockOffQuestion = null)

        is PrivacyPartial.NoticeCleared -> state.copy(notices = state.notices.filterNot { it.id == partial.id })

        PrivacyPartial.RefreshNoticesCleared ->
            state.copy(notices = state.notices.filterNot { it.notice == PrivacyNotice.RefreshFailed })
    }
}

/** [notice] after the others, with the next sequence number (MVI-10). */
private fun PrivacyState.raising(notice: PrivacyNotice) =
    copy(notices = notices + NoticeEntry(noticeCount, notice), noticeCount = noticeCount + 1)
