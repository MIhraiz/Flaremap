package com.raddware.flaremap.feature.demodetail.impl

import com.raddware.flaremap.core.mvi.Reducer
import com.raddware.flaremap.core.mvi.ScreenPhase

/**
 * The detail's only State writer (MVI-05). A found item with no text is `Empty` and keeps its detail, so its name
 * shows (L2). A failure with the detail shown keeps it (MVI-02); with nothing shown it is the failure's own error.
 * A removed item always replaces the detail with its error (E3), shown or not (owner, 2026-12-03; ADR 0010). Any
 * other failure with the detail shown is the refresh notice (E5), decided here from the State it lands on. No phase
 * change clears a notice; only `NoticeCleared` does.
 */
internal object DemoDetailReducer : Reducer<DemoDetailState, DemoDetailPartial> {
    override fun reduce(state: DemoDetailState, partial: DemoDetailPartial): DemoDetailState = when (partial) {
        // A detail already shown stays visible while it loads again: refreshing, or still empty with its name.
        DemoDetailPartial.Loading -> {
            val detail = state.detail
            when {
                detail == null -> state.copy(phase = ScreenPhase.Loading)
                detail.note.isBlank() -> state.copy(phase = ScreenPhase.Empty)
                else -> state.copy(phase = refreshing)
            }
        }

        is DemoDetailPartial.Loaded -> state.copy(phase = phaseOf(partial.detail), detail = partial.detail)

        is DemoDetailPartial.Failed -> {
            val detail = state.detail
            when {
                partial.error == DemoDetailFailure.Removed -> state.copy(phase = removed, detail = null)
                detail == null -> state.copy(phase = ScreenPhase.Error(partial.error))
                else -> state.copy(phase = phaseOf(detail), notice = DemoDetailNotice.RefreshFailed)
            }
        }

        DemoDetailPartial.NoticeCleared -> state.copy(notice = null)
    }

    private fun phaseOf(detail: DemoDetail): ScreenPhase = if (detail.note.isBlank()) ScreenPhase.Empty else shown

    private val removed = ScreenPhase.Error(DemoDetailFailure.Removed)
    private val refreshing = ScreenPhase.Content(isRefreshing = true)
    private val shown = ScreenPhase.Content()
}
