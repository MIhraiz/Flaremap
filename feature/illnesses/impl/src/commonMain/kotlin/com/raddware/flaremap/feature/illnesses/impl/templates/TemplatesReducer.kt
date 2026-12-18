package com.raddware.flaremap.feature.illnesses.impl.templates

import com.raddware.flaremap.core.mvi.Reducer
import com.raddware.flaremap.core.mvi.ScreenPhase

/**
 * The templates screen's only State writer (MVI-05). Blank is always offered, so templates are `Content` even when
 * there are none. A load while content is shown refreshes it, and a failure then keeps it and is the refresh notice
 * (MVI-02), decided here from the phase it lands on. No phase change clears a notice; only `NoticeCleared` does.
 */
internal object TemplatesReducer : Reducer<TemplatesState, TemplatesPartial> {
    override fun reduce(state: TemplatesState, partial: TemplatesPartial): TemplatesState = when (partial) {
        TemplatesPartial.Loading ->
            state.copy(phase = if (state.phase is ScreenPhase.Content) refreshing else ScreenPhase.Loading)

        is TemplatesPartial.Loaded -> state.copy(phase = shown, templates = partial.templates)

        is TemplatesPartial.Failed ->
            if (state.phase is ScreenPhase.Content) {
                state.copy(phase = shown, notice = TemplatesNotice.RefreshFailed)
            } else {
                state.copy(phase = ScreenPhase.Error(partial.error))
            }

        TemplatesPartial.NoticeCleared -> state.copy(notice = null)
    }

    private val refreshing = ScreenPhase.Content(isRefreshing = true)
    private val shown = ScreenPhase.Content()
}
