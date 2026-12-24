package com.raddware.flaremap.core.designsystem

import com.raddware.flaremap.core.localization.isolate
import com.raddware.flaremap.core.localization.pluralEnglish

/** [DesignSystemStrings] in English. */
internal object EnglishDesignSystemStrings : DesignSystemStrings {
    override val sampleAction: String = "Save"
    override val sampleField: String = "Name"
    override val sampleValue: String = "Ada"
    override val sampleSwitch: String = "Reminders"
    override val sampleLoading: String = "Loading"
    override val sampleTitle: String = "Sample items"
    override val sampleBack: String = "Back"
    override val sampleRowTitle: String = "Amber sample"
    override val sampleRowTitleSecond: String = "Birch sample"
    override val sampleRowLine: String = "A short line of sample text"
    override val sampleCardText: String =
        "This is sample text for the first item. It runs to two or three lines so the card shows how body text wraps. None of it is real data."
    override val sampleUpdating: String = "Updating"
    override val sampleBannerTitle: String = "Something crashed"
    override val sampleBannerLine: String = "IllegalStateException: sample failure"
    override val sampleBannerDismiss: String = "Dismiss"
    override val sampleDetails: String = "Details"
    override val sampleSheetTitle: String = "Crash record"
    override val sampleClose: String = "Close"
    override val dragHandle: String = "Drag handle"
    override val moveUp: String = "Move up"
    override val moveDown: String = "Move down"
    override val sampleTrace: String = "Stack trace"
    override val sampleCopy: String = "Copy"
    override val sampleCopied: String = "Copied"
    override val sampleCopyFailed: String = "Couldn't copy"
    override val sampleNavToday: String = "Today"
    override val sampleNavIllnesses: String = "Illnesses"
    override val sampleNavInsights: String = "Insights"
    override val sampleQuickLog: String = "Quick log"
    override val sampleLog: String = "Log"
    override val sampleProgress: String = "2 of 6"
    override val sampleProgressSpoken: String = "Step 2 of 6"
    override val samplePeople: String = "People"
    override val sampleLoggedToday: String = "Logged today"
    override val sampleNotYetToday: String = "Not yet today"
    override val sampleMetric: String = "Itch"
    override val sampleYes: String = "Yes"
    override val sampleNo: String = "No"
    override val sampleOther: String = "Other"

    override fun sampleDuration(minutes: Int): String = when {
        minutes < MINUTES_PER_HOUR -> "$minutes min"
        minutes % MINUTES_PER_HOUR == 0 -> "${minutes / MINUTES_PER_HOUR} h"
        else -> "${minutes / MINUTES_PER_HOUR} h ${minutes % MINUTES_PER_HOUR} min"
    }

    override val sampleFewer: String = "One fewer"
    override val sampleMore: String = "One more"
    override val sampleNoValue: String = "No value"
    override val sampleUnit: String = "glasses"

    override fun sampleCountValue(count: Int): String = pluralEnglish(count, one = "1 glass", other = "$count glasses")

    override fun sampleBristolType(type: Int): String = "Bristol type $type"

    override val sampleNone: String = "None"

    override fun sampleSeverityValue(value: Int): String = "Severity $value of 10"

    override fun sampleSeverityBand(lower: Int, upper: Int): String = "Severity $lower to $upper"

    override val sampleLevelName: String = "Stress"

    override fun sampleLevel(level: Int): String = "Stress, level $level of 5"

    override val sampleLowestLevel: String = "Calm"
    override val sampleHighestLevel: String = "Very stressed"
    override val sampleCounterName: String = "Caffeine"
    override val sampleCounterFewer: String = "One less Caffeine"
    override val sampleCounterMore: String = "One more Caffeine"

    override fun sampleCounter(count: Int): String = "Caffeine, $count"

    override val sampleHours: String = "Hours"
    override val sampleMinutes: String = "Minutes"
    override val sampleHoursError: String = "Hours go from 0 to 23"
    override val sampleMinutesError: String = "Minutes go from 0 to 59"
    override val sampleTooShortError: String = "Enter 1 minute or more"
    override val sampleDurationPlaceholder: String = "0"

    override val sampleClear: String = "Clear"

    override fun sampleClearMetric(name: String): String = "Clear $name"

    override val sampleFromLastEntry: String = "From the last entry"

    override val sampleNote: String = "Note"

    override fun twelveHourTime(hour: Int, minute: Int, isPm: Boolean): String =
        "$hour:${minute.toString().padStart(2, '0')} ${if (isPm) "PM" else "AM"}"

    override val sampleTreatmentName: String = "Hydrocortisone cream"

    override val sampleTreatmentLine: String = "Cream · 8:00 AM, 8:00 PM"

    override val sampleAsNeededLine: String = "Med · As needed"

    override val sampleActive: String = "Active"

    override val sampleStopped: String = "Stopped"

    override val sampleNotLinked: String = "Not linked to an illness"
    override val sampleRingSpoken: String = "3 of 4 check-ins done"
    override val sampleSparklineSummary: String = "Eczema, last 7 days, between 2 and 5, now 4"
    override fun confidenceWord(confidence: AppConfidence): String = when (confidence) {
        AppConfidence.Low -> "Low"
        AppConfidence.Medium -> "Medium"
        AppConfidence.High -> "High"
    }

    override fun confidenceSpoken(confidence: AppConfidence): String =
        "Confidence ${confidenceWord(confidence).lowercase()}"

    override val sampleEvidenceSummary: String = "6 to 24 hours: a worse day followed 9 of 12 times"

    override val sampleEntryTime: String = "Entry time"

    override val dateTime: DesignSystemStrings.DateTime = EnglishDateTime

    override val sampleRingLabel: String = "Check-ins"
    override val appLogo: String = "Flaremap"
}

/** [DesignSystemStrings.DateTime] in English. */
internal object EnglishDateTime : DesignSystemStrings.DateTime {
    private val months = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December",
    )
    private val shortMonths = listOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec",
    )
    private val weekdays = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")

    override val dateTab: String = "Date"
    override val timeTab: String = "Time"
    override val now: String = "Now"
    override val cancel: String = "Cancel"
    override val apply: String = "Apply"

    override fun monthAndYear(month: Int, year: Int): String = "${months[month - 1]} $year"

    override fun wholeDay(weekday: Int, day: Int, month: Int, year: Int): String =
        "${weekdays[weekday - 1]}, $day ${months[month - 1]} $year"

    override fun dayAndTime(day: Int, month: Int, year: Int?, time: String): String {
        val date = "$day ${shortMonths[month - 1]}"
        return if (year == null) "$date, ${isolate(time)}" else "$date $year, ${isolate(time)}"
    }
}
