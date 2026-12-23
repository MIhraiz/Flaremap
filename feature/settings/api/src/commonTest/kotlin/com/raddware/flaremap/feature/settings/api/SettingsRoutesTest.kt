package com.raddware.flaremap.feature.settings.api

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
class SettingsRoutesTest {
    private val module = SerializersModule { polymorphic(NavKey::class) { settingsRoutes() } }

    /** One value of every route of this feature, with its own serializer. */
    private val everyRoute: List<Pair<NavKey, KSerializer<out NavKey>>> = listOf(
        SettingsRoute to SettingsRoute.serializer(),
        AppearanceRoute to AppearanceRoute.serializer(),
        TrackersRoute to TrackersRoute.serializer(),
        PrivacyRoute to PrivacyRoute.serializer(),
        DataRoute to DataRoute.serializer(),
        LogsRoute() to LogsRoute.serializer(),
        LogsRoute(openReport = true) to LogsRoute.serializer(),
        AboutRoute to AboutRoute.serializer(),
        LicencesRoute to LicencesRoute.serializer(),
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
