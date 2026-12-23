package com.raddware.flaremap

import com.raddware.flaremap.core.mvi.Reducer

/** The offer's only State writer (MVI-05): a found record offers it, and any answer ends the offer for this run. */
internal object CrashOfferReducer : Reducer<CrashOfferState, CrashOfferPartial> {
    override fun reduce(state: CrashOfferState, partial: CrashOfferPartial): CrashOfferState = when (partial) {
        CrashOfferPartial.Offered -> state.copy(isOffered = true)
        CrashOfferPartial.Answered -> state.copy(isOffered = false)
    }
}
