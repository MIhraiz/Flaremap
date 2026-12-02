package com.raddware.flaremap.feature.demo.impl.candidate

/**
 * Gaps 1 and 2 (ADR 0003). The app's one is provided by `:composeApp` with `failFast = false` in every build (owner,
 * 2026-12-02, MVI-08); the demo sets [failFast] from its switch.
 *
 * @property failFast whether a Reducer failure is rethrown, which stops the Store, instead of being reported.
 * @property onFailure told of every failure the Store catches.
 */
internal class StoreConfig(val failFast: Boolean, val onFailure: (StoreFailure) -> Unit)

/** A failure the candidate Store caught. */
internal sealed interface StoreFailure {
    val cause: Throwable

    /** The Processor threw; [Processor.failureOutput] was emitted, if it gave one. */
    data class InProcessor(override val cause: Throwable) : StoreFailure

    /** The Reducer threw; State is unchanged. */
    data class InReducer(override val cause: Throwable) : StoreFailure
}
