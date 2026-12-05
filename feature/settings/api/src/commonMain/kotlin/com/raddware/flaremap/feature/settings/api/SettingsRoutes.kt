package com.raddware.flaremap.feature.settings.api

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.PolymorphicModuleBuilder

// The routes of H4, I3, the trackers switches, logs, About (P1 plan, section 3).

@Serializable
public data object SettingsRoute : NavKey

@Serializable
public data object AppearanceRoute : NavKey

@Serializable
public data object TrackersRoute : NavKey

@Serializable
public data object PrivacyRoute : NavKey

@Serializable
public data object DataRoute : NavKey

@Serializable
public data object LogsRoute : NavKey

@Serializable
public data object AboutRoute : NavKey

/** Registers every route of this feature for the polymorphic serialization of `NavKey` (ADR 0004). */
public fun PolymorphicModuleBuilder<NavKey>.settingsRoutes() {
    subclass(SettingsRoute::class, SettingsRoute.serializer())
    subclass(AppearanceRoute::class, AppearanceRoute.serializer())
    subclass(TrackersRoute::class, TrackersRoute.serializer())
    subclass(PrivacyRoute::class, PrivacyRoute.serializer())
    subclass(DataRoute::class, DataRoute.serializer())
    subclass(LogsRoute::class, LogsRoute.serializer())
    subclass(AboutRoute::class, AboutRoute.serializer())
}
