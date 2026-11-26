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
}
