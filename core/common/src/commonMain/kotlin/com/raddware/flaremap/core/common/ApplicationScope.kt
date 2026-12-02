package com.raddware.flaremap.core.common

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async

/**
 * Where work that must finish runs (MVI-11, ADR 0003 gap 4): a save, delete or export is not cancelled when the screen
 * that asked for it leaves the back stack. A repository runs the write through [finish] and its caller awaits it.
 *
 * @param scope lives as long as the application; it is provided by the app module (ADR 0005). The writes run in a
 *   supervised child of it, so one failed write does not stop the others.
 * @param onLostFailure told of a write that failed after its caller had left, so the failure does not vanish (owner,
 *   2026-12-02). It never crashes the app; the app module logs it, and later offers a retry.
 */
public class ApplicationScope(scope: CoroutineScope, private val onLostFailure: (Throwable) -> Unit) {
    private val writes = CoroutineScope(scope.coroutineContext + SupervisorJob(scope.coroutineContext[Job]))

    /**
     * Runs [work] on the application scope and waits for it. Cancelling the caller stops the wait, not the work. A
     * result or a failure reaches a caller that still waits; a failure after the caller left goes to [onLostFailure].
     */
    public suspend fun <T> finish(work: suspend () -> T): T {
        val write = writes.async { work() }
        try {
            return write.await()
        } catch (left: CancellationException) {
            // The caller left: nobody awaits any more, so a later failure is handed on instead of held by `async`.
            write.invokeOnCompletion { failure ->
                if (failure != null && failure !is CancellationException) onLostFailure(failure)
            }
            throw left
        }
    }
}
