package com.raddware.flaremap.feature.people.impl.switcher

import com.raddware.flaremap.core.mvi.Reducer
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.feature.people.impl.NoticeEntry

/**
 * The switcher's only State writer (MVI-05). A failure with people shown keeps them in `Content` and is the refresh
 * notice (MVI-02), decided here from the State it lands on. Loading again with people shown keeps them as they are, as
 * the people list does (S402). Notices are added after the others with the next number and removed only by naming
 * their number (MVI-10); no phase change touches them.
 */
internal object PersonSwitcherReducer : Reducer<PersonSwitcherState, PersonSwitcherPartial> {
    override fun reduce(state: PersonSwitcherState, partial: PersonSwitcherPartial): PersonSwitcherState =
        when (partial) {
            PersonSwitcherPartial.Loading ->
                if (state.people.isEmpty()) state.copy(phase = ScreenPhase.Loading) else state

            is PersonSwitcherPartial.Loaded -> state.copy(
                phase = if (partial.people.isEmpty()) ScreenPhase.Empty else ScreenPhase.Content(),
                people = partial.people,
            )

            is PersonSwitcherPartial.Failed ->
                if (state.people.isEmpty()) {
                    state.copy(phase = ScreenPhase.Error(partial.error))
                } else {
                    state.copy(phase = ScreenPhase.Content()).withNotice(PersonSwitcherNotice.RefreshFailed)
                }

            PersonSwitcherPartial.TodayFailed -> state.withNotice(PersonSwitcherNotice.TodayDidNotLoad)

            is PersonSwitcherPartial.SwitchFailed ->
                state.withNotice(PersonSwitcherNotice.SwitchFailed(partial.personId))

            is PersonSwitcherPartial.NoticeCleared -> state.copy(
                notices = state.notices.filterNot { it.id == partial.id },
            )
        }
}

/** [notice] after the others, with the next sequence number (MVI-10). */
private fun PersonSwitcherState.withNotice(notice: PersonSwitcherNotice): PersonSwitcherState =
    copy(notices = notices + NoticeEntry(noticeCount, notice), noticeCount = noticeCount + 1)
