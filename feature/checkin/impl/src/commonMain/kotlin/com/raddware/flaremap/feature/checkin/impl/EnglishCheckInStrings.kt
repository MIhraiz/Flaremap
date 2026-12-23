package com.raddware.flaremap.feature.checkin.impl

import com.raddware.flaremap.core.localization.isolate

private const val MINUTES_PER_HOUR = 60

/** [CheckInStrings] in English. */
internal object EnglishCheckInStrings : CheckInStrings {
    override val title: String = "Check-in"
    override val howAreYou: String = "How are you?"

    override fun howIs(person: String): String = "How is ${isolate(person)}?"

    override val sameAsLastTime: String = "Same as last time"
    override val fromLastEntry: String = "From the last entry"
    override val save: String = "Save"
    override val saving: String = "Saving"
    override val empty: String = "No illnesses yet"
    override val addIllness: String = "Add illness"
    override val didNotLoad: String = "Couldn't load check-in"
    override val tryAgain: String = "Try again"
    override val personRemoved: String = "This person was removed"
    override val close: String = "Close"
    override val dismiss: String = "Dismiss"
    override val saveFailed: String = "Couldn't save, but what you entered is still here."

    override fun entryTaken(illness: String): String =
        "${isolate(illness)} already has an entry today. Deselect it to save."

    override val didNotUpdate: String = "Check-in did not update"
    override val discardTitle: String = "Discard changes?"
    override val discardBody: String = "What you entered in this check-in won't be saved."
    override val keepEditing: String = "Keep editing"
    override val discard: String = "Discard"
    override val lateNotSaved: String = "Check-in was not saved"
    override val lateEntryTaken: String = "Check-in was not saved: an illness has an entry that day"
    override val latePersonGone: String = "Check-in was not saved: the person was removed"
    override val inputs: CheckInStrings.Inputs = EnglishCheckInInputs
    override val samples: CheckInStrings.Samples = EnglishCheckInSamples
}

private object EnglishCheckInInputs : CheckInStrings.Inputs {
    override val clear: String = "Clear"

    override fun clearMetric(metric: String): String = "Clear ${isolate(metric)}"

    override val noValue: String = "No value"
    override val none: String = "None"
    override val lower: String = "Lower"
    override val higher: String = "Higher"

    override fun severity(value: Int): String = "Severity $value of 10"

    override fun severityBand(lower: Int, upper: Int): String = "Severity $lower to $upper"

    override val yes: String = "Yes"
    override val no: String = "No"
    override val otherDuration: String = "Other"

    override fun duration(minutes: Int): String = when {
        minutes < MINUTES_PER_HOUR -> "$minutes min"
        minutes % MINUTES_PER_HOUR == 0 -> "${minutes / MINUTES_PER_HOUR} h"
        else -> "${minutes / MINUTES_PER_HOUR} h ${minutes % MINUTES_PER_HOUR} min"
    }

    override val fewer: String = "One fewer"
    override val more: String = "One more"

    override fun count(count: Int, unit: String?): String = if (unit == null) "$count" else "$count ${isolate(unit)}"

    override fun bristolType(type: Int): String = "Bristol type $type"

    override val note: String = "Note"
}

private object EnglishCheckInSamples : CheckInStrings.Samples {
    override val person: String = "Sam"
    override val eczema: String = "Eczema"
    override val ibs: String = "IBS"
    override val itch: String = "Itch"
    override val sleptWell: String = "Slept well"
    override val showers: String = "Showers"
    override val showersUnit: String = "showers"
    override val scratching: String = "Scratching"
    override val notes: String = "Notes"
    override val noteText: String = "Dry skin after swimming"
    override val stool: String = "Stool"
}
