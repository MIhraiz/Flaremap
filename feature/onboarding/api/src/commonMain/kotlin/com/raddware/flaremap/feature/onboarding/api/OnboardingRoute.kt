package com.raddware.flaremap.feature.onboarding.api

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.PolymorphicModuleBuilder

// The routes of A3 (P1 plan, section 3).

@Serializable
public data object OnboardingRoute : NavKey

/** Registers every route of this feature for the polymorphic serialization of `NavKey` (ADR 0004). */
public fun PolymorphicModuleBuilder<NavKey>.onboardingRoutes() {
    subclass(OnboardingRoute::class, OnboardingRoute.serializer())
}
