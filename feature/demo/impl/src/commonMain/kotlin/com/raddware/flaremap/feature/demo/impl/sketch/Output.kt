package com.raddware.flaremap.feature.demo.impl.sketch

/** The Store sketch of `ARCHITECTURE_REFERENCES.md`, kept as written so that its gaps can be shown (ADR 0003). */
internal sealed interface Output<out P, out E> {
    data class Partial<out P>(val value: P) : Output<P, Nothing>

    data class Effect<out E>(val value: E) : Output<Nothing, E>
}
