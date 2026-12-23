package com.raddware.flaremap.feature.settings.api

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.PolymorphicModuleBuilder

// The routes of H4, I3, the trackers switches, logs, About and its licences (P1 plan, section 3).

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

/**
 * Logs and reports; with [openReport], opened from the crash offer at the start, its report's preview opens at once and
 * reads the log and the crash record itself. A flag only: the report's text never goes into a route (ADR 0008).
 */
@Serializable
public data class LogsRoute(val openReport: Boolean = false) : NavKey

@Serializable
public data object AboutRoute : NavKey

/** The open-source licences, opened from About; a blank screen until the licences are listed (owner, 2026-12-13). */
@Serializable
public data object LicencesRoute : NavKey

/** Registers every route of this feature for the polymorphic serialization of `NavKey` (ADR 0004). */
public fun PolymorphicModuleBuilder<NavKey>.settingsRoutes() {
    subclass(SettingsRoute::class, SettingsRoute.serializer())
    subclass(AppearanceRoute::class, AppearanceRoute.serializer())
    subclass(TrackersRoute::class, TrackersRoute.serializer())
    subclass(PrivacyRoute::class, PrivacyRoute.serializer())
    subclass(DataRoute::class, DataRoute.serializer())
    subclass(LogsRoute::class, LogsRoute.serializer())
    subclass(AboutRoute::class, AboutRoute.serializer())
    subclass(LicencesRoute::class, LicencesRoute.serializer())
}
