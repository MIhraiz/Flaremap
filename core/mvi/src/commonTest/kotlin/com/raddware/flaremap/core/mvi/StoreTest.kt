package com.raddware.flaremap.core.mvi

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/**
 * The harness tests of `standards.md` (MVI-07 to MVI-13, NAV-05) against the real Store, on a State that lists the
 * values applied, in order. The policy cases run on a queued and on an eager (unconfined) dispatcher.
 */
class StoreTest {
    private data class Work(
        val value: Int,
        val time: Duration = Duration.ZERO,
        val fails: Throwable? = null,
        val policy: IntentPolicy = IntentPolicy.Concurrent,
    )

    /** Applies each value; [CANCELS] makes the Reducer throw a cancellation, any other negative one a failure. */
    private val reducer = Reducer<List<Int>, Int> { state, value ->
        if (value == CANCELS) throw CancellationException("reducer")
        check(value >= 0) { "negative" }
        state + value
    }

    /** Reads State after its time, then emits its value as a Partial and what it read as an Effect. */
    private inner class WorkProcessor : Processor<Work, List<Int>, Int, String> {
        override fun process(intent: Work, state: () -> List<Int>): Flow<Output<Int, String>> = flow {
            started++
            delay(intent.time)
            intent.fails?.let { throw it }
            val read = state()
            emit(Output.Partial(intent.value))
            emit(Output.Effect("${intent.value} read $read"))
            finished++
        }

        /** A Partial of [FAILED]. */
        override fun failureOutput(intent: Work, failure: Throwable): Output<Int, String> = Output.Partial(FAILED)
    }

    private val failures = mutableListOf<StoreFailure>()
    private val uncaught = mutableListOf<Throwable>()
    private var started = 0
    private var finished = 0

    private fun TestScope.store(
        failFast: Boolean = false,
        eager: Boolean = false,
        initialState: List<Int> = emptyList(),
        startIntents: List<Work> = emptyList(),
    ): Pair<Store<List<Int>, Work, Int, String>, CoroutineScope> {
        val dispatcher: CoroutineDispatcher =
            if (eager) UnconfinedTestDispatcher(testScheduler) else StandardTestDispatcher(testScheduler)
        val scope = CoroutineScope(
            SupervisorJob(backgroundScope.coroutineContext.job) + dispatcher +
                CoroutineExceptionHandler { _, failure -> uncaught += failure },
        )
        val logic = StoreLogic(WorkProcessor(), reducer, Work::policy)
        return Store(initialState, logic, StoreConfig(failFast) { failures += it }, scope, startIntents) to scope
    }

    @Test
    fun processorThrows() = runTest {
        val (store) = store()
        val failure = IllegalStateException("boom")

        store.dispatch(Work(1, fails = failure))
        advanceUntilIdle()

        assertEquals(listOf<StoreFailure>(StoreFailure.InProcessor(failure)), failures)
        assertEquals(listOf(FAILED), store.state.value)
        assertEquals(emptyList(), uncaught)
    }

    @Test
    fun aFailureOutputThatThrowsIsReportedTooAndNothingIsEmitted() = runTest {
        val first = IllegalStateException("process")
        val second = IllegalArgumentException("failure output")
        val broken = object : Processor<Work, List<Int>, Int, String> {
            override fun process(intent: Work, state: () -> List<Int>): Flow<Output<Int, String>> = flow {
                if (intent.value < 0) throw first
                emit(Output.Partial(intent.value))
            }

            override fun failureOutput(intent: Work, failure: Throwable): Output<Int, String> = throw second
        }
        val scope = childScope()
        val store =
            Store(emptyList(), StoreLogic(broken, reducer, Work::policy), StoreConfig(false) { failures += it }, scope)

        store.dispatch(Work(-5))
        advanceUntilIdle()
        store.dispatch(Work(2))
        advanceUntilIdle()

        assertEquals(listOf<StoreFailure>(StoreFailure.InProcessor(first), StoreFailure.InProcessor(second)), failures)
        assertEquals(listOf(2), store.state.value)
    }

    @Test
    fun processorThrowsNextIntentReduces() = runTest {
        val (store) = store()

        store.dispatch(Work(1, fails = IllegalStateException()))
        advanceUntilIdle()
        store.dispatch(Work(2))
        advanceUntilIdle()

        assertEquals(listOf(FAILED, 2), store.state.value)
    }

