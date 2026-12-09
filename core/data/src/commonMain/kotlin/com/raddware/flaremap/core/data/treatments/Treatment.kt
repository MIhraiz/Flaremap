package com.raddware.flaremap.core.data.treatments

import com.raddware.flaremap.core.data.sleep.Weekday
import kotlin.time.Instant

/** The four kinds of treatment (SPEC B5). [storedName] is the stored key. */
public enum class TreatmentKind(internal val storedName: String) {
    Med("med"),
    Cream("cream"),
    Supplement("supplement"),
    Therapy("therapy"),
}

/** What a person did with a dose. [storedName] is the stored key. */
public enum class DoseStatus(internal val storedName: String) {
    Taken("taken"),
    Skipped("skipped"),
}

/**
 * One treatment of one person. A scheduled one has [times] (minutes after local midnight, earliest first) on its
 * [weekdays]; an as-needed one ([asNeeded]) has neither. It runs from [startDay] to [stopDay] (local days, days since
 * 1970-01-01; `null` is no stop) and is stopped after that: stopping keeps its doses, deleting removes them (10-b2).
 * [illnessIds] link it to the person's illnesses; none means it belongs to the person only (10-b4).
 */
public data class Treatment(
    val id: String,
    val personId: String,
    val name: String,
    val kind: TreatmentKind,
    val doseNote: String?,
    val asNeeded: Boolean,
    val times: List<Int>,
    val weekdays: Set<Weekday>,
    val startDay: Long,
    val stopDay: Long?,
    val reminderOn: Boolean,
    val illnessIds: List<String>,
)

/** What a caller gives to create or change a treatment. [TreatmentRules.validate] decides what is accepted. */
public data class TreatmentDetails(
    val name: String,
    val kind: TreatmentKind,
    val doseNote: String? = null,
    val asNeeded: Boolean = false,
    val times: List<Int> = emptyList(),
    val weekdays: Set<Weekday> = emptySet(),
    val startDay: Long,
    val stopDay: Long? = null,
    val reminderOn: Boolean = false,
    val illnessIds: List<String> = emptyList(),
)

/**
 * A mark on a dose. A scheduled dose is a treatment plus its scheduled time ([localDay] and [scheduledMinute]); an
 * as-needed use has no [scheduledMinute] and its [localDay] is the day it was used. [markedAt] is when the person
 * marked it (when they used it, for as-needed), read in [zoneId]. [reason] is the optional free text of an as-needed
 * use; it stays on the device.
 */
public data class Dose(
    val id: String,
    val personId: String,
    val treatmentId: String,
    val localDay: Long,
    val scheduledMinute: Int?,
    val status: DoseStatus,
    val markedAt: Instant,
    val zoneId: String,
    val reason: String?,
)

/** One scheduled dose of one day: the pill and the time, and its [mark] when the person has marked it. */
public data class ScheduledDose(val treatment: Treatment, val localDay: Long, val minute: Int, val mark: Dose?)
