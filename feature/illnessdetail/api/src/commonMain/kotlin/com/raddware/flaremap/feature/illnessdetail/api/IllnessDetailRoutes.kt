package com.raddware.flaremap.feature.illnessdetail.api

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.PolymorphicModuleBuilder

// The routes of C2, D8 delta, E7 grid (P1 plan, section 3).

@Serializable
public data class IllnessDetailRoute(val illnessId: String) : NavKey

@Serializable
public data class PhotoRoute(val photoId: String) : NavKey

/** Registers every route of this feature for the polymorphic serialization of `NavKey` (ADR 0004). */
public fun PolymorphicModuleBuilder<NavKey>.illnessDetailRoutes() {
    subclass(IllnessDetailRoute::class, IllnessDetailRoute.serializer())
    subclass(PhotoRoute::class, PhotoRoute.serializer())
}
