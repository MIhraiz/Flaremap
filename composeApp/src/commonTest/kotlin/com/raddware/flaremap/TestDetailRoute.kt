package com.raddware.flaremap

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic

/**
 * A route with an argument that no feature owns, for the navigation tests, which need entries that can be told apart
 * (main-session choice of 2026-12-01, ADR 0004).
 */
@Serializable
internal data class TestDetailRoute(val itemId: String) : NavKey

/** The app's routes plus [TestDetailRoute], for the saved back stack in tests. */
internal val testRouteSerializers: SerializersModule = SerializersModule {
    include(routeSerializers)
    polymorphic(NavKey::class) {
        subclass(TestDetailRoute::class, TestDetailRoute.serializer())
    }
}
