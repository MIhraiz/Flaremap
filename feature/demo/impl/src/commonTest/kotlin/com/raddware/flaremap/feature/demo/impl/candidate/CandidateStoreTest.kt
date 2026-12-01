package com.raddware.flaremap.feature.demo.impl.candidate

import com.raddware.flaremap.core.mvi.Reducer
import com.raddware.flaremap.core.testing.TestAppDispatchers
import com.raddware.flaremap.feature.demo.impl.sketch.Output
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/** The candidate Store's policies and failure handling, on a State that lists the values applied, in order. */
class CandidateStoreTest {
    private data class Work(val value: Int, val time: Duration = Duration.ZERO, val fails: Throwable? = null)

    private val failures = mutableListOf<StoreFailure>()
    private var started = 0

    private val processor = Processor<Work, List<Int>, Int, String> { work, _ ->
        flow {
            started++
            delay(work.time)
            work.fails?.let { throw it }
            emit(Output.Partial(work.value))
            emit(Output.Effect("tick"))
        }
    }
    private val reducer = Reducer<List<Int>, Int> { state, value -> state + value }

    private fun TestScope.store(policy: IntentPolicy) = Store(
        initialState = emptyList(),
        processor = processor,
        reducer = reducer,
        policy = { policy },
        config = StoreConfig(failFast = false) { failures += it },
        scope = CoroutineScope(SupervisorJob(backgroundScope.coroutineContext.job) + mainDispatcher()),
    )

    private fun TestScope.mainDispatcher() = TestAppDispatchers(testScheduler).main

    @Test
    fun concurrentAppliesResultsInCompletionOrder() = runTest {
        val store = store(IntentPolicy.Concurrent)
        store.dispatch(Work(1, 200.milliseconds))
        store.dispatch(Work(2, 100.milliseconds))
        advanceUntilIdle()

        assertEquals(listOf(2, 1), store.state.value)
    }

    @Test
    fun onceIgnoresARepeatWhileTheFirstRunsAndRunsAgainAfterIt() = runTest {
        val store = store(IntentPolicy.Once("k"))
        store.dispatch(Work(1, 100.milliseconds))
        store.dispatch(Work(2, 100.milliseconds))
        advanceUntilIdle()

        assertEquals(listOf(1), store.state.value)
        assertEquals(1, started)

        store.dispatch(Work(3))
        advanceUntilIdle()

        assertEquals(listOf(1, 3), store.state.value)
    }

    @Test
    fun latestCancelsThePreviousOne() = runTest {
        val store = store(IntentPolicy.Latest("k"))
        store.dispatch(Work(1, 200.milliseconds))
        store.dispatch(Work(2, 100.milliseconds))
        advanceUntilIdle()

        assertEquals(listOf(2), store.state.value)
    }

    @Test
    fun orderedAppliesResultsInSubmissionOrderThoughBothRunAtOnce() = runTest {
        val store = store(IntentPolicy.Ordered("k"))
        store.dispatch(Work(1, 200.milliseconds))
        store.dispatch(Work(2, 100.milliseconds))
        runCurrent()

        assertEquals(2, started)

        advanceUntilIdle()

        assertEquals(listOf(1, 2), store.state.value)
        assertEquals(200L, testScheduler.currentTime)
    }

    @Test
    fun orderedGoesOnAfterAnEarlierOneFails() = runTest {
        val store = store(IntentPolicy.Ordered("k"))
        store.dispatch(Work(1, 200.milliseconds, fails = IllegalStateException()))
        store.dispatch(Work(2, 100.milliseconds))
        advanceUntilIdle()

        assertEquals(listOf(2), store.state.value)
        assertEquals(1, failures.size)
    }

    @Test
    fun aCancellationThrownByTheProcessorIsNotReportedAndTheStoreGoesOn() = runTest {
        val store = store(IntentPolicy.Concurrent)
        store.dispatch(Work(1, fails = CancellationException("stopped")))
        store.dispatch(Work(2))
        advanceUntilIdle()

        assertEquals(emptyList(), failures)
        assertEquals(listOf(2), store.state.value)
    }

    @Test
    fun anEffectSentWhileTheCollectorIsStoppedIsDeliveredOnceWhenItStartsAndNotReplayed() = runTest {
        val store = store(IntentPolicy.Concurrent)
        val collecting = MutableStateFlow(false)
        val received = mutableListOf<String>()
        foreground().launch { collectEffects(store.effects, collecting) { received += it } }

        store.dispatch(Work(1))
        advanceUntilIdle()
        assertEquals(emptyList(), received)

        collecting.value = true
        advanceUntilIdle()
        assertEquals(listOf("tick"), received)

        collecting.value = false
        advanceUntilIdle()
        collecting.value = true
        advanceUntilIdle()
        assertEquals(listOf("tick"), received)
    }
}

/** A scope that ends with the test but whose work `advanceUntilIdle` waits for, unlike `backgroundScope`'s. */
private fun TestScope.foreground(): CoroutineScope =
    CoroutineScope(SupervisorJob(backgroundScope.coroutineContext.job) + TestAppDispatchers(testScheduler).main)
