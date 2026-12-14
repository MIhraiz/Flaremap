package com.raddware.flaremap.core.toast

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.update
import kotlin.time.Duration
import kotlin.time.TimeMark

/**
 * The one toast store of the app, above the screens, so an undo offer outlives a screen change (UI-11, 17-b3; toast
 * design review a1). Features see it only as a [Toaster]; the host drives the rest. Each change is one pure
 * [ToastQueue] step, applied atomically, so it is safe from any thread.
 *
 * @param origin the monotonic start every time offset is measured from; injected, so tests control time (KT-05).
 */
public class ToastCenter internal constructor(private val origin: TimeMark) : Toaster {
    private val mutableQueue = MutableStateFlow(ToastQueue())

    internal val queue: StateFlow<ToastQueue> = mutableQueue.asStateFlow()

    override fun show(toast: Toast): ToastHandle {
        var id = 0L
        mutableQueue.update { queue -> queue.show(toast, now()).also { id = it.id }.queue }
        return CenterHandle(id)
    }

    /** The host put [id] on screen; [timeout] is its time there, null when it stays. */
    internal fun shown(id: Long, timeout: Duration?) {
        mutableQueue.update { it.shown(id, timeout, now()) }
    }

    internal fun pause(id: Long, reason: ToastPause) {
        mutableQueue.update { it.pause(id, reason, now()) }
    }

    internal fun resume(id: Long, reason: ToastPause) {
        mutableQueue.update { it.resume(id, reason, now()) }
    }

    /** How long from now until the next visible toast times out, or null when none is running. May be negative. */
    internal fun untilNextDeadline(): Duration? = mutableQueue.value.nextDeadline()?.let { it - now() }

    /** Ends what has timed out by now; the host calls it at [ToastQueue.nextDeadline]. */
    internal fun expire() {
        mutableQueue.update { it.expired(now()) }
    }

    /** The close button, Escape or a swipe: the toast ends and its action does not run. */
    internal fun close(id: Long) {
        mutableQueue.update { it.ended(id, ToastEnd.Closed) }
    }

    /** The toast's action or Undo: the toast ends, then its action runs once. A toast already gone runs nothing. */
    internal fun act(id: Long) {
        val before = mutableQueue.getAndUpdate { it.ended(id, ToastEnd.Acted) }
        when (val toast = before.entry(id)?.toast) {
            is Toast.Undo -> toast.onUndo()
            is Toast.Info -> toast.action?.onAction?.invoke()
            is Toast.Warning -> toast.action?.onAction?.invoke()
            is Toast.Error -> toast.action?.onAction?.invoke()
            is Toast.Offline -> toast.action?.onAction?.invoke()
            is Toast.Confirmation, null -> Unit
        }
    }

    /**
     * The host laid out the stack counted [stack] (the queue's count when it drew it) and it [fits]: no taller than
     * half of the height it may use (ADR 0011, stack rule 10). A report for an older stack is ignored.
     */
    internal fun room(stack: Long, fits: Boolean) {
        mutableQueue.update { it.roomReported(stack, fits) }
    }

    /** Ends the undo offer; its removal stands. For a person switch (UI-11), which the app module reports. */
    public fun endUndoOffer() {
        mutableQueue.update { it.withoutUndo() }
    }

    private fun now(): Duration = origin.elapsedNow()

    private inner class CenterHandle(private val id: Long) : ToastHandle {
        override val status: ToastStatus get() = mutableQueue.value.status(id)

        override fun dismiss() {
            mutableQueue.update { it.ended(id, ToastEnd.Dismissed) }
        }

        // The reason is part of the queue's value and an end is final, so a skipped value loses nothing (amendment, 7).
        override suspend fun awaitEnded(): ToastEnd = queue.mapNotNull { it.end(id) }.first()
    }
}
