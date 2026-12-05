package com.raddware.flaremap.feature.illnesses.api

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.PolymorphicModuleBuilder

// The routes of A2: list, templates, editor, metric editor, threshold (P1 plan, section 3).

@Serializable
public data object IllnessesRoute : NavKey

@Serializable
public data object AddIllnessRoute : NavKey

@Serializable
public data class IllnessEditorRoute(val illnessId: String? = null, val templateKey: String? = null) : NavKey

@Serializable
public data class MetricEditorRoute(val illnessId: String, val metricId: String? = null) : NavKey

/** Registers every route of this feature for the polymorphic serialization of `NavKey` (ADR 0004). */
public fun PolymorphicModuleBuilder<NavKey>.illnessesRoutes() {
    subclass(IllnessesRoute::class, IllnessesRoute.serializer())
    subclass(AddIllnessRoute::class, AddIllnessRoute.serializer())
    subclass(IllnessEditorRoute::class, IllnessEditorRoute.serializer())
    subclass(MetricEditorRoute::class, MetricEditorRoute.serializer())
}
