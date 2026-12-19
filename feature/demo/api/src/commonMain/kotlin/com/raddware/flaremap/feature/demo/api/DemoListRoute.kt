package com.raddware.flaremap.feature.demo.api

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.PolymorphicModuleBuilder

/** The proof slice's list of sample items (plan, C34); the app no longer starts here (ADR 0014). */
@Serializable
public data object DemoListRoute : NavKey

/** Registers every demo route for the polymorphic serialization of `NavKey`, which iOS and desktop need (ADR 0004). */
public fun PolymorphicModuleBuilder<NavKey>.demoRoutes() {
    subclass(DemoListRoute::class, DemoListRoute.serializer())
}
