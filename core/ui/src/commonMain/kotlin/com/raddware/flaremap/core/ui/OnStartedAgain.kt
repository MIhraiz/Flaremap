package com.raddware.flaremap.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle

/**
 * Calls [onStartedAgain] each time the lifecycle of the entry starts again after it stopped: the user came back to
 * the screen, for example from the system's settings or from another app. Not when the screen first starts, since
 * its load reads everything then, and not while it stays started, so a system dialog over it calls nothing.
 *
 * [onStartedAgain] may change on every composition; the latest one is called.
 */
@Composable
public fun OnStartedAgain(onStartedAgain: () -> Unit) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val latest = rememberUpdatedState(onStartedAgain)
    LaunchedEffect(lifecycle) {
        var first = true
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            if (first) first = false else latest.value()
        }
    }
}
