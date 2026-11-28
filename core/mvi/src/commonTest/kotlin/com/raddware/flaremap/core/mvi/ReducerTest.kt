package com.raddware.flaremap.core.mvi

import kotlin.test.Test
import kotlin.test.assertEquals

class ReducerTest {
    private data class Counter(val count: Int = 0, val phase: ScreenPhase = ScreenPhase.Loading)

    private sealed interface Change {
        data class Add(val amount: Int) : Change

        data object Show : Change
    }

    private val reducer = Reducer<Counter, Change> { state, partial ->
        when (partial) {
            is Change.Add -> state.copy(count = state.count + partial.amount)
            Change.Show -> state.copy(phase = ScreenPhase.Content())
        }
    }

    @Test
    fun aLambdaReducesStateAndPartialIntoTheNextState() {
        assertEquals(Counter(count = 3), reducer.reduce(Counter(count = 1), Change.Add(2)))
    }

    @Test
    fun aReducerOfAPartialTypeAcceptsItsSubtypes() {
        val addOnly: Reducer<Counter, Change.Add> = reducer

        assertEquals(Counter(count = 2), addOnly.reduce(Counter(), Change.Add(2)))
    }
}
