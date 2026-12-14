package com.raddware.flaremap.core.toast

import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** How many toasts are visible at most (owner, 2026-12-13, S600). */
internal const val MAX_VISIBLE = 3

/** How many toasts wait at most, unless only toasts that cannot be dropped wait (S18; ADR 0011, stack rule 9). */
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
 * Whether the toast has an action: an undo offer always has one. With the kind and the message it makes a repeat
 * (ADR 0011, stack rule 6), so a toast that gains or loses its action is a new toast.
 */
internal val Toast.hasAction: Boolean
    get() = when (this) {
        is Toast.Confirmation -> false
        is Toast.Info -> action != null
        is Toast.Warning -> action != null
        is Toast.Error -> action != null
        is Toast.Offline -> action != null
        is Toast.Undo -> true
    }

/** Undo offers and Errors wait at the front, ahead of every other toast (owner, 2026-12-13, S608; stack rule 2). */
internal val Toast.waitsAtFront: Boolean get() = this is Toast.Undo || this is Toast.Error

/**
 * Whether a full waiting list may drop the toast: it has no action and hides by itself (S18; stack rule 9). Never an
 * undo offer or an Error, so never one at the front.
 */
internal val Toast.droppable: Boolean get() = !hasAction && baseTimeout(this) != null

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
)

/**
 * What the host last measured of the stack (ADR 0011, stack rule 10; S604): whether a toast may come forward beside
 * the visible ones. It is known only for the stack it was measured on; every change of the visible list makes it
 * [Unknown] again.
 */
internal enum class StackRoom { Yes, No, Unknown }

/** What [ToastQueue.show] did: the new queue and the id of the toast the sender now holds. */
internal data class ShownTo(val queue: ToastQueue, val id: Long)

/**
 * The toast queue (ADR 0011, "toasts stack", rules 1 to 10; 17-b3 for undo offers): pure, immutable and total, so
 * every rule is tested without a screen or a clock.
 *
 * - [visible] holds at most [MAX_VISIBLE] toasts in the order they were shown, the oldest first; [waiting] holds the
 *   rest, undo offers and Errors first, every other toast after them, each group in send order (S608). A toast that
 *   has been shown never goes back to waiting.
 * - After every change the front of the waiting list comes forward, on top, while fewer than [MAX_VISIBLE] are
 *   visible and the host has reported [room] for the current stack, or while none is visible; at most one per step.
 *   Then at most [MAX_WAITING] wait: the oldest waiting toast that has no action and hides by itself is dropped (S18).
 * - Each visible toast has its own timer (S605). A repeat (same kind, message and "has an action or not") stays one
 *   toast in its place.
 * - A newer undo offer ends the older one, which never returns, and enters as any new offer does, in the same step
 *   (S21, S609).
 * - [stack] counts the changes of the visible list; the host reports room with the count of the stack it measured, and
 *   a report for an older stack is ignored.
 * - Every toast that leaves has its reason in [ends], recorded by the step that removes it and kept for the life of
 *   the process, so a late [ToastHandle.awaitEnded] still gets it (the `awaitEnded` amendment, 7).
 */
internal data class ToastQueue(
    val visible: List<ToastEntry> = emptyList(),
    val waiting: List<ToastEntry> = emptyList(),
    val ends: Map<Long, ToastEnd> = emptyMap(),
    val room: StackRoom = StackRoom.Unknown,
    val stack: Long = 0,
    val nextId: Long = 1,
) {
    fun status(id: Long): ToastStatus = when {
        visible.any { it.id == id } -> ToastStatus.Showing
        waiting.any { it.id == id } -> ToastStatus.Waiting
        else -> ToastStatus.Ended
    }

    /**
     * Sends [toast]. A repeat keeps its place and the older id; an undo offer is never a repeat and ends the older
     * offer in the same step. Anything else joins the waiting list and comes forward at once when it can.
     */
    fun show(toast: Toast, now: Duration): ShownTo {
        val repeat = if (toast is Toast.Undo) null else repeatOf(toast, now)
        val sent = repeat ?: (if (toast is Toast.Undo) endUndo() else this).added(toast)
        return sent.copy(queue = sent.queue.settled())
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

    /** Ends every visible toast whose time is up at [now], in one step. */
    fun expired(now: Duration): ToastQueue = visible
        .filter { entry -> entry.timer?.deadline()?.let { it <= now } == true }
        .fold(this) { queue, entry -> queue.removed(entry.id, ToastEnd.TimedOut) }
        .settled()

    /**
     * Ends [id], showing or waiting, for [reason]; the others keep their order and close up. Unknown and ended ids
     * change nothing, so the first reason stands.
     */
    fun ended(id: Long, reason: ToastEnd): ToastQueue = removed(id, reason).settled()

    /** Ends the undo offer, showing or waiting; its removal stands (a person switch, UI-11; stack rule 8). */
    fun withoutUndo(): ToastQueue = endUndo().settled()

    /**
     * The host laid out the stack counted [stack] and found room beside it, or not ([fits]). A report for an older
     * stack is ignored (stack rule 10).
     */
    fun roomReported(stack: Long, fits: Boolean): ToastQueue =
        if (stack != this.stack) this else copy(room = if (fits) StackRoom.Yes else StackRoom.No).settled()

    fun entry(id: Long): ToastEntry? = visible.firstOrNull { it.id == id } ?: waiting.firstOrNull { it.id == id }
}
