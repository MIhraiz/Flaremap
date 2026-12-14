package com.raddware.flaremap.core.toast

import kotlin.time.Duration

/**
 * Same kind, same message and same place: a repeat (17-b6). A toast that changes place (an action added or removed)
 * is a new toast, because its place and its time depend on it. An undo offer is never a repeat (S21): [ToastQueue.show]
 * ends the older offers before it looks for a repeat.
 */
internal fun Toast.repeats(other: Toast): Boolean =
    this::class == other::class && message == other.message && slot == other.slot

/**
 * Ends every undo offer, showing or waiting, with [ToastEnd.Removed]: a newer offer or a person switch, whose removal
 * stands (S21, UI-11). Nothing fills the place here; the caller's step does.
 */
internal fun ToastQueue.endOlderUndo(): ToastQueue = (visible + waiting)
    .filter { it.toast is Toast.Undo }
    .fold(this) { queue, entry -> queue.removed(entry.id, ToastEnd.Removed) }

/**
 * Takes [id] out of the queue and records [reason], without filling its place; every step that ends a toast goes
 * through it. An id that is not in the queue (unknown or ended) changes nothing, so an end is final.
 */
internal fun ToastQueue.removed(id: Long, reason: ToastEnd): ToastQueue = if (entry(id) == null) {
    this
} else {
    copy(
        plain = plain?.takeUnless { it.id == id },
        action = action?.takeUnless { it.id == id },
        waiting = waiting.filterNot { it.id == id },
        ends = ends + (id to reason),
    )
}

/** A repeat takes the newer toast (its callbacks are the current ones) and keeps the older id; null if none. */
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

internal fun ToastQueue.added(toast: Toast): ShownTo {
    val entry = ToastEntry(nextId, toast)
    val next = copy(nextId = nextId + 1)
    val older = action
    val queue = when {
        toast.slot == ToastSlot.Plain && plain == null -> next.copy(plain = entry)
        toast.slot == ToastSlot.Plain -> next.copy(waiting = waiting + entry).trimmed()
        older == null -> next.copy(action = entry)
        else -> next.copy(action = entry, waiting = listOf(older.unseen()) + waiting).trimmed()
    }
    return ShownTo(queue, entry.id)
}

/**
 * Drops the oldest waiting plain toast, by send order, until at most [MAX_WAITING] wait (S18). A toast that stays,
 * an undo offer and a toast pushed aside (all of them in the action place) are never dropped; when only those wait,
 * more than [MAX_WAITING] may wait. A new plain toast that finds nothing older to drop is the one left out.
 */
internal fun ToastQueue.trimmed(): ToastQueue {
    val dropped = waiting.filter { it.toast.slot == ToastSlot.Plain }.minByOrNull { it.id }
    return if (waiting.size <= MAX_WAITING || dropped == null) {
        this
    } else {
        removed(dropped.id, ToastEnd.Removed).trimmed()
    }
}

/** Fills each empty place with the first waiting toast that belongs there. */
internal fun ToastQueue.promoted(): ToastQueue {
    val nextPlain = if (plain == null) waiting.firstOrNull { it.toast.slot == ToastSlot.Plain } else null
    val nextAction = if (action == null) waiting.firstOrNull { it.toast.slot == ToastSlot.Action } else null
    return copy(
        plain = plain ?: nextPlain,
        action = action ?: nextAction,
        waiting = waiting.filterNot { it == nextPlain || it == nextAction },
    )
}

internal fun ToastQueue.updated(id: Long, change: (ToastEntry) -> ToastEntry): ToastQueue = copy(
    plain = plain?.let { if (it.id == id) change(it) else it },
    action = action?.let { if (it.id == id) change(it) else it },
    waiting = waiting.map { if (it.id == id) change(it) else it },
)
