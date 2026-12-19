package com.raddware.flaremap.feature.today.impl.today

import com.raddware.flaremap.core.mvi.Reducer
import com.raddware.flaremap.core.mvi.ScreenPhase

/**
 * Today's only State writer (MVI-05). Once Today is shown, with a person or with nobody, loading again changes nothing
 * and a failure keeps what is shown and is the refresh notice (MVI-02). No phase change clears a notice; only
 * `NoticeCleared` does.
 */
internal object TodayReducer : Reducer<TodayState, TodayPartial> {
    override fun reduce(state: TodayState, partial: TodayPartial): TodayState = when (partial) {
        TodayPartial.Loading -> if (state.isShown) state else state.copy(phase = ScreenPhase.Loading)

        is TodayPartial.Loaded -> state.copy(
            phase = ScreenPhase.Content(),
            person = partial.person,
            isOutOfDate = false,
        )

        is TodayPartial.Failed ->
            if (state.isShown) {
                state.copy(notice = TodayNotice.RefreshFailed, isOutOfDate = true)
            } else {
                state.copy(phase = ScreenPhase.Error(partial.error))
            }

        TodayPartial.NoticeCleared -> state.copy(notice = null)
    }

    /** Whether a person or nobody has loaded; nobody is shown too, so [TodayState.person] cannot tell. */
    private val TodayState.isShown: Boolean get() = phase is ScreenPhase.Content
}
