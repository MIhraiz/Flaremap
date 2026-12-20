package com.raddware.flaremap.feature.onboarding.api

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.PolymorphicModuleBuilder

// The one route of A3: its steps are State, not routes (ADR 0014, decision 3).

@Serializable
public data object OnboardingRoute : NavKey

/** Registers every route of this feature for the polymorphic serialization of `NavKey` (ADR 0004). */
public fun PolymorphicModuleBuilder<NavKey>.onboardingRoutes() {
    subclass(OnboardingRoute::class, OnboardingRoute.serializer())
}
