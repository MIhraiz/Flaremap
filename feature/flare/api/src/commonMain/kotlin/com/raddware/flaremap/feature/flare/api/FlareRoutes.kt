package com.raddware.flaremap.feature.flare.api

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.PolymorphicModuleBuilder

// The routes of B6, D3 (P1 plan, section 3).

@Serializable
public data object FlareRoute : NavKey

@Serializable
public data class EpisodeRoute(val episodeId: String) : NavKey

/** Registers every route of this feature for the polymorphic serialization of `NavKey` (ADR 0004). */
public fun PolymorphicModuleBuilder<NavKey>.flareRoutes() {
    subclass(FlareRoute::class, FlareRoute.serializer())
    subclass(EpisodeRoute::class, EpisodeRoute.serializer())
}
