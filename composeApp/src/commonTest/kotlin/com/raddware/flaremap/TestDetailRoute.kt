package com.raddware.flaremap

import androidx.navigation3.runtime.NavKey
import com.raddware.flaremap.feature.demo.api.demoRoutes
import com.raddware.flaremap.feature.demodetail.api.demoDetailRoutes
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic

/**
 * A second route with an argument, for the navigation tests: since C27 the demo has one route only, and these tests
 * need entries that can be told apart (main-session choice of 2026-12-01, ADR 0004).
 */
@Serializable
internal data class TestDetailRoute(val itemId: String) : NavKey

/** The app's routes plus [TestDetailRoute], for the saved back stack in tests. */
internal val testRouteSerializers: SerializersModule = SerializersModule {
    polymorphic(NavKey::class) {
        demoRoutes()
        demoDetailRoutes()
        subclass(TestDetailRoute::class, TestDetailRoute.serializer())
    }
}
