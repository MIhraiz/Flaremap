package com.raddware.flaremap.feature.today.api

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.PolymorphicModuleBuilder

// The routes of C1, C4 past day, D2 evidence, D10 line, the cards (P1 plan, section 3).

@Serializable
public data object TodayRoute : NavKey

@Serializable
public data class DayRoute(val epochDay: Long) : NavKey

@Serializable
public data object EditTodayRoute : NavKey

@Serializable
public data class EvidenceRoute(val suspectKey: String) : NavKey

/** Registers every route of this feature for the polymorphic serialization of `NavKey` (ADR 0004). */
public fun PolymorphicModuleBuilder<NavKey>.todayRoutes() {
    subclass(TodayRoute::class, TodayRoute.serializer())
    subclass(DayRoute::class, DayRoute.serializer())
    subclass(EditTodayRoute::class, EditTodayRoute.serializer())
    subclass(EvidenceRoute::class, EvidenceRoute.serializer())
}
