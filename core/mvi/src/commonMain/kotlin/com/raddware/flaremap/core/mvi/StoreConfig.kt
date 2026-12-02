package com.raddware.flaremap.core.mvi

/**
 * How every Store handles failures (MVI-07, MVI-08), one object provided by the app module.
 *
 * @property failFast `BuildInfo.isDebug`: a Reducer failure is rethrown instead of reported, which stops the Store,
 *   so it is fatal and visible in a debug build and never in a release build. A Processor failure is always reported.
 * @property onFailure told of every failure the Store catches and does not rethrow.
 */
public class StoreConfig(public val failFast: Boolean, public val onFailure: (StoreFailure) -> Unit)

/** A failure the Store caught. */
public sealed interface StoreFailure {
    public val cause: Throwable

    /** The Processor threw; its [Processor.failureOutput] was emitted, if it gave one. Later intents still run. */
    public data class InProcessor(override val cause: Throwable) : StoreFailure

    /** The Reducer threw; State is unchanged and later intents still reduce. */
    public data class InReducer(override val cause: Throwable) : StoreFailure
}
