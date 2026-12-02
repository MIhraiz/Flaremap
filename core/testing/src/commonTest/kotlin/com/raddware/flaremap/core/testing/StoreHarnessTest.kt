package com.raddware.flaremap.core.testing

import com.raddware.flaremap.core.mvi.IntentPolicy
import com.raddware.flaremap.core.mvi.Output
import com.raddware.flaremap.core.mvi.Processor
import com.raddware.flaremap.core.mvi.Reducer
import com.raddware.flaremap.core.mvi.StoreFailure
import com.raddware.flaremap.core.mvi.StoreLogic
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.time.Duration.Companion.milliseconds

/** The harness on a State that lists the values applied; a negative value makes the Reducer throw. */
class StoreHarnessTest {
    private var processed = 0

    /** Emits the value as a Partial and as an Effect; 0 makes it throw. */
    private inner class AddProcessor : Processor<Int, List<Int>, Int, String> {
        override fun process(intent: Int, state: () -> List<Int>): Flow<Output<Int, String>> = flow {
            processed++
            delay(10.milliseconds)
            check(intent != 0) { "zero" }
            emit(Output.Partial(intent))
            emit(Output.Effect("added $intent"))
        }

        /** A Partial of [FAILED]. */
        override fun failureOutput(intent: Int, failure: Throwable): Output<Int, String> = Output.Partial(FAILED)
    }

    private val logic = StoreLogic(
        AddProcessor(),
        Reducer<List<Int>, Int> { state, value ->
            check(value >= 0) { "negative" }
            state + value
        },
        { IntentPolicy.Concurrent },
    )

    @Test
    fun aDispatchedIntentIsAppliedAndItsEffectRecordedOnceTheSchedulerAdvances() = runTest {
        val harness = StoreHarness(this, emptyList(), logic)

        harness.dispatch(1)
        runCurrent()
        assertEquals(emptyList(), harness.state)

        advanceUntilIdle()
        harness.dispatch(2)
        advanceUntilIdle()

        assertEquals(listOf(1, 2), harness.state)
        assertEquals(listOf("added 1", "added 2"), harness.effects)
        assertEquals(emptyList(), harness.failures)
    }

    @Test
    fun itStartsFromTheGivenStateAndRunsTheStartIntents() = runTest {
        val harness = StoreHarness(this, listOf(7), logic, startIntents = listOf(1, 2))

        assertEquals(listOf(7), harness.state)
        advanceUntilIdle()

        assertEquals(listOf(7, 1, 2), harness.state)
        assertEquals(listOf("added 1", "added 2"), harness.effects)
    }

    @Test
    fun aProcessorFailureIsRecordedAndTheStoreGoesOn() = runTest {
        val harness = StoreHarness(this, emptyList(), logic)

        harness.dispatch(0)
        advanceUntilIdle()
        harness.dispatch(3)
        advanceUntilIdle()

        assertIs<StoreFailure.InProcessor>(harness.failures.single())
        assertEquals(listOf(FAILED, 3), harness.state)
    }

    @Test
    fun withFailFastOffAReducerFailureIsRecorded() = runTest {
        val harness = StoreHarness(this, emptyList(), logic, failFast = false)

        harness.dispatch(-1)
        advanceUntilIdle()
        harness.dispatch(3)
        advanceUntilIdle()

        assertIs<StoreFailure.InReducer>(harness.failures.single())
        assertEquals(listOf(3), harness.state)
    }

    @Test
    fun byDefaultAReducerFailureFailsTheTest() {
        val failure = assertFailsWith<IllegalStateException> {
            runTest {
                StoreHarness(this, emptyList(), logic).dispatch(-1)
                advanceUntilIdle()
            }
        }

        assertEquals("negative", failure.message)
    }

    @Test
    fun afterCancelADispatchDoesNothing() = runTest {
        val harness = StoreHarness(this, emptyList(), logic)

        harness.cancel()
        harness.dispatch(1)
        advanceUntilIdle()

        assertEquals(0, processed)
        assertEquals(emptyList(), harness.state)
    }

    private companion object {
        const val FAILED = 99
    }
}
