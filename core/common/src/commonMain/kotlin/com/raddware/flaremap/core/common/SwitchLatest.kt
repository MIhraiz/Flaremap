package com.raddware.flaremap.core.common

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.collectLatest

/**
 * Collects the flow [transform] gives for each value of this one, ending the earlier one when a newer value comes, as
 * `flatMapLatest` does without its experimental opt-in (KT-02).
 *
 * The result completes when this flow and the last inner flow have both completed, and a failure of either fails it.
 */
public fun <T, R> Flow<T>.switchLatest(transform: (T) -> Flow<R>): Flow<R> = channelFlow {
    collectLatest { value -> transform(value).collect { send(it) } }
}
