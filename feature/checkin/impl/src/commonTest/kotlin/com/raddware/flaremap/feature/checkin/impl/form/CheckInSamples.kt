package com.raddware.flaremap.feature.checkin.impl.form

import com.raddware.flaremap.core.data.illnesses.MetricType
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape

internal val SAM = CheckInPerson("p1", "Sam", isMe = false)

/** Eczema asks for Itch, Sleep and Notes; its last entry had itch 6 and no sleep and no note. */
internal val ECZEMA = CheckInIllness(
    id = "eczema",
    name = "Eczema",
    accent = Accent.Blue,
    shape = IdentityShape.Arch,
    metrics = listOf(
        CheckInMetric("itch", "Itch", MetricType.Scale, unit = null),
        CheckInMetric("sleep", "Slept well", MetricType.YesNo, unit = null),
        CheckInMetric("notes", "Notes", MetricType.Note, unit = null),
    ),
    last = mapOf("itch" to numberValue(6)),
)

/** IBS was never logged. */
internal val IBS = CheckInIllness(
    id = "ibs",
    name = "IBS",
    accent = Accent.Rose,
    shape = IdentityShape.Pill,
    metrics = listOf(CheckInMetric("stool", "Stool", MetricType.Bristol, unit = null)),
)

internal fun reduce(state: CheckInState, vararg partials: CheckInPartial): CheckInState =
    partials.fold(state) { current, partial -> CheckInReducer.reduce(current, partial) }

/** The check-in as it opens on Sam's Eczema and IBS: Eczema selected and filled from its last entry. */
internal val OPENED = CheckInForm(setOf("eczema"), mapOf("itch" to numberValue(6)))
