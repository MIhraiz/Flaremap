package com.raddware.flaremap.feature.people.api

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.PolymorphicModuleBuilder

// The routes of A1, C3 (P1 plan, section 3).

@Serializable
public data object PeopleRoute : NavKey

@Serializable
public data class PersonEditorRoute(val personId: String? = null) : NavKey

@Serializable
public data object PersonSwitcherRoute : NavKey

/** Registers every route of this feature for the polymorphic serialization of `NavKey` (ADR 0004). */
public fun PolymorphicModuleBuilder<NavKey>.peopleRoutes() {
    subclass(PeopleRoute::class, PeopleRoute.serializer())
    subclass(PersonEditorRoute::class, PersonEditorRoute.serializer())
    subclass(PersonSwitcherRoute::class, PersonSwitcherRoute.serializer())
}
