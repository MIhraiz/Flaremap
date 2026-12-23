package com.raddware.flaremap.feature.treatments.api

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.PolymorphicModuleBuilder

// The routes of B5 (P1 plan, section 3).

@Serializable
public data object TreatmentsRoute : NavKey

/** [opening] numbers each opening, so an editor is never equal to one still leaving (ADR 0004; S1040). */
@Serializable
public data class TreatmentEditorRoute(val treatmentId: String? = null, val opening: Int = 0) : NavKey

@Serializable
public data class AsNeededRoute(val treatmentId: String, val opening: Int = 0) : NavKey

/** Registers every route of this feature for the polymorphic serialization of `NavKey` (ADR 0004). */
public fun PolymorphicModuleBuilder<NavKey>.treatmentsRoutes() {
    subclass(TreatmentsRoute::class, TreatmentsRoute.serializer())
    subclass(TreatmentEditorRoute::class, TreatmentEditorRoute.serializer())
    subclass(AsNeededRoute::class, AsNeededRoute.serializer())
}
