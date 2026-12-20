package com.raddware.flaremap.feature.illnesses.api

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationStrategy
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import kotlin.test.Test
import kotlin.test.assertEquals

/** Without a format: the round trip through the saved back stack is proven in `:composeApp` (`SavedBackStackTest`). */
@OptIn(ExperimentalSerializationApi::class)
class IllnessesRoutesTest {
    private val module = SerializersModule { polymorphic(NavKey::class) { illnessesRoutes() } }

    /** One value of every route of this feature, with its own serializer. */
    private val everyRoute: List<Pair<NavKey, KSerializer<out NavKey>>> = listOf(
        IllnessesRoute to IllnessesRoute.serializer(),
        AddIllnessRoute to AddIllnessRoute.serializer(),
        IllnessEditorRoute(illnessId = "i1", templateKey = "t1", opening = 3) to IllnessEditorRoute.serializer(),
        MetricEditorRoute(requestKey = "r1") to MetricEditorRoute.serializer(),
        ThresholdRoute(illnessId = "i1") to ThresholdRoute.serializer(),
    )

    @Test
    fun everyRouteIsRegisteredForItsValue() {
        everyRoute.forEach { (route, serializer) ->
            assertEquals<SerializationStrategy<*>?>(serializer, module.getPolymorphic(NavKey::class, route))
        }
    }

    @Test
    fun everyRouteIsRegisteredForItsSerialName() {
        everyRoute.forEach { (_, serializer) ->
            val registered = module.getPolymorphic(NavKey::class, serializer.descriptor.serialName)

            assertEquals<DeserializationStrategy<*>?>(serializer, registered)
        }
    }
}
