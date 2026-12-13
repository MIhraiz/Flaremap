package com.raddware.flaremap.feature.illnesses.impl.list

import com.raddware.flaremap.core.mvi.Reducer
import com.raddware.flaremap.core.mvi.ScreenPhase

/**
 * The list's only State writer (MVI-05). The list shows something while it has an active or an archived illness, so
 * only archived illnesses is `Content` too, under its heading. A failure with illnesses shown keeps them in `Content`
 * and is the refresh notice (MVI-02), decided here from the State it lands on. No phase change clears a notice; only
 * `NoticeCleared` does. Rows for another day than the shown ones raise the day-changed dialog; the first rows, and
 * rows for the same day (a retry, another person), do not.
 */
internal object IllnessesReducer : Reducer<IllnessesState, IllnessesPartial> {
    override fun reduce(state: IllnessesState, partial: IllnessesPartial): IllnessesState = when (partial) {
        IllnessesPartial.Loading ->
            if (state.hasIllnesses()) state.copy(phase = refreshing) else state.copy(phase = ScreenPhase.Loading)

        is IllnessesPartial.Loaded -> state.copy(
            phase = if (partial.active.isEmpty() && partial.archived.isEmpty()) ScreenPhase.Empty else shown,
            active = partial.active,
            archived = partial.archived,
            day = partial.day,
            dayChanged = state.dayChanged || (state.day != null && state.day != partial.day),
        )

        is IllnessesPartial.Failed ->
            if (state.hasIllnesses()) {
                state.copy(phase = shown, notice = IllnessesNotice.RefreshFailed)
            } else {
                state.copy(phase = ScreenPhase.Error(partial.error))
            }

        IllnessesPartial.IllnessGone -> state.copy(notice = IllnessesNotice.IllnessGone)

        IllnessesPartial.NoticeCleared -> state.copy(notice = null)

        is IllnessesPartial.OpenIllnessChanged -> state.copy(openIllnessId = partial.id)

        IllnessesPartial.DayChangedClosed -> state.copy(dayChanged = false)
    }

    private fun IllnessesState.hasIllnesses(): Boolean = active.isNotEmpty() || archived.isNotEmpty()

    private val refreshing = ScreenPhase.Content(isRefreshing = true)
    private val shown = ScreenPhase.Content()
}
