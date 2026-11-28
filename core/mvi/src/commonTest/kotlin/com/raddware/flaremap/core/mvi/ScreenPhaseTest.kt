package com.raddware.flaremap.core.mvi

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals

class ScreenPhaseTest {
    @Test
    fun contentIsNotRefreshingByDefault() {
        assertFalse(ScreenPhase.Content().isRefreshing)
    }

    @Test
    fun phasesWithEqualValuesAreEqual() {
        assertEquals<ScreenPhase>(ScreenPhase.Error(ScreenError.Offline), ScreenPhase.Error(ScreenError.Offline))
        assertEquals<ScreenPhase>(ScreenPhase.Content(isRefreshing = true), ScreenPhase.Content(isRefreshing = true))
    }

    @Test
    fun errorCarriesItsScreenError() {
        assertEquals(ScreenError.Offline, ScreenPhase.Error(ScreenError.Offline).error)
        assertNotEquals<ScreenPhase>(ScreenPhase.Error(ScreenError.Offline), ScreenPhase.Error(ScreenError.Unexpected))
    }

    @Test
    fun everyPhaseIsHandledWithoutAnElseBranch() {
        val phases = listOf(
            ScreenPhase.Loading,
            ScreenPhase.Empty,
            ScreenPhase.Error(ScreenError.Unexpected),
            ScreenPhase.Content(isRefreshing = true),
        )

        assertEquals(listOf("loading", "empty", "error Unexpected", "content true"), phases.map(::describe))
    }

    @Test
    fun everyScreenErrorIsHandledWithoutAnElseBranch() {
        val errors = listOf(ScreenError.Offline, ScreenError.Unexpected)

        assertEquals(listOf("offline", "unexpected"), errors.map(::describe))
    }

    private fun describe(phase: ScreenPhase): String = when (phase) {
        ScreenPhase.Loading -> "loading"
        ScreenPhase.Empty -> "empty"
        is ScreenPhase.Error -> "error ${phase.error}"
        is ScreenPhase.Content -> "content ${phase.isRefreshing}"
    }

    private fun describe(error: ScreenError): String = when (error) {
        ScreenError.Offline -> "offline"
        ScreenError.Unexpected -> "unexpected"
    }
}
