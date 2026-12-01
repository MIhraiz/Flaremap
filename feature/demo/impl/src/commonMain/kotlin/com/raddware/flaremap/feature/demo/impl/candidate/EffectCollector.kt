package com.raddware.flaremap.feature.demo.impl.candidate

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged

/**
 * Gap 6's collector, inside the demo only until the gate (C31 adds the real one to `core:ui`): the one collector of
 * a screen's effects, collecting only while [started] is true, as the entry's lifecycle is at least started. An
 * effect sent while it is stopped waits in the Store's channel and is handed to [onEffect] once, when it starts
 * again. Anything the user must see is State instead (MVI-10), because an effect is lost with its Store.
 */
internal suspend fun <E> collectEffects(effects: Flow<E>, started: Flow<Boolean>, onEffect: (E) -> Unit) {
    started.distinctUntilChanged().collectLatest { isStarted ->
        if (isStarted) effects.collect { onEffect(it) }
    }
}
