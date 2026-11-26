package com.raddware.flaremap.feature.demo.impl.sketch

import kotlinx.coroutines.flow.Flow

/** The sketch's Processor, as written (ADR 0003); it cannot read State, which is gap 3. */
internal fun interface Processor<in I, out P, out E> {
    fun process(intent: I): Flow<Output<P, E>>
}
