package com.raddware.flaremap.feature.demo.impl.candidate

import com.raddware.flaremap.feature.demo.impl.sketch.Output
import kotlinx.coroutines.flow.Flow

/**
 * The Processor with the fixes proposed in ADR 0003; `Output` is the sketch's, unchanged.
 *
 * Gap 3: [process] is given [state], the Store's read-only accessor, and reads it at the moment it needs the value
 * (MVI-09), never a copy carried in the intent.
 *
 * Gap 1: [failureOutput] is what the Store emits after [process] throws, if anything. Changed from ADR 0003, for the
 * owner to confirm: the ADR makes it an optional Store constructor parameter, which gives the candidate Store seven,
 * and detekt's default `LongParameterList` fails a constructor with seven (no check may be relaxed, BUILD-04).
 */
internal fun interface Processor<in I, in S, out P, out E> {
    fun process(intent: I, state: () -> S): Flow<Output<P, E>>

    fun failureOutput(intent: I, failure: Throwable): Output<P, E>? = null
}
