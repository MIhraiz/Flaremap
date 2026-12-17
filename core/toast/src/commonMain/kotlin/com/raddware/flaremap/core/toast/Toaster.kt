package com.raddware.flaremap.core.toast

/**
 * Sends toasts. The one thing a feature injects for them: the queue, the timing and the look sit behind it, so
 * they can be replaced without touching a feature (owner, 2026-12-05). Safe to call from any thread; it never
 * suspends or throws.
 */
public interface Toaster {
    /**
     * Queues [toast] and returns its handle. A repeat of a toast that is showing or waiting (same kind, message and
     * "has an action or not", never an undo offer) makes no second toast: the handle is the existing one's.
     */
    public fun show(toast: Toast): ToastHandle
}

/** One sent toast. */
public interface ToastHandle {
    /** Where the toast is now; read it when needed (for example: "is the exit toast still up?"). */
    public val status: ToastStatus

    /** Takes the toast away, showing or waiting, without running its action. Does nothing once it has ended. */
    public fun dismiss()

    /**
     * Returns when the toast has ended, with the reason (ADR 0011, the `awaitEnded` amendment). The end happens once
     * and its reason never changes: a call made after it returns at once with the same reason, and any number of
     * callers may wait. Waiting for a place is not an end, nor is a repeat: the handles of a repeat share one end.
     * Cancelling the wait only stops the wait; the toast stays. On [ToastEnd.Acted] the toast ends before its action
     * runs, so a caller decides from the reason, never from which came first. Safe from any thread; throws nothing
     * but `CancellationException`.
     */
    public suspend fun awaitEnded(): ToastEnd
}

/** Why a toast ended. */
public enum class ToastEnd {
    /** Its action or Undo was pressed. */
    Acted,

    /** The user closed it: the close button or a swipe. Escape does not close a toast (S658). */
    Closed,

    /** Its time on screen was up. */
    TimedOut,

    /** A holder of its handle called [ToastHandle.dismiss]. */
    Dismissed,

    /** The library took it away: a newer undo offer, a person switch, or a full queue (which drops it unseen). */
    Removed,
}

/** Where a sent toast is. */
public enum class ToastStatus {
    /** Not shown yet: waiting for a place in the stack. */
    Waiting,

    /** On screen, or about to be. */
    Showing,

    /** Gone: timed out, closed, acted on, dismissed, replaced or dropped from a full waiting list. */
    Ended,
}
