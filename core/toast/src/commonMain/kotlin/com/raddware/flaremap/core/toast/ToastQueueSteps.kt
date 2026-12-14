package com.raddware.flaremap.core.toast

import kotlin.time.Duration

/**
 * Same kind, same message and the same "has an action or not": a repeat (ADR 0011, stack rule 6). A toast that gains
 * or loses its action is a new toast, because its time depends on it. An undo offer is never a repeat (S21):
 * [ToastQueue.show] does not look for one.
 */
internal fun Toast.repeats(other: Toast): Boolean =
    this::class == other::class && message == other.message && hasAction == other.hasAction

/** Why [id] ended, or null while it is showing or waiting. */
internal fun ToastQueue.end(id: Long): ToastEnd? = ends[id]

/**
 * Ends every undo offer, showing or waiting, with [ToastEnd.Removed]: a newer offer or a person switch, whose removal
 * stands (S21, UI-11). Nothing comes forward here; the caller's step settles once.
 */
internal fun ToastQueue.endUndo(): ToastQueue = (visible + waiting)
    .filter { it.toast is Toast.Undo }
    .fold(this) { queue, entry -> queue.removed(entry.id, ToastEnd.Removed) }

/**
 * Takes [id] out of the queue and records [reason], without bringing anything forward; every step that ends a toast
 * goes through it. A visible toast's end changes the stack, so its count goes up and room is unknown again (stack
 * rule 10). An id that is not in the queue (unknown or ended) changes nothing, so an end is final.
 */
internal fun ToastQueue.removed(id: Long, reason: ToastEnd): ToastQueue = when {
    visible.any { it.id == id } -> copy(
        visible = visible.filterNot { it.id == id },
        ends = ends + (id to reason),
        room = StackRoom.Unknown,
        stack = stack + 1,
    )

    waiting.any { it.id == id } -> copy(waiting = waiting.filterNot { it.id == id }, ends = ends + (id to reason))

    else -> this
}

/**
 * A repeat takes the newer toast (its callbacks are the current ones) and keeps the older id and place; a visible
 * repeat restarts its timer. Null if there is none.
 */
internal fun ToastQueue.repeatOf(toast: Toast, now: Duration): ShownTo? {
    val showing = visible.firstOrNull { it.toast.repeats(toast) }
    val queued = waiting.firstOrNull { it.toast.repeats(toast) }
    return when {
        showing != null -> ShownTo(
            updated(showing.id) { it.copy(toast = toast, timer = it.timer?.restarted(now)) },
            showing.id,
        )

        queued != null -> ShownTo(updated(queued.id) { it.copy(toast = toast) }, queued.id)

        else -> null
    }
}

/** A new toast joins the waiting list: at the back of the front group if it waits there (S608), else at the back. */
internal fun ToastQueue.added(toast: Toast): ShownTo {
    val entry = ToastEntry(nextId, toast)
    val position = if (toast.waitsAtFront) waiting.count { it.toast.waitsAtFront } else waiting.size
    val queued = waiting.take(position) + entry + waiting.drop(position)
    return ShownTo(copy(waiting = queued, nextId = nextId + 1), entry.id)
}

/** The end of every step (stack rule 3): the change is made, then one toast may come forward, then the limit. */
internal fun ToastQueue.settled(): ToastQueue = promoted().trimmed()

/**
 * Brings the front of the waiting list forward, on top of the stack, while fewer than [MAX_VISIBLE] are visible and
 * the host has reported room for this stack, or while none is visible. The stack then changes, so room is unknown
 * until the host measures it again, and at most one toast comes forward per step.
 */
internal fun ToastQueue.promoted(): ToastQueue {
    val next = waiting.firstOrNull()
    val hasPlace = visible.isEmpty() || (visible.size < MAX_VISIBLE && room == StackRoom.Yes)
    return if (next == null || !hasPlace) {
        this
    } else {
        copy(visible = visible + next, waiting = waiting.drop(1), room = StackRoom.Unknown, stack = stack + 1)
    }
}

/**
 * Drops the oldest waiting toast, by send order, that has no action and hides by itself, with [ToastEnd.Removed],
 * until at most [MAX_WAITING] wait (S18; stack rule 9). Undo offers, Errors and toasts with an action are never
 * dropped, so more than [MAX_WAITING] may wait when only those do. The new toast is dropped when it is the only one
 * that can be.
 */
internal fun ToastQueue.trimmed(): ToastQueue {
    val dropped = waiting.filter { it.toast.droppable }.minByOrNull { it.id }
    return if (waiting.size <= MAX_WAITING || dropped == null) {
        this
    } else {
        removed(dropped.id, ToastEnd.Removed).trimmed()
    }
}

internal fun ToastQueue.updated(id: Long, change: (ToastEntry) -> ToastEntry): ToastQueue = copy(
    visible = visible.map { if (it.id == id) change(it) else it },
    waiting = waiting.map { if (it.id == id) change(it) else it },
)
