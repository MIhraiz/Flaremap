package com.raddware.flaremap

import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import kotlinx.serialization.Serializable
import kotlin.test.Test
import kotlin.test.assertFailsWith

/** The host has an entry for every registered route (ADR 0004), so no route the navigator holds is unknown. */
class AppEntriesTest {
    private val provider = entryProvider(builder = appEntries)

    @Test
    fun everyRouteHasAnEntry() {
        // The provider throws for a route without an entry.
        everyRoute.forEach { route -> provider(route) }
    }

    @Test
    fun aRouteWithoutAnEntryIsUnknown() {
        assertFailsWith<IllegalStateException> { provider(RouteWithoutEntry) }
    }

    @Serializable
    private data object RouteWithoutEntry : NavKey
}
