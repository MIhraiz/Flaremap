package com.raddware.flaremap.core.data.treatments

import com.raddware.flaremap.core.data.checkin.CheckInRules
import com.raddware.flaremap.core.data.sleep.SleepRules
import kotlin.time.Instant

/** A treatment that passed [TreatmentRules.validate], as it is stored: trimmed text, sorted times, no stray fields. */
public class ValidTreatment internal constructor(public val details: TreatmentDetails)

/** What the data layer requires of treatments and doses, in one place so the Room repository and the fake agree. */
public object TreatmentRules {
    public const val MAX_NAME: Int = 80
    public const val MAX_NOTE: Int = 200
    public const val MAX_REASON: Int = 200
    public const val MAX_TIMES: Int = 12
    public const val MAX_ILLNESSES: Int = 20
    public const val MINUTES_PER_DAY: Int = 24 * 60

    /**
     * The treatment as it will be stored, or `null` when it cannot be saved: a blank or over-long name, a note over
     * [MAX_NOTE] characters, a stop day before the start day, an at-set-times treatment with no time or no weekday, a
     * time outside the day or repeated, more than [MAX_TIMES] times, or more than [MAX_ILLNESSES] illnesses. An
     * as-needed treatment keeps no times and no weekdays, and no reminder (there is nothing to remind at).
     */
    public fun validate(details: TreatmentDetails): ValidTreatment? {
        val name = details.name.trim()
        val note = details.doseNote?.trim()?.takeIf { it.isNotEmpty() }
        val times = if (details.asNeeded) emptyList() else details.times.sorted()
        val fits = scheduleFits(details, times) && textFits(name, note) && datesFit(details) && linksFit(details)
        return if (fits) {
            ValidTreatment(
                details.copy(
                    name = name,
                    doseNote = note,
                    times = times,
                    weekdays = if (details.asNeeded) emptySet() else details.weekdays,
                    reminderOn = details.reminderOn && !details.asNeeded,
                ),
            )
        } else {
            null
        }
    }

    private fun scheduleFits(details: TreatmentDetails, times: List<Int>): Boolean {
        val distinct = times.size == times.toSet().size && times.all { it in 0 until MINUTES_PER_DAY }
        val timed = times.isNotEmpty() && times.size <= MAX_TIMES && details.weekdays.isNotEmpty()
        return distinct && (details.asNeeded || timed)
    }

    private fun textFits(name: String, note: String?) =
        name.isNotEmpty() && name.length <= MAX_NAME && (note?.length ?: 0) <= MAX_NOTE

    private fun datesFit(details: TreatmentDetails) = details.stopDay == null || details.stopDay >= details.startDay

    private fun linksFit(details: TreatmentDetails): Boolean {
        val ids = details.illnessIds
        return ids.size <= MAX_ILLNESSES && ids.size == ids.toSet().size
    }

    /** Whether the treatment runs on local [day]: from its start day to its stop day, both included. */
    public fun runsOn(treatment: Treatment, day: Long): Boolean =
        day >= treatment.startDay && (treatment.stopDay == null || day <= treatment.stopDay)

    /** Whether [treatment] has a scheduled dose at [minute] on local [day]. As-needed treatments have none. */
    public fun hasDose(treatment: Treatment, day: Long, minute: Int): Boolean =
        !treatment.asNeeded && runsOn(treatment, day) && minute in treatment.times &&
            SleepRules.weekdayOf(day) in treatment.weekdays

    /** Whether a dose or use may be added for local [day] when today is [today]: not in the future, 30 days back. */
    public fun dayAllowed(day: Long, today: Long): Boolean = CheckInRules.withinBackfill(day, today)

    /** An as-needed reason trimmed, `null` when empty. */
    public fun cleanReason(text: String?): String? = text?.trim()?.takeIf { it.isNotEmpty() }

    /**
     * Every scheduled dose of local [day], earliest first, each with its mark from [doses]. A dose is the treatment and
     * its time: a mark counts only for the exact dose it was made on (owner, 2026-12-09, Q13a).
     */
    public fun dosesOn(treatments: List<Treatment>, doses: List<Dose>, day: Long): List<ScheduledDose> =
        treatments.flatMap { treatment ->
            treatment.times.filter { hasDose(treatment, day, it) }.map { minute ->
                val mark = doses.firstOrNull {
                    it.treatmentId == treatment.id && it.localDay == day && it.scheduledMinute == minute
                }
                ScheduledDose(treatment, day, minute, mark)
            }
        }.sortedWith(compareBy({ it.minute }, { it.treatment.name.lowercase() }, { it.treatment.id }))

    /**
     * What the Next treatment card shows at [now] in [zoneId], one row per dose, by time and then by name.
     *
     * Started doses: of each treatment's doses today whose time has come, take its latest one; if that dose is
     * unmarked it is shown. So a dose nobody marked stays on the card until the same treatment's next scheduled dose
     * starts or the day ends, and doses of other treatments do not replace it (owner, 2026-12-09, Q13b: "Stays until
     * its own next dose"). A treatment's older unmarked doses are never shown again once a later one has started,
     * and a marked latest dose shows nothing for that treatment.
     *
     * Upcoming doses: only when no started dose is shown, the unmarked doses at the first time still to come, all of
     * them (owner, 2026-12-09: "Both, one row each"). With neither, the list is empty ("Nothing due today").
     * Nothing is inferred from timing. [doses] holds today's doses.
     */
    public fun next(treatments: List<Treatment>, doses: List<Dose>, now: Instant, zoneId: String): List<ScheduledDose> {
        val day = CheckInRules.localDay(now, zoneId)
        val minuteNow = SleepRules.localMinute(now, zoneId)
        if (day == null || minuteNow == null) return emptyList()
        val today = dosesOn(treatments, doses, day)
        val started = today.filter { it.minute <= minuteNow }.groupBy { it.treatment.id }
            .mapNotNull { (_, own) -> own.maxByOrNull { it.minute }?.takeIf { it.mark == null } }
        val comingTime = today.filter { it.minute > minuteNow && it.mark == null }.minOfOrNull { it.minute }
        val coming = today.filter { it.minute == comingTime && it.mark == null }
        return started.ifEmpty {
            coming
        }.sortedWith(compareBy({ it.minute }, { it.treatment.name.lowercase() }, { it.treatment.id }))
    }
}
