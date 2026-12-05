package com.raddware.flaremap.feature.sleep.api

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.PolymorphicModuleBuilder

// The routes of B3 (P1 plan, section 3).

@Serializable
public data class NightRoute(val wakeEpochDay: Long) : NavKey

@Serializable
public data class NapRoute(val napId: String? = null) : NavKey

/** Registers every route of this feature for the polymorphic serialization of `NavKey` (ADR 0004). */
public fun PolymorphicModuleBuilder<NavKey>.sleepRoutes() {
    subclass(NightRoute::class, NightRoute.serializer())
    subclass(NapRoute::class, NapRoute.serializer())
}
