package com.raddware.flaremap.core.navigation

import androidx.navigation3.runtime.NavKey

/** What an editor would lose if it left the back stack now. */
public enum class EditorDraft {
    /** Nothing: it may go at once. */
    Unchanged,

    /** Changes the user has not saved: the user is asked first (UI-11). */
    Changed,

    /** A write is running: the user goes nowhere until it ends, as the editor's own Close does (MVI-11). */
    Saving,
}

/**
 * The editors that are open, so a navigation by the user never drops unsaved changes unasked (ADR 0004, amendment of
 * 2026-12-20). An editor only says what it has to lose: whether to ask, and the question, are the app's. Its own Close
 * and Back stay its own (NAV-06).
 */
public interface EditorDrafts {
    /**
     * Registers the editor of [route] until the result is closed. Its ViewModel calls this when it is created and
     * closes the result when it is cleared, both on the main thread. [draft] is read on the main dispatcher, each time
     * a change would take [route] off the back stack. Two live editors never share a route: an editor is told apart
     * from another, also one still leaving, by its route alone, so a route that could repeat carries a number.
     */
    public fun register(route: NavKey, draft: () -> EditorDraft): AutoCloseable
}
