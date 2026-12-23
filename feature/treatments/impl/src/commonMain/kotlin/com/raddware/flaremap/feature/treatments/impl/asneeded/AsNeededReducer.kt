package com.raddware.flaremap.feature.treatments.impl.asneeded

import com.raddware.flaremap.core.mvi.Reducer
import com.raddware.flaremap.core.mvi.ScreenPhase

/**
 * The as-needed log's only State writer (MVI-05). A failure with the form shown changes nothing: the form stays, and
 * a save says what went wrong itself (MVI-02). The too-long error goes once the reason fits. A log that has left
 * changes no more.
 * The reason and the discard question change only while the form is shown and no save runs, and a save starts and is
 * refused only on a shown form.
 */
internal object AsNeededReducer : Reducer<AsNeededState, AsNeededPartial> {
    override fun reduce(state: AsNeededState, partial: AsNeededPartial): AsNeededState =
        if (state.hasLeft) state else changed(state, partial)

    private fun changed(state: AsNeededState, partial: AsNeededPartial): AsNeededState = when (partial) {
        AsNeededPartial.Loading ->
            if (state.phase is ScreenPhase.Content) state else state.copy(phase = ScreenPhase.Loading)

        is AsNeededPartial.Loaded -> state.copy(phase = ScreenPhase.Content(), name = partial.name)

        is AsNeededPartial.Failed ->
            if (state.phase is ScreenPhase.Content) state else state.copy(phase = ScreenPhase.Error(partial.error))

        AsNeededPartial.Removed ->
            state.copy(phase = ScreenPhase.Error(AsNeededFailure.Removed), saving = false, confirmDiscard = false)

        is AsNeededPartial.ReasonChanged -> if (state.isEditable) typed(state, partial.reason) else state

        AsNeededPartial.Saving ->
            if (state.phase is ScreenPhase.Content) {
                state.copy(saving = true, error = null, confirmDiscard = false)
            } else {
                state
            }

        is AsNeededPartial.Rejected ->
            if (state.phase is ScreenPhase.Content) state.copy(saving = false, error = partial.error) else state

        AsNeededPartial.DiscardAsked -> if (state.isEditable) state.copy(confirmDiscard = true) else state

        AsNeededPartial.DiscardDismissed -> state.copy(confirmDiscard = false)

        AsNeededPartial.Left -> state.copy(hasLeft = true, saving = false, confirmDiscard = false)
    }

    private val AsNeededState.isEditable: Boolean get() = phase is ScreenPhase.Content && !saving

    private fun typed(state: AsNeededState, reason: String): AsNeededState {
        val typed = state.copy(reason = reason)
        val fitsNow = typed.error == AsNeededError.ReasonTooLong && typed.isReasonValid
        return if (fitsNow) typed.copy(error = null) else typed
    }
}
