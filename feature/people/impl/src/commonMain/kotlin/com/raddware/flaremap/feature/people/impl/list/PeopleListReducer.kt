package com.raddware.flaremap.feature.people.impl.list

import com.raddware.flaremap.core.mvi.Reducer
import com.raddware.flaremap.core.mvi.ScreenPhase

/**
 * The list's only State writer (MVI-05). A failure with people shown keeps them in `Content` and is the refresh notice
 * (MVI-02), decided here from the State it lands on. Loading again with people shown keeps them as they are, with no
 * updating pill, which the design does not draw (S402). No phase change clears a notice; only `NoticeCleared` does.
 */
internal object PeopleListReducer : Reducer<PeopleListState, PeopleListPartial> {
    override fun reduce(state: PeopleListState, partial: PeopleListPartial): PeopleListState = when (partial) {
        PeopleListPartial.Loading -> if (state.people.isEmpty()) state.copy(phase = ScreenPhase.Loading) else state

        is PeopleListPartial.Loaded -> state.copy(
            phase = if (partial.people.isEmpty()) ScreenPhase.Empty else ScreenPhase.Content(),
            people = partial.people,
        )

        is PeopleListPartial.Failed ->
            if (state.people.isEmpty()) {
                state.copy(phase = ScreenPhase.Error(partial.error))
            } else {
                state.copy(phase = ScreenPhase.Content(), notice = PeopleListNotice.RefreshFailed)
            }

        PeopleListPartial.NoticeCleared -> state.copy(notice = null)
    }
}
