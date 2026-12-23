package com.raddware.flaremap.feature.onboarding.impl

import com.raddware.flaremap.core.data.illnesses.MetricDirection
import com.raddware.flaremap.core.data.illnesses.MetricType
import com.raddware.flaremap.core.data.sleep.Weekday
import com.raddware.flaremap.core.localization.isolate
import com.raddware.flaremap.core.localization.pluralEnglish

/** Onboarding's English texts (onboarding drafts). */
internal object EnglishOnboardingStrings : OnboardingStrings {
    override val back: String = "Back"
    override val next: String = "Next"
    override val skip: String = "Skip"
    override val start: String = "Start"
    override val tryAgain: String = "Try again"
    override val didNotLoad: String = "Couldn't load your setup"
    override val didNotSave: String = "Couldn't save this step"
    override val nameTitle: String = "Who is this for?"
    override val illnessesTitle: String = "What do you want to track?"
    override val illnessesLine: String = "Pick one or more. You can change this later."
    override val metricsTitle: String = "Confirm what to log"
    override val trackersTitle: String = "What else do you want to track?"
    override val workDaysTitle: String = "Which are work or school days?"
    override val workDaysLine: String = "Leave empty if every day is free."
    override val reminderTitle: String = "When should we remind you?"
    override val reminderLine: String = "Evening works for most people."
    override val me: String = "Me"
    override val someoneICareFor: String = "Someone I care for"
    override val nameLabel: String = "Name"
    override val other: String = "Other"
    override val illnessNameLabel: String = "Illness name"
    override val required: String = "Required"
    override val notRequired: String = "Not required"

    override fun metricLine(type: MetricType, direction: MetricDirection, unit: String?): String {
        val kind = when (type) {
            MetricType.Scale -> "Scale 0 to 10"
            MetricType.YesNo -> "Yes or no"
            MetricType.Count -> if (unit == null) "Count" else "Count in ${isolate(unit)}"
            MetricType.Duration -> "Duration"
            MetricType.Bristol -> "Bristol scale"
            MetricType.BodyArea -> "Body area"
            MetricType.Photo -> "Photo"
            MetricType.Note -> "Note"
        }
        return when (direction) {
            MetricDirection.Lower -> "$kind · lower is better"
            MetricDirection.Higher -> "$kind · higher is better"
            MetricDirection.None -> kind
        }
    }

    override fun illnessesKept(names: List<String>): String {
        val listed = joined(names.map(::isolate))
        return pluralEnglish(
            names.size,
            one = "$listed already has records, so it stays.",
            other = "$listed already have records, so they stay.",
        )
    }

    // "A, B and C", or "These illnesses" when no name is given.
    private fun joined(names: List<String>): String = when (names.size) {
        0 -> "These illnesses"
        1 -> names.single()
        else -> "${names.dropLast(1).joinToString(", ")} and ${names.last()}"
    }

    override fun weekday(day: Weekday): String = when (day) {
        Weekday.Monday -> "Monday"
        Weekday.Tuesday -> "Tuesday"
        Weekday.Wednesday -> "Wednesday"
        Weekday.Thursday -> "Thursday"
        Weekday.Friday -> "Friday"
        Weekday.Saturday -> "Saturday"
        Weekday.Sunday -> "Sunday"
    }

    override fun count(step: Int, of: Int): String = "$step of $of"

    override fun spokenCount(step: Int, of: Int): String = "Step $step of $of"
}
