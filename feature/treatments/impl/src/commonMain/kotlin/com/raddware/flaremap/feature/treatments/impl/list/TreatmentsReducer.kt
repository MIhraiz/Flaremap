package com.raddware.flaremap.feature.treatments.impl.list

import com.raddware.flaremap.core.mvi.Reducer
import com.raddware.flaremap.core.mvi.ScreenPhase

/**
 * The list's only State writer (MVI-05). A failure with treatments shown keeps them in `Content` and is the refresh
 * notice (MVI-02), decided here from the State it lands on. No phase change clears a notice; only `NoticeCleared`
 * does.
 */
internal object TreatmentsReducer : Reducer<TreatmentsState, TreatmentsPartial> {
    override fun reduce(state: TreatmentsState, partial: TreatmentsPartial): TreatmentsState = when (partial) {
        TreatmentsPartial.Loading -> state.copy(
            phase = if (state.treatments.isEmpty()) ScreenPhase.Loading else ScreenPhase.Content(isRefreshing = true),
        )

        is TreatmentsPartial.Loaded -> state.copy(
            phase = if (partial.treatments.isEmpty()) ScreenPhase.Empty else ScreenPhase.Content(),
            treatments = partial.treatments,
        )

        is TreatmentsPartial.Failed ->
            if (state.treatments.isEmpty()) {
                state.copy(phase = ScreenPhase.Error(partial.error))
            } else {
                state.copy(phase = ScreenPhase.Content(), notice = TreatmentsNotice.RefreshFailed)
            }

        TreatmentsPartial.TreatmentGone -> state.copy(notice = TreatmentsNotice.TreatmentGone)

        TreatmentsPartial.TreatmentNotInUse -> state.copy(notice = TreatmentsNotice.NotInUse)

        TreatmentsPartial.NoticeCleared -> state.copy(notice = null)

        is TreatmentsPartial.OpenTreatmentChanged -> state.copy(openTreatmentId = partial.id)
    }
}
