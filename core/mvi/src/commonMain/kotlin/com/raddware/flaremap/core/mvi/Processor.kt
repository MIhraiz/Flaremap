package com.raddware.flaremap.core.mvi

import kotlinx.coroutines.flow.Flow

/**
 * Turns an intent into [Output]s. It never writes State and never throws: every failure becomes a Partial or an
 * Effect, and `CancellationException` is rethrown (MVI-07).
 */
public fun interface Processor<in I, in S, out P, out E> {
    /**
     * Processes [intent]. [state] is the Store's read-only accessor; call it at the moment the value is needed, never
     * keep a copy or read one carried in the intent (MVI-09).
     */
    public fun process(intent: I, state: () -> S): Flow<Output<P, E>>

    /**
     * What the Store emits, if anything, after [process] threw [failure] despite MVI-07. A Processor that wants one
     * overrides this, so it is a class or an object, not a lambda (ADR 0003, gap 1).
     */
    public fun failureOutput(intent: I, failure: Throwable): Output<P, E>? = null
}
