package com.raddware.flaremap.core.data.people

import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import kotlin.time.Instant

/**
 * A person whose illnesses and entries are tracked (SPEC A1). [position] orders people in lists, lowest first; a new
 * person comes last. [hidden] people are left out while the app is locked (SPEC I1).
 */
public data class Person(
    val id: String,
    val name: String,
    val accent: Accent,
    val shape: IdentityShape,
    val relation: Relation,
    val hidden: Boolean,
    val position: Int,
    val created: Instant,
)

/** What the user enters for a person; the caller passes every value, the data layer sets no default. */
public data class PersonDetails(val name: String, val accent: Accent, val shape: IdentityShape, val relation: Relation)
