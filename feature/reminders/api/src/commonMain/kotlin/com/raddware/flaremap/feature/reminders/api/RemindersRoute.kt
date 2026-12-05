package com.raddware.flaremap.feature.reminders.api

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.PolymorphicModuleBuilder

// The routes of B10 (P1 plan, section 3).

@Serializable
public data object RemindersRoute : NavKey

/** Registers every route of this feature for the polymorphic serialization of `NavKey` (ADR 0004). */
public fun PolymorphicModuleBuilder<NavKey>.remindersRoutes() {
    subclass(RemindersRoute::class, RemindersRoute.serializer())
}
