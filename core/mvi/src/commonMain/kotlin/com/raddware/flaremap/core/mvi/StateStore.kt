package com.raddware.flaremap.core.mvi

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/**
 * What a caller uses of a [Store]: its State, its effects and the intents it takes. Each app-wide Store is its own
 * class that implements this by delegation, so Koin gets one non-generic type per Store (DI-03).
 */
public interface StateStore<S, I, E> {
    /** The one State (MVI-01). */
    public val state: StateFlow<S>

    /** Effects for the one collector; each is delivered once and never replayed (MVI-10). */
    public val effects: Flow<E>

    /** Runs [intent] by its policy. */
    public fun dispatch(intent: I)
}
