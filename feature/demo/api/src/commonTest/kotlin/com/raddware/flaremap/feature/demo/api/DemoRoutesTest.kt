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
        assertEquals(DemoListRoute.serializer(), module.getPolymorphic(NavKey::class, DemoListRoute))
    }

    @Test
    fun everyRouteIsRegisteredForItsSerialName() {
        val serializer = DemoListRoute.serializer()
        assertEquals(serializer, module.getPolymorphic(NavKey::class, serializer.descriptor.serialName))
    }
}