    @Test
    fun processorThrowsIsReportedAndGoesOnEvenWithFailFast() = runTest {
        val (store) = store(failFast = true)

        store.dispatch(Work(1, fails = IllegalStateException()))
        store.dispatch(Work(2))
        advanceUntilIdle()

        assertEquals(1, failures.size)
        assertEquals(listOf(FAILED, 2), store.state.value)
        assertEquals(emptyList(), uncaught)
    }

    @Test
    fun aCancellationThrownByTheProcessorIsNotReportedAndTheStoreGoesOn() = runTest {
        val (store) = store()

        store.dispatch(Work(1, fails = CancellationException("stopped")))
        store.dispatch(Work(2))
        advanceUntilIdle()

        assertEquals(emptyList(), failures)
        assertEquals(listOf(2), store.state.value)
    }

    @Test
    fun reducerThrows() = runTest {
        val (store) = store()

        store.dispatch(Work(-1))
        advanceUntilIdle()
        store.dispatch(Work(2))
        advanceUntilIdle()

        assertIs<StoreFailure.InReducer>(failures.single())
        assertEquals(listOf(2), store.state.value)
        assertEquals(emptyList(), uncaught)
    }

    @Test
    fun reducerThrowsWithFailFastStopsTheStoreAndIsRethrown() = runTest {
        val (store) = store(failFast = true)
        store.dispatch(Work(5, 300.milliseconds))
        store.dispatch(Work(-1))
        advanceUntilIdle()

        assertEquals("negative", uncaught.single().message)
        assertEquals(emptyList(), failures)
        assertEquals(2, started)
        // The running one is cancelled with the Store: only the failing one finished.
        assertEquals(1, finished)

        store.dispatch(Work(2))
        store.dispatch(Work(3, policy = IntentPolicy.Once("k")))
        advanceUntilIdle()

        assertEquals(2, started)
        assertEquals(emptyList(), store.state.value)
    }

    @Test
    fun aCancellationThrownByTheReducerIsReportedAsAFailureAndTheStoreGoesOn() = runTest {
        val (store) = store()

        store.dispatch(Work(CANCELS))
        advanceUntilIdle()
        store.dispatch(Work(2))
        advanceUntilIdle()

        assertIs<CancellationException>(assertIs<StoreFailure.InReducer>(failures.single()).cause)
        assertEquals(listOf(2), store.state.value)
        assertEquals(emptyList(), uncaught)
    }

    @Test
    fun aCancellationThrownByTheReducerWithFailFastIsRethrownWrappedAndStopsTheStore() = runTest {
        val (store) = store(failFast = true)

        store.dispatch(Work(CANCELS))
        advanceUntilIdle()
        store.dispatch(Work(2))
        advanceUntilIdle()

        val thrown = assertIs<IllegalStateException>(uncaught.single())
        assertIs<CancellationException>(thrown.cause)
        assertEquals(1, started)
        assertEquals(emptyList(), store.state.value)
    }

    @Test
    fun theProcessorReadsTheStateAtTheMomentItAsks() = runTest {
        val (store) = store()
        val effects = mutableListOf<String>()
        childScope().launch { store.effects.collect { effects += it } }

        store.dispatch(Work(1, 100.milliseconds))
        store.dispatch(Work(2))
        advanceUntilIdle()

        assertEquals(listOf("2 read []", "1 read [2]"), effects)
    }

    @Test
    fun effectWithoutCollectorIsDeliveredOnceNotReplayed() = runTest {
        val (store) = store()

        store.dispatch(Work(1))
        advanceUntilIdle()
        val first = async(StandardTestDispatcher(testScheduler)) { store.effects.take(1).toList() }
        advanceUntilIdle()
        val second = mutableListOf<String>()
        val late = childScope().launch {
            store.effects.collect { second += it }
        }
        advanceUntilIdle()
        late.cancel()

        assertEquals(listOf("1 read []"), first.await())
        assertEquals(emptyList(), second)
    }

    @Test
    fun cancelMidSaveWriteCompletes() = runTest {
        // `core:mvi` does not depend on `core:common`'s application scope; a test-local scope that outlives the Store
        // stands in for it.
        val outlives = childScope()
        var written = false
        val saving = Processor<Unit, Int, Int, Nothing> { _, _ ->
            flow {
                outlives.async {
                    delay(100.milliseconds)
                    written = true
                }.await()
                emit(Output.Partial(1))
            }
        }
        val scope = childScope()
        val logic = StoreLogic(saving, Reducer { _, value -> value }, { IntentPolicy.Concurrent })
        val store = Store(0, logic, StoreConfig(failFast = false) {}, scope)

        store.dispatch(Unit)
        runCurrent()
        scope.cancel()
        advanceUntilIdle()

        assertEquals(true, written)
        assertEquals(0, store.state.value)
    }

