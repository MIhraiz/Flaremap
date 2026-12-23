package com.raddware.flaremap.feature.checkin.api

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.PolymorphicModuleBuilder

// The routes of B1, E1 input, E2, B4 context section (P1 plan, section 3).

/**
 * @param opening tells apart check-ins that are open at once with equal other fields: the navigation host keeps saved
 * state and the ViewModel by the route's value, so two equal routes in two kept stacks would share both. The quick log
 * (`:composeApp`) gives each new check-in the next number, and a check-in closes by it
 * ([CheckInNavigation.closeCheckIn]).
 */
@Serializable
public data class CheckInRoute(val checkInId: String? = null, val epochDay: Long? = null, val opening: Int = 0) :
    NavKey

/** Registers every route of this feature for the polymorphic serialization of `NavKey` (ADR 0004). */
public fun PolymorphicModuleBuilder<NavKey>.checkInRoutes() {
    subclass(CheckInRoute::class, CheckInRoute.serializer())
}
