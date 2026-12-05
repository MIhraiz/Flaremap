package com.raddware.flaremap.core.analysis

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import kotlin.test.Test
import kotlin.test.assertEquals

/** The module is built and tested on every target, and sees `core:common`, its one dependency (P1 plan, decision 2). */
class AnalysisModuleTest {
    @Test
    fun theResultTypesOfCoreCommonAreAvailable() {
        val outcome: Outcome<Int> = Outcome.Failure(AppError.NotAvailable)

        assertEquals(Outcome.Failure(AppError.NotAvailable), outcome)
    }
}
