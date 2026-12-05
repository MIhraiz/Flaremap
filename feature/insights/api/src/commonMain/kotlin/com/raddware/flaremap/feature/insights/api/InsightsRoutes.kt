package com.raddware.flaremap.feature.insights.api

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.PolymorphicModuleBuilder

// The routes of D1 (P1 plan, section 3).

@Serializable
public data object InsightsRoute : NavKey

@Serializable
public data class ChartRoute(val chartKey: String) : NavKey

/** Registers every route of this feature for the polymorphic serialization of `NavKey` (ADR 0004). */
public fun PolymorphicModuleBuilder<NavKey>.insightsRoutes() {
    subclass(InsightsRoute::class, InsightsRoute.serializer())
    subclass(ChartRoute::class, ChartRoute.serializer())
}
