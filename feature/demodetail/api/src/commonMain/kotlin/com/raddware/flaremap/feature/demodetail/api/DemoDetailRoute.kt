package com.raddware.flaremap.feature.demodetail.api

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.PolymorphicModuleBuilder

/** The proof slice's detail of one sample item (plan, C34). */
@Serializable
public data class DemoDetailRoute(val itemId: String) : NavKey

/** Registers every route of this feature for the polymorphic serialization of `NavKey` (ADR 0004). */
public fun PolymorphicModuleBuilder<NavKey>.demoDetailRoutes() {
    subclass(DemoDetailRoute::class, DemoDetailRoute.serializer())
}
