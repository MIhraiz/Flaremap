package com.raddware.flaremap.core.toast

import com.raddware.flaremap.core.localization.LocalizedText

/**
 * A message for the toast host (toast design 17; `DESIGN_SYSTEM.md` section 11). One kind per type, so a kind cannot
 * carry what it never has: Confirmation has no action, Undo always has its own. How long each kind stays is the host's
 * rule, not the sender's: 4 s without an action, 10 s with one, and Error and Undo stay until closed (17-b4).
 *
 * [message] is a [LocalizedText] the host resolves when it draws, in the language the app shows, so a toast on screen
 * follows a language change (ADR 0011 amendment, L10N-05). Its implementers are objects, enum entries or data classes,
 * so equal messages are equal and a repeat is found (17-b6).
 */
public sealed interface Toast {
    public val message: LocalizedText

    /** Something finished ("Saved"). */
    public data class Confirmation(override val message: LocalizedText) : Toast

    /** Neutral news ("Range changed"), with an optional action. */
    public data class Info(override val message: LocalizedText, val action: ToastAction? = null) : Toast

    /** Something needs attention ("Low storage"), with an optional action. */
    public data class Warning(override val message: LocalizedText, val action: ToastAction? = null) : Toast

    /** Something failed ("Couldn't save"), usually with Retry. It stays until closed. */
    public data class Error(override val message: LocalizedText, val action: ToastAction? = null) : Toast

    /** No connection, with an optional action. */
    public data class Offline(override val message: LocalizedText, val action: ToastAction? = null) : Toast

    /**
     * An undo offer for an action just taken ("Entry deleted"). It stays until Undo, its close button, a newer undo
     * offer or the end of the process; moving between screens keeps it (UI-11, 17-b3). [onUndo] runs once, on the
     * thread that drew the toast, after the offer has left the screen; work that must finish goes to the repository's
     * application scope (MVI-11), because the screen that sent the offer may be gone.
     */
    public data class Undo(
        override val message: LocalizedText,
        val onUndo: () -> Unit,
        val icon: UndoIcon = UndoIcon.None,
    ) : Toast
}

/**
 * A text action on a toast ("Retry", "Change"), with an optional [icon]. [onAction] runs once, on the thread that
 * drew the toast, after the toast has left the screen; like [Toast.Undo.onUndo], it must not depend on the sending
 * screen still being there.
 */
public data class ToastAction(val label: LocalizedText, val icon: ToastActionIcon? = null, val onAction: () -> Unit)

/** The icon an action may carry before its label (HANDOFF section 2.1: "Retry" carries `ic_retry`). */
public enum class ToastActionIcon {
    Retry,
}

/** The icon of the action an undo offer reverses (HANDOFF section 3, question 2). */
public enum class UndoIcon {
    None,
    Delete,
    Archive,
}
