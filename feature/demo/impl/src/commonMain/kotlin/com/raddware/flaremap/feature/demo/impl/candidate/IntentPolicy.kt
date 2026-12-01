package com.raddware.flaremap.feature.demo.impl.candidate

/** Gap 5: how the Store runs an intent that can repeat or race (ADR 0003, MVI-12). */
internal sealed interface IntentPolicy {
    /** Runs at once beside any other; results are applied as they come. The sketch's behaviour. */
    data object Concurrent : IntentPolicy

    /** Ignored while one with this key runs. */
    data class Once(val key: String) : IntentPolicy

    /** Cancels the one with this key that is still running. */
    data class Latest(val key: String) : IntentPolicy

    /** Runs at once, but its results are applied after those of every earlier one with this key. */
    data class Ordered(val key: String) : IntentPolicy
}
