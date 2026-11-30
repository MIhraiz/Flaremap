package com.raddware.flaremap.core.navigation

import androidx.navigation3.runtime.NavKey

/** One back stack. Calls may be queued to the main dispatcher, so they return nothing (NAV-04). */
public interface Navigator {
    /** Backed by snapshot state. */
    public val backStack: List<NavKey>

    /** False at the root. Backed by snapshot state. */
    public val canGoBack: Boolean

    public fun navigate(route: NavKey)

    /** Does nothing at the root, where the platform handles back. */
    public fun goBack()

    /** The back stack as it is now, to be saved. Called only by the app root, on the main dispatcher (ADR 0004). */
    public fun snapshot(): NavigationSnapshot

    /**
     * Replaces the back stack with a saved one at once. Called only by the app root, on the main dispatcher, when it
     * starts again after the platform saved its state (ADR 0004).
     */
    public fun restore(snapshot: NavigationSnapshot)
}