    @Test
    fun dispatchAfterCancelDoesNothing() = runTest {
        val (store, scope) = store()

        scope.cancel()
        store.dispatch(Work(1))
        store.dispatch(Work(2, policy = IntentPolicy.Once("k")))
        advanceUntilIdle()

        assertEquals(0, started)
        assertEquals(emptyList(), store.state.value)
    }

    @Test
    fun startsFromANonDefaultState() = runTest {
        val (store) = store(initialState = listOf(7))
        advanceUntilIdle()

        assertEquals(listOf(7), store.state.value)
    }

    @Test
    fun startIntentsAreDispatchedInOrderWhenTheStoreIsBuilt() = runTest {
        val (store) = store(initialState = listOf(7), startIntents = listOf(Work(1), Work(2)))
        advanceUntilIdle()

        assertEquals(listOf(7, 1, 2), store.state.value)
    }

    @Test
    fun concurrentAppliesResultsInCompletionOrder() = runTest { concurrent(eager = false) }

    @Test
    fun concurrentAppliesResultsInCompletionOrderEagerly() = runTest { concurrent(eager = true) }

    private fun TestScope.concurrent(eager: Boolean) {
        val (store) = store(eager = eager)
        store.dispatch(Work(1, 200.milliseconds))
        store.dispatch(Work(2, 100.milliseconds))
        advanceUntilIdle()

        assertEquals(listOf(2, 1), store.state.value)
    }

    @Test
    fun repeatedObserveIntentOneSubscription() = runTest { once(eager = false) }

    @Test
    fun repeatedObserveIntentOneSubscriptionEagerly() = runTest { once(eager = true) }

    private fun TestScope.once(eager: Boolean) {
        val (store) = store(eager = eager)
        val observe = IntentPolicy.Once("observe")
        store.dispatch(Work(1, 100.milliseconds, policy = observe))
        store.dispatch(Work(2, 100.milliseconds, policy = observe))
        advanceUntilIdle()

        assertEquals(1, started)
        assertEquals(listOf(1), store.state.value)

        store.dispatch(Work(3, policy = observe))
        advanceUntilIdle()

        assertEquals(listOf(1, 3), store.state.value)
    }

    @Test
    fun latestCancelsThePreviousOne() = runTest { latest(eager = false) }

    @Test
    fun latestCancelsThePreviousOneEagerly() = runTest { latest(eager = true) }

    private fun TestScope.latest(eager: Boolean) {
        val (store) = store(eager = eager)
        store.dispatch(Work(1, 200.milliseconds, policy = IntentPolicy.Latest("k")))
        store.dispatch(Work(2, 100.milliseconds, policy = IntentPolicy.Latest("k")))
        store.dispatch(Work(3, 300.milliseconds, policy = IntentPolicy.Latest("other")))
        advanceUntilIdle()

        assertEquals(listOf(2, 3), store.state.value)
    }

    @Test
    fun orderedAppliesResultsInSubmissionOrderThoughBothRunAtOnce() = runTest { ordered(eager = false) }

    @Test
    fun orderedAppliesResultsInSubmissionOrderThoughBothRunAtOnceEagerly() = runTest { ordered(eager = true) }

    private fun TestScope.ordered(eager: Boolean) {
        val (store) = store(eager = eager)
        store.dispatch(Work(1, 200.milliseconds, policy = IntentPolicy.Ordered("k")))
        store.dispatch(Work(2, 100.milliseconds, policy = IntentPolicy.Ordered("k")))
        runCurrent()

        assertEquals(2, started)

        advanceUntilIdle()

        assertEquals(listOf(1, 2), store.state.value)
        assertEquals(200L, testScheduler.currentTime)
    }

    @Test
    fun orderedGoesOnAfterAnEarlierOneFails() = runTest {
        val (store) = store()
        val ordered = IntentPolicy.Ordered("k")
        store.dispatch(Work(1, 200.milliseconds, fails = IllegalStateException(), policy = ordered))
        store.dispatch(Work(2, 100.milliseconds, policy = ordered))
        advanceUntilIdle()

        assertEquals(listOf(FAILED, 2), store.state.value)
        assertEquals(1, failures.size)
    }

    private fun TestScope.childScope() =
        CoroutineScope(SupervisorJob(backgroundScope.coroutineContext.job) + StandardTestDispatcher(testScheduler))

    private companion object {
        const val FAILED = 99
        const val CANCELS = -2
    }
}
