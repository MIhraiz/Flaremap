package com.raddware.flaremap.feature.demo.impl.gap

import com.raddware.flaremap.core.mvi.Reducer
import com.raddware.flaremap.core.mvi.ScreenPhase

/**
 * The demo's Reducer, shared by the sketch and the candidate. It throws on [GapPartial.Unreducible] on purpose, to
 * show gap 2; any other Reducer is total and never throws (MVI-05).
 */
internal class GapReducer : Reducer<GapState, GapPartial> {
    override fun reduce(state: GapState, partial: GapPartial): GapState = when (partial) {
        GapPartial.Started -> state.copy(phase = ScreenPhase.Content())
        GapPartial.ProcessorFailed -> state.copy(processorFailures = state.processorFailures + 1)
        GapPartial.StillWorking -> state.copy(stillWorking = state.stillWorking + 1)
        GapPartial.Counted -> state.copy(count = state.count + 1)
        GapPartial.Unreducible -> error("The demo's Reducer throws here (gap 2)")
        is GapPartial.FormEdited -> state.copy(form = partial.text)
        is GapPartial.FormSaved -> state.copy(saved = partial.text, saves = state.saves + 1)
        is GapPartial.ValueSet -> state.copy(value = partial.value, valuesApplied = state.valuesApplied + 1)
        GapPartial.UndoOffered -> state.copy(undoOffered = true, offersMade = state.offersMade + 1)
        GapPartial.OfferSent -> state.copy(offersMade = state.offersMade + 1)
        GapPartial.UndoAcknowledged -> state.copy(undoOffered = false)
    }
}
