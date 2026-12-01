package com.raddware.flaremap.feature.demo.impl.sketch

import com.raddware.flaremap.core.mvi.Reducer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

/**
 * The sketch's Store, as written in `ARCHITECTURE_REFERENCES.md` (ADR 0003), so that its six gaps can be shown. Only
 * the settled `Reducer` comes from `core:mvi`. Nothing here catches: a throw in the Processor or the Reducer reaches
 * [scope], and what happens then depends on that scope (the demo's, in `GapLab`, stops with a visible failure).
 */
internal class Store<S, I, P, E>(
    initialState: S,
    private val processor: Processor<I, P, E>,
    private val reducer: Reducer<S, P>,
    private val scope: CoroutineScope,
) {
    private val _state = MutableStateFlow(initialState)
    val state: StateFlow<S> = _state.asStateFlow()

    private val _effects = Channel<E>(Channel.UNLIMITED)
    val effects: Flow<E> = _effects.receiveAsFlow()

    private val outputs = Channel<Output<P, E>>(Channel.UNLIMITED)

    init {
        scope.launch {
            for (output in outputs) {
                when (output) {
                    is Output.Partial -> _state.value = reducer.reduce(_state.value, output.value)
                    is Output.Effect -> _effects.send(output.value)
                }
            }
        }
    }

    fun dispatch(intent: I) {
        scope.launch { processor.process(intent).collect { outputs.send(it) } }
    }
}
