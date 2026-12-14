package com.raddware.flaremap.core.toast

import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** How many toasts wait at most (17-b6). */
internal const val MAX_WAITING = 3

/**
 * How long a toast without an action that hides by itself stays (17-b4; owner, S15). Public so the app's exit window,
 * which must last as long as the exit toast, is this value and not a copy of it.
 */
public val PlainToastTimeout: Duration = 4.seconds

/** A toast with an action that hides by itself (17-b4). */
internal val ACTION_TIMEOUT = 10.seconds

/**
 * The base time [toast] stays on screen, or null when it stays until closed: Error and Undo (17-b4). The host may make
 * it longer, never shorter (the platform's accessibility timeout, longer text).
 */
internal fun baseTimeout(toast: Toast): Duration? = when (toast) {
    is Toast.Error, is Toast.Undo -> null
    is Toast.Confirmation -> PlainToastTimeout
    is Toast.Info -> toast.action.timeout()
    is Toast.Warning -> toast.action.timeout()
    is Toast.Offline -> toast.action.timeout()
}

private fun ToastAction?.timeout(): Duration = if (this == null) PlainToastTimeout else ACTION_TIMEOUT

/**
 * The two places a toast can show (17-b6): a plain toast may show above an action toast, so at most two are visible.
 * A toast that has an action or stays until closed takes [Action].
 */
internal enum class ToastSlot { Plain, Action }

internal val Toast.slot: ToastSlot
    get() = when (this) {
        is Toast.Confirmation -> ToastSlot.Plain
        is Toast.Info -> if (action == null) ToastSlot.Plain else ToastSlot.Action
        is Toast.Warning -> if (action == null) ToastSlot.Plain else ToastSlot.Action
        is Toast.Offline -> if (action == null) ToastSlot.Plain else ToastSlot.Action
        is Toast.Error, is Toast.Undo -> ToastSlot.Action
    }

/** Why a toast's timer is paused (17-b4); it runs only while none applies. */
internal enum class ToastPause { Press, Hover, Focus, ScreenReader }

/**
 * A running or paused timer. Times are offsets from one monotonic origin, which the caller gives with each event, so
 * this stays free of clocks (KT-05).
 */
internal data class ToastTimer(val timeout: Duration, val remaining: Duration, val runningSince: Duration?) {
    fun deadline(): Duration? = runningSince?.plus(remaining)

    fun paused(now: Duration): ToastTimer =
        if (runningSince == null) this else copy(remaining = remaining - (now - runningSince), runningSince = null)

    fun running(now: Duration): ToastTimer = if (runningSince != null) this else copy(runningSince = now)

    fun restarted(now: Duration): ToastTimer = copy(remaining = timeout, runningSince = runningSince?.let { now })
}

/**
 * One toast in the queue. [shown] turns true when the host has put it on screen; its timer starts then, so a toast
 * never times out unseen. [timer] is null before that and for a toast that stays.
 */
internal data class ToastEntry(
    val id: Long,
    val toast: Toast,
    val shown: Boolean = false,
    val timer: ToastTimer? = null,
    val pauses: Set<ToastPause> = emptySet(),
) {
    /** Back to unseen, for a toast that leaves the screen to wait again. */
    fun unseen(): ToastEntry = copy(shown = false, timer = null, pauses = emptySet())
}

/** What [ToastQueue.show] did: the new queue and the id of the toast the sender now holds. */
internal data class ShownTo(val queue: ToastQueue, val id: Long)

/**
 * The toast queue (17-b6, with 17-b3 for undo offers): pure, immutable and total, so every rule is tested without a
 * screen or a clock.
 *
 * - One plain toast shows at a time, and one toast with an action or that stays; at most [MAX_WAITING] wait.
 * - A repeat (same kind, message and place) of a toast that is showing restarts its timer; a repeat of a waiting one
 *   is left out. A toast that changes place is a new toast.
 * - A newer action toast takes the action place and the older waits at the front of the queue to return later.
 * - A newer undo offer is always a new toast and ends the older one: its removal stands, so it never returns (S21).
 * - When the queue is full, the oldest waiting plain toast is dropped; nothing else is (S18).
 * - Every toast that leaves has its reason in [ends], recorded by the step that removes it and kept for the life of
 *   the process, so a late [ToastHandle.awaitEnded] still gets it (ADR 0011, the `awaitEnded` amendment, 7).
 */
internal data class ToastQueue(
    val plain: ToastEntry? = null,
    val action: ToastEntry? = null,
    val waiting: List<ToastEntry> = emptyList(),
    val ends: Map<Long, ToastEnd> = emptyMap(),
    val nextId: Long = 1,
) {
    /** The toasts on screen, in drawing order: the action toast first, the plain one above it. */
    val visible: List<ToastEntry> get() = listOfNotNull(action, plain)

    fun status(id: Long): ToastStatus = when {
        visible.any { it.id == id } -> ToastStatus.Showing
        waiting.any { it.id == id } -> ToastStatus.Waiting
        else -> ToastStatus.Ended
    }

    fun show(toast: Toast, now: Duration): ShownTo {
        val withoutOlderUndo = if (toast is Toast.Undo) endOlderUndo() else this
        return withoutOlderUndo.repeatOf(toast, now) ?: withoutOlderUndo.added(toast)
    }

    /** The host put [id] on screen: its timer starts, unless it stays or something pauses it. */
    fun shown(id: Long, timeout: Duration?, now: Duration): ToastQueue = updated(id) { entry ->
        if (entry.shown) {
            entry
        } else {
            val timer = timeout?.let { ToastTimer(it, it, runningSince = null) }
            entry.copy(shown = true, timer = if (entry.pauses.isEmpty()) timer?.running(now) else timer)
        }
    }

    fun pause(id: Long, reason: ToastPause, now: Duration): ToastQueue = updated(id) { entry ->
        entry.copy(pauses = entry.pauses + reason, timer = entry.timer?.paused(now))
    }

    fun resume(id: Long, reason: ToastPause, now: Duration): ToastQueue = updated(id) { entry ->
        val pauses = entry.pauses - reason
        entry.copy(pauses = pauses, timer = if (pauses.isEmpty()) entry.timer?.running(now) else entry.timer)
    }

    /** When the next visible toast times out, or null when none is running. */
    fun nextDeadline(): Duration? = visible.mapNotNull { it.timer?.deadline() }.minOrNull()

    /** Ends every visible toast whose time is up at [now], then fills the places once. */
    fun expired(now: Duration): ToastQueue = visible
        .filter { entry -> entry.timer?.deadline()?.let { it <= now } == true }
        .fold(this) { queue, entry -> queue.removed(entry.id, ToastEnd.TimedOut) }
        .promoted()

    /**
     * Ends [id], showing or waiting, for [reason], and fills its place from the queue. Unknown and ended ids change
     * nothing, so the first reason stands.
     */
    fun ended(id: Long, reason: ToastEnd): ToastQueue = removed(id, reason).promoted()

    /** Ends the undo offer, showing or waiting; its removal stands (a person switch, UI-11). */
    fun withoutUndo(): ToastQueue = endOlderUndo().promoted()

    /** Why [id] ended, or null while it is showing or waiting. */
    fun end(id: Long): ToastEnd? = ends[id]

    fun entry(id: Long): ToastEntry? = (visible + waiting).firstOrNull { it.id == id }
}
