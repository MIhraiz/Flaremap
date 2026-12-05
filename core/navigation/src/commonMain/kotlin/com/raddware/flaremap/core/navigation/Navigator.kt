package com.raddware.flaremap.core.navigation

import androidx.navigation3.runtime.NavKey

/**
 * The back stacks of the top-level destinations, one per destination the user has open (ADR 0004). Calls may be
 * queued to the main dispatcher, so they return nothing (NAV-04).
 */
public interface Navigator {
    /**
     * Every kept stack, in the order the host shows them, the shown stack last, so each entry below keeps its state.
     * Backed by snapshot state.
     */
    public val backStack: List<NavKey>

    /** False at the root of the start destination, where the platform handles back. Backed by snapshot state. */
    public val canGoBack: Boolean

    /** Pushes [route] onto the shown stack. */
    public fun navigate(route: NavKey)

    /** Does nothing at the root of the start destination, where the platform handles back. */
    public fun goBack()

    /** The stacks as they are now, to be saved. Called only by the app root, on the main dispatcher (ADR 0004). */
    public fun snapshot(): NavigationSnapshot

    /**
     * Replaces the stacks with saved ones at once. Called only by the app root, on the main dispatcher, when it starts
     * again after the platform saved its state (ADR 0004).
     */
    public fun restore(snapshot: NavigationSnapshot)
}
