package com.raddware.flaremap.feature.demo.impl.candidate

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async

/**
 * Gap 4's proposed fix, inside the demo only until the gate (C30 adds the real one to `core:common`): a scope that
 * outlives every Store, so a write that must finish is not cancelled when its screen leaves (MVI-11). A repository
 * runs the write here and its caller awaits it.
 *
 * @param scope lives as long as the application, with a `SupervisorJob`, so one failed write does not stop the others.
 */
internal class ApplicationScope(private val scope: CoroutineScope) {
    /** Runs [work] on the application scope and waits for it; cancelling the caller stops the wait, not the work. */
    suspend fun <T> finish(work: suspend () -> T): T = scope.async { work() }.await()
}
