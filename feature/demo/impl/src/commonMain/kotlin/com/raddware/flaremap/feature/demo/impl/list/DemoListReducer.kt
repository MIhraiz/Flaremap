package com.raddware.flaremap.feature.demo.impl.list

import com.raddware.flaremap.core.mvi.Reducer
import com.raddware.flaremap.core.mvi.ScreenPhase

/** The list's only State writer (MVI-05). A failure with items shown keeps them in `Content` (MVI-02). */
internal object DemoListReducer : Reducer<DemoListState, DemoListPartial> {
    override fun reduce(state: DemoListState, partial: DemoListPartial): DemoListState = when (partial) {
        DemoListPartial.Loading ->
            if (state.items.isEmpty()) state.copy(phase = ScreenPhase.Loading) else state.copy(phase = refreshing)

        is DemoListPartial.Loaded -> state.copy(
            phase = if (partial.items.isEmpty()) ScreenPhase.Empty else ScreenPhase.Content(),
            items = partial.items,
        )

        is DemoListPartial.Failed ->
            if (state.items.isEmpty()) {
                state.copy(phase = ScreenPhase.Error(partial.error))
            } else {
                state.copy(
                    phase = shown,
                )
            }
    }

    private val refreshing = ScreenPhase.Content(isRefreshing = true)
    private val shown = ScreenPhase.Content()
}
