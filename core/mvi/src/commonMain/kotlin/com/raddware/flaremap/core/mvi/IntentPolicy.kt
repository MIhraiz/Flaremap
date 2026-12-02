package com.raddware.flaremap.core.mvi

/**
 * How the Store runs an intent that can repeat or race (MVI-12). A screen declares it with an exhaustive `when` over
 * its sealed intents, so a new intent cannot be added without a policy.
 */
public sealed interface IntentPolicy {
    /** Runs at once beside any other; results are applied as they come. */
    public data object Concurrent : IntentPolicy

    /** Ignored while one with this key runs: one subscription to an observed flow. */
    public data class Once(public val key: String) : IntentPolicy

    /** Cancels the one with this key that is still running. */
    public data class Latest(public val key: String) : IntentPolicy

    /** Runs at once, but its results are applied after those of every earlier one with this key. */
    public data class Ordered(public val key: String) : IntentPolicy
}
