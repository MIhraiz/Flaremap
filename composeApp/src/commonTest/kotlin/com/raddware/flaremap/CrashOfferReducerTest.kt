package com.raddware.flaremap

import kotlin.test.Test
import kotlin.test.assertEquals

/** Each partial over each state (MVI-06): a record offers it, and any answer ends the offer for the run. */
class CrashOfferReducerTest {
    private val states = listOf(true, false).flatMap { desktop ->
        listOf(true, false).map { offered -> CrashOfferState(isDesktop = desktop, isOffered = offered) }
    }

    @Test
    fun aRecordOffersItAndAnAnswerEndsIt() {
        for (state in states) {
            assertEquals(state.copy(isOffered = true), CrashOfferReducer.reduce(state, CrashOfferPartial.Offered))
            assertEquals(state.copy(isOffered = false), CrashOfferReducer.reduce(state, CrashOfferPartial.Answered))
        }
    }
}
