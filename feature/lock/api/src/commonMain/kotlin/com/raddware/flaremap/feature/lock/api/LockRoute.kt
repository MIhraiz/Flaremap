package com.raddware.flaremap.feature.lock.api

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.PolymorphicModuleBuilder

// The routes of I1, the lock screen, shown by the root above the host (P1 plan, section 3).

@Serializable
public data object LockRoute : NavKey

/** Registers every route of this feature for the polymorphic serialization of `NavKey` (ADR 0004). */
public fun PolymorphicModuleBuilder<NavKey>.lockRoutes() {
    subclass(LockRoute::class, LockRoute.serializer())
}
