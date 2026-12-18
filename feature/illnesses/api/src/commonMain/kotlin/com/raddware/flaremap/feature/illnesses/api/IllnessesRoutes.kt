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

/**
 * The metric editor for the illness editor's request [requestKey]: the illness editor keeps its unsaved draft, so the
 * metric editor edits one of the draft's metrics, or a new one, and hands it back to the draft (owner, 2026-12-18,
 * S802); everything is saved with the illness.
 */
@Serializable
public data class MetricEditorRoute(val requestKey: String) : NavKey

/** A saved illness's flare threshold, opened from its editor (owner, 2026-12-18, S801). */
@Serializable
public data class ThresholdRoute(val illnessId: String) : NavKey

/** Registers every route of this feature for the polymorphic serialization of `NavKey` (ADR 0004). */
public fun PolymorphicModuleBuilder<NavKey>.illnessesRoutes() {
    subclass(IllnessesRoute::class, IllnessesRoute.serializer())
    subclass(AddIllnessRoute::class, AddIllnessRoute.serializer())
    subclass(IllnessEditorRoute::class, IllnessEditorRoute.serializer())
    subclass(MetricEditorRoute::class, MetricEditorRoute.serializer())
    subclass(ThresholdRoute::class, ThresholdRoute.serializer())
}
