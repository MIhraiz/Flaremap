package com.raddware.flaremap.core.mvi

/** What a [Processor] emits for an intent: a Partial for the [Reducer], or an Effect for the screen (MVI-10). */
public sealed interface Output<out P, out E> {
    /** Handed to the [Reducer], which makes the next State from it. */
    public data class Partial<out P>(public val value: P) : Output<P, Nothing>

    /** Fire-and-forget output that is safe to lose; anything the user must see is State instead (MVI-10). */
    public data class Effect<out E>(public val value: E) : Output<Nothing, E>
}
