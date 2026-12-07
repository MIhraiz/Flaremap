package com.raddware.flaremap.core.toast

/**
 * Sends toasts. The one thing a feature injects for them: the queue, the timing and the look sit behind it, so
 * they can be replaced without touching a feature (owner, 2026-12-05). Safe to call from any thread; it never
 * suspends or throws.
 */
public interface Toaster {
    /**
     * Queues [toast] and returns its handle. A repeat of a toast that is showing or waiting (same kind, message and
     * place, never an undo offer) makes no second toast: the handle is the existing one's.
     */
    public fun show(toast: Toast): ToastHandle
}

/** One sent toast. */
public interface ToastHandle {
    /** Where the toast is now; read it when needed (for example: "is the exit toast still up?"). */
    public val status: ToastStatus

    /** Takes the toast away, showing or waiting, without running its action. Does nothing once it has ended. */
    public fun dismiss()
}

/** Where a sent toast is. */
public enum class ToastStatus {
    /** Queued behind others; not on screen yet. */
    Waiting,

    /** On screen, or about to be. */
    Showing,

    /** Gone: timed out, closed, acted on, replaced or dropped from a full queue. */
    Ended,
}
