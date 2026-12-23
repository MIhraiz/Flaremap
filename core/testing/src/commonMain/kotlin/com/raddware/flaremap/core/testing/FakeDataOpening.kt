package com.raddware.flaremap.core.testing

import com.raddware.flaremap.core.data.onboarding.StartPoint
import com.raddware.flaremap.core.data.opening.DataOpening
import com.raddware.flaremap.core.data.opening.DataState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * A [DataOpening] that is in [first], open with a person unless given, and answers each [open] with the next of
 * [answers], the last one again after that. Data that is open stays open.
 */
public class FakeDataOpening(
    private val first: DataState = DataState.Opened(StartPoint.App),
    private vararg val answers: DataState,
) : DataOpening {
    private val current = MutableStateFlow(first)

    override val state: StateFlow<DataState> = current.asStateFlow()

    /** How many times [open] was called. */
    public var attempts: Int = 0
        private set

    override suspend fun open(): DataState {
        val answer = answers.getOrNull(minOf(attempts, answers.lastIndex)) ?: first
        attempts++
        arrive(answer)
        return current.value
    }

    /** The first attempt, or one made elsewhere, ends with [answer]. */
    public fun arrive(answer: DataState) {
        if (current.value !is DataState.Opened) current.value = answer
    }
}
