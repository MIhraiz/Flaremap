package com.raddware.flaremap.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.flow.Flow

/**
 * The one collector of a screen's [effects] (ADR 0003, gap 6; MVI-14): it collects only while the lifecycle of the
 * entry is at least started, and stops when it leaves the composition. An effect sent while the entry is stopped
 * waits in the Store's channel and goes to [onEffect] once, when the entry starts again; it is never replayed.
 * Whatever the user must see is State instead (MVI-10), because an effect is lost with its Store.
 *
 * [onEffect] may change on every composition; the latest one is called.
 */
@Composable
public fun <E> CollectEffects(effects: Flow<E>, onEffect: (E) -> Unit) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val latestOnEffect = rememberUpdatedState(onEffect)
    LaunchedEffect(effects, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            effects.collect { latestOnEffect.value(it) }
        }
    }
}
