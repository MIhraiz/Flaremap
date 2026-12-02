package com.raddware.flaremap.feature.demo.api

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.PolymorphicModuleBuilder

/** The demo's start: the gap demo screen (plan, section 13). */
@Serializable
public data object DemoRoute : NavKey

/** The proof slice's list of sample items (plan, C34); the start route once its screen lands. */
@Serializable
public data object DemoListRoute : NavKey

/** Registers every demo route for the polymorphic serialization of `NavKey`, which iOS and desktop need (ADR 0004). */
public fun PolymorphicModuleBuilder<NavKey>.demoRoutes() {
    subclass(DemoRoute::class, DemoRoute.serializer())
    subclass(DemoListRoute::class, DemoListRoute.serializer())
}
