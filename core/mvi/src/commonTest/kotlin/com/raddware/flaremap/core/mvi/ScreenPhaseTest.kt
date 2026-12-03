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
        val errors = listOf(ScreenError.Offline, ScreenError.Unexpected, TestFailure.DidNotLoad)

        assertEquals(listOf("offline", "unexpected", "specific DidNotLoad"), errors.map(::describe))
    }

    @Test
    fun errorCarriesAFeatureOwnFailure() {
        val phase: ScreenPhase = ScreenPhase.Error(TestFailure.Removed)

        assertEquals<ScreenPhase>(ScreenPhase.Error(TestFailure.Removed), phase)
        assertNotEquals<ScreenPhase>(ScreenPhase.Error(TestFailure.DidNotLoad), phase)
        assertNotEquals<ScreenPhase>(ScreenPhase.Error(ScreenError.Unexpected), phase)
    }

    @Test
    fun aFeatureOwnFailureIsHandledByItsOwnWhenWithoutAnElseBranch() {
        val failures = listOf(TestFailure.DidNotLoad, TestFailure.Removed)

        assertEquals(listOf("did not load", "removed"), failures.map(::describe))
    }

    /** A feature's own failure kinds, declared as ADR 0010 decision 2 says. */
    private sealed interface TestFailure : ScreenError.Specific {
        data object DidNotLoad : TestFailure

        data object Removed : TestFailure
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
        is ScreenError.Specific -> "specific $error"
    }

    private fun describe(failure: TestFailure): String = when (failure) {
        TestFailure.DidNotLoad -> "did not load"
        TestFailure.Removed -> "removed"
    }
}
