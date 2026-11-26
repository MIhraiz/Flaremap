package com.raddware.flaremap.core.common

import kotlin.test.Test
import kotlin.test.assertEquals

class OutcomeTest {
    @Test
    fun successCarriesItsValue() {
        assertEquals("value", describe(Outcome.Success("value")))
    }

    @Test
    fun failureCarriesItsErrorForAnyValueType() {
        assertEquals("NotAvailable", describe(Outcome.Failure(AppError.NotAvailable)))
    }

    private fun describe(outcome: Outcome<String>): String = when (outcome) {
        is Outcome.Success -> outcome.value
        is Outcome.Failure -> outcome.error.toString()
    }
}
