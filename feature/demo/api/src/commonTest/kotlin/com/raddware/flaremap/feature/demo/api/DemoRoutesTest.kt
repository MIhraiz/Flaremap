package com.raddware.flaremap.feature.demo.api

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import kotlin.test.Test
import kotlin.test.assertEquals

/** Without a format: a round trip through the saved back stack is proven with restore (C24). */
@OptIn(ExperimentalSerializationApi::class)
class DemoRoutesTest {
    private val module = SerializersModule { polymorphic(NavKey::class) { demoRoutes() } }

    @Test
    fun everyRouteIsRegisteredForItsValue() {
        assertEquals(DemoRoute.serializer(), module.getPolymorphic(NavKey::class, DemoRoute))
        assertEquals(DemoDetailRoute.serializer(), module.getPolymorphic(NavKey::class, DemoDetailRoute(itemId = "1")))
    }

    @Test
    fun everyRouteIsRegisteredForItsSerialName() {
        listOf(DemoRoute.serializer(), DemoDetailRoute.serializer()).forEach { serializer ->
            assertEquals(serializer, module.getPolymorphic(NavKey::class, serializer.descriptor.serialName))
        }
    }
}
