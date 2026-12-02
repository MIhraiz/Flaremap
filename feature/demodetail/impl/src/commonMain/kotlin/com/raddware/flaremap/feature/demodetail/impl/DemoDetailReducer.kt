package com.raddware.flaremap.feature.demodetail.impl

import com.raddware.flaremap.core.mvi.Reducer
import com.raddware.flaremap.core.mvi.ScreenPhase

/** The detail's only State writer (MVI-05). A failure with the detail shown keeps it in `Content` (MVI-02). */
internal object DemoDetailReducer : Reducer<DemoDetailState, DemoDetailPartial> {
    override fun reduce(state: DemoDetailState, partial: DemoDetailPartial): DemoDetailState = when (partial) {
        DemoDetailPartial.Loading ->
            if (state.detail == null) state.copy(phase = ScreenPhase.Loading) else state.copy(phase = refreshing)

        is DemoDetailPartial.Loaded -> state.copy(phase = shown, detail = partial.detail)

        DemoDetailPartial.NotFound -> state.copy(phase = ScreenPhase.Empty, detail = null)

        is DemoDetailPartial.Failed ->
            if (state.detail ==
                null
            ) {
                state.copy(phase = ScreenPhase.Error(partial.error))
            } else {
                state.copy(phase = shown)
            }
    }

    private val refreshing = ScreenPhase.Content(isRefreshing = true)
    private val shown = ScreenPhase.Content()
}
