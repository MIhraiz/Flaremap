package com.raddware.flaremap.feature.demo.impl.candidate

import com.raddware.flaremap.core.mvi.Reducer
import com.raddware.flaremap.feature.demo.impl.sketch.Output
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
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
 * The sketch's Store with the fixes proposed in ADR 0003, provisional until the gate. What differs from the sketch:
 *
 * - Gap 1: a throw in the Processor, except `CancellationException`, is caught, given to [StoreConfig.onFailure], and
 *   [Processor.failureOutput] is emitted if it gives one; later intents still run.
 * - Gap 2: a throw in the Reducer leaves State as it was and is given to [StoreConfig.onFailure]; the loop goes on.
 *   With [StoreConfig.failFast] on it is rethrown instead, which stops the Store, fatal and visible.
 * - Gap 3: the Processor reads current State through the accessor it is given.
 * - Gap 5: [policy] says how each intent runs ([IntentPolicy]).
 *
 * Gap 4 is outside the Store (`ApplicationScope`), gap 6 is a rule plus `collectEffects`; the effect channel is the
 * sketch's. No startup intents: no gap touches them, and the demo dispatches its start intent once it has built a
 * Store (both kinds, the same way). [dispatch] is called on the thread of [scope]'s dispatcher, the main thread.
 */
internal class Store<S, I, P, E>(
    initialState: S,
    private val processor: Processor<I, S, P, E>,
    private val reducer: Reducer<S, P>,
    private val policy: (I) -> IntentPolicy,
    private val config: StoreConfig,
    private val scope: CoroutineScope,
) {
    private val _state = MutableStateFlow(initialState)
    val state: StateFlow<S> = _state.asStateFlow()

    private val _effects = Channel<E>(Channel.UNLIMITED)
    val effects: Flow<E> = _effects.receiveAsFlow()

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
    }

    fun dispatch(intent: I) {
        // The bookkeeping is done here, at once, so that two dispatches in one event see each other.
        when (val rule = policy(intent)) {
            IntentPolicy.Concurrent -> scope.launch { run(intent) }

            is IntentPolicy.Once -> if (runningOnce.add(rule.key)) {
                scope.launch { run(intent) }.invokeOnCompletion { runningOnce.remove(rule.key) }
            }

            is IntentPolicy.Latest -> {
                latest[rule.key]?.cancel()
                latest[rule.key] = scope.launch { run(intent) }
            }

            is IntentPolicy.Ordered -> {
                val previous = lastOrdered[rule.key]
                lastOrdered[rule.key] = scope.launch { runAfter(previous, intent) }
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
            processor.failureOutput(intent, failure)?.let { emit(it) }
        }

    private fun reduce(partial: P) {
        val current = _state.value
        runCatching { reducer.reduce(current, partial) }.fold(
            onSuccess = { _state.value = it },
            onFailure = { failure ->
                if (failure is CancellationException || config.failFast) throw failure
                config.onFailure(StoreFailure.InReducer(failure))
            },
        )
    }
}
