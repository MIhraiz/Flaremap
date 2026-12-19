package com.raddware.flaremap.core.data.illnesses

import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import kotlin.time.Instant

/**
 * An illness a person tracks (SPEC A2). [position] orders the person's active illnesses, lowest first; a new or
 * restored illness comes last. [templateKey] names the template it was made from, `null` for a blank one. An illness
 * is archived, never deleted, with one exception: onboarding takes back one it made (`OnboardingIllnesses`).
 * [archivedAt] is when it was archived, or `null` while it is active.
 */
public data class Illness(
    val id: String,
    val personId: String,
    val name: String,
    val accent: Accent,
    val shape: IdentityShape,
    val templateKey: String?,
    val position: Int,
    val archivedAt: Instant?,
    val created: Instant,
) {
    val isArchived: Boolean get() = archivedAt != null
}

/** What the user enters for an illness; the caller passes every value, the data layer sets no default. */
public data class IllnessDetails(val name: String, val accent: Accent, val shape: IdentityShape)
