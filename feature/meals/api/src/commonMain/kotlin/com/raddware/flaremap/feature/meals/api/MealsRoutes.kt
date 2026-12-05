package com.raddware.flaremap.feature.meals.api

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.PolymorphicModuleBuilder

// The routes of B2 (P1 plan, section 3).

@Serializable
public data class MealRoute(val mealId: String? = null) : NavKey

@Serializable
public data object MealTagsRoute : NavKey

/** Registers every route of this feature for the polymorphic serialization of `NavKey` (ADR 0004). */
public fun PolymorphicModuleBuilder<NavKey>.mealsRoutes() {
    subclass(MealRoute::class, MealRoute.serializer())
    subclass(MealTagsRoute::class, MealTagsRoute.serializer())
}
