package com.raddware.flaremap.core.mvi

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

/**
 * Runs one screen: the [Processor] turns intents into outputs, the [Reducer] is the only writer of [state], and
 * effects go to one collector (ADR 0003).
 *
 * - A Processor throw, except `CancellationException`, is reported to [StoreConfig.onFailure] and
 *   [Processor.failureOutput] is emitted if it gives one; a failure output that throws is reported as well and nothing
 *   is emitted. Later intents still run (MVI-07).
 * - A Reducer throw leaves State unchanged and is reported; with [StoreConfig.failFast] the Store stops instead: every
 *   running Processor is cancelled, [dispatch] does nothing from then on, and the failure is rethrown to the scope's
 *   uncaught-exception handling (MVI-08). The Reducer is synchronous, so a `CancellationException` it throws is a
 *   failure like any other, not a cancellation: it is reported, and under fail fast rethrown wrapped in an
 *   `IllegalStateException`.
 * - Each intent runs by its [IntentPolicy] (MVI-12).
 * - Once [scope] is cancelled, [dispatch] does nothing and State no longer changes (NAV-05).
 *
 * The Processors run in a child scope of [scope] of their own, so that fail fast can cancel them and not the scope.
 *
 * [dispatch] is called on the thread of [scope]'s dispatcher, the main thread, so that its bookkeeping needs no lock.
 *
 * @param initialState any State, so restoration and tests can start anywhere (MVI-13).
 * @param startIntents dispatched in order when the Store is built, never hardcoded in `init` (MVI-13).
 */
public class Store<S, I, P, E>(
    initialState: S,
    logic: StoreLogic<S, I, P, E>,
    private val config: StoreConfig,
    private val scope: CoroutineScope,
    startIntents: List<I> = emptyList(),
) : StateStore<S, I, E> {
    /** Where every Processor runs; cancelled when the Store stops. */
    private val work = CoroutineScope(scope.coroutineContext + SupervisorJob(scope.coroutineContext[Job]))

    private val processor = logic.processor
    private val reducer = logic.reducer
    private val policy = logic.policy

    private val _state = MutableStateFlow(initialState)

    /** The screen's one State (MVI-01). */
    override val state: StateFlow<S> = _state.asStateFlow()

    private val _effects = Channel<E>(Channel.UNLIMITED)

    /** Effects for the screen's one collector; each is delivered once and never replayed (MVI-10). */
    override val effects: Flow<E> = _effects.receiveAsFlow()

    private val outputs = Channel<Output<P, E>>(Channel.UNLIMITED)

    private val runningOnce = mutableSetOf<String>()
    private val latest = mutableMapOf<String, Job>()
    private val lastOrdered = mutableMapOf<String, Job>()

    init {
        scope.launch {
            for (output in outputs) {
                when (output) {
                    is Output.Partial -> reduce(output.value)
                    is Output.Effect -> _effects.send(output.value)
                }
            }
        }
        startIntents.forEach(::dispatch)
    }

    /** Runs [intent] by its policy. */
    override fun dispatch(intent: I) {
        // The bookkeeping is done here, at once, so that two dispatches in one event see each other.
        when (val rule = policy(intent)) {
            IntentPolicy.Concurrent -> work.launch { run(intent) }

            is IntentPolicy.Once -> if (runningOnce.add(rule.key)) {
                work.launch { run(intent) }.invokeOnCompletion { runningOnce.remove(rule.key) }
            }

            is IntentPolicy.Latest -> {
                latest[rule.key]?.cancel()
                latest[rule.key] = work.launch { run(intent) }
            }

            is IntentPolicy.Ordered -> {
                val previous = lastOrdered[rule.key]
                lastOrdered[rule.key] = work.launch { runAfter(previous, intent) }
            }
        }
    }

    private suspend fun run(intent: I) {
        outputsOf(intent).collect { outputs.send(it) }
    }

    /** Processes [intent] at once but hands its results on only after [previous] has handed on all of its own. */
    private suspend fun runAfter(previous: Job?, intent: I) = coroutineScope {
        val results = Channel<Output<P, E>>(Channel.UNLIMITED)
        launch {
            try {
                outputsOf(intent).collect { results.send(it) }
            } finally {
                results.close()
            }
        }
        previous?.join()
        for (result in results) outputs.send(result)
    }

    private fun outputsOf(intent: I): Flow<Output<P, E>> = flow { emitAll(processor.process(intent) { _state.value }) }
        .catch { failure ->
            if (failure is CancellationException) throw failure
            config.onFailure(StoreFailure.InProcessor(failure))
            // A failure output that throws is reported too, and nothing is emitted for the intent.
            val output = runCatching { processor.failureOutput(intent, failure) }
                .onFailure { broken ->
                    if (broken is CancellationException) throw broken
                    config.onFailure(StoreFailure.InProcessor(broken))
                }
                .getOrNull()
            output?.let { emit(it) }
        }

    private fun reduce(partial: P) {
        val current = _state.value
        runCatching { reducer.reduce(current, partial) }.fold(
            onSuccess = { _state.value = it },
            onFailure = { failure ->
                if (config.failFast) stop(failure)
                config.onFailure(StoreFailure.InReducer(failure))
            },
        )
    }

    /** Fail fast: nothing runs any more, and [failure] goes to the scope's uncaught-exception handling. */
    private fun stop(failure: Throwable): Nothing {
        // A cancelled scope launches nothing, so dispatch does nothing from here on.
        work.cancel()
        throw when (failure) {
            is CancellationException -> IllegalStateException("The Reducer threw a cancellation", failure)
            else -> failure
        }
    }
}
