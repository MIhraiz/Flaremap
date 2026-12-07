package com.raddware.flaremap.core.analysis.patterns

import com.raddware.flaremap.core.analysis.episode.episodeDurationDays
import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome

/** The first minute of the morning band, 05:00 (owner, 2026-12-07; plan section 12). */
public const val MORNING_STARTS_AT_MINUTE: Int = 5 * 60

/** The first minute of the afternoon band, 12:00. */
public const val AFTERNOON_STARTS_AT_MINUTE: Int = 12 * 60

/** The first minute of the evening band, 17:00. */
public const val EVENING_STARTS_AT_MINUTE: Int = 17 * 60

/** The first minute of the night band, 22:00; the night runs through to 04:59. */
public const val NIGHT_STARTS_AT_MINUTE: Int = 22 * 60

/** The minutes in a day: a minute of the day is from 0 to this, not included. */
public const val MINUTES_PER_DAY: Int = 24 * 60

/** A part of the day, taken from an entry's local time. */
public enum class TimeOfDayBand { Morning, Afternoon, Evening, Night }

/** A day of the week, Monday first. */
public enum class Weekday { Monday, Tuesday, Wednesday, Thursday, Friday, Saturday, Sunday }

/**
 * One logged value of one metric, on the local day the record stores ([epochDay], days since the epoch; P1 plan,
 * decision 7), at [minuteOfDay] minutes after local midnight (0 to 1439), which the caller takes from the entry's
 * stored time and zone (KT-07).
 */
public data class PatternSample(public val epochDay: Long, public val minuteOfDay: Int, public val value: Double)

/**
 * The mean of the metric for one weekday or band, and the days behind it, so a screen can hide a thin result.
 *
 * @property mean the mean of the days' values, or null when no day has a value: a gap, not a zero (H3).
 * @property days how many distinct days have a value there.
 */
public data class PatternValue(public val mean: Double?, public val days: Int)

/** The [value] for one [weekday]. */
public data class WeekdayValue(public val weekday: Weekday, public val value: PatternValue)

/** The [value] for one [band]. */
public data class BandValue(public val band: TimeOfDayBand, public val value: PatternValue)

/** The band that holds [minuteOfDay]. */
public fun bandOf(minuteOfDay: Int): TimeOfDayBand = when {
    minuteOfDay in MORNING_STARTS_AT_MINUTE until AFTERNOON_STARTS_AT_MINUTE -> TimeOfDayBand.Morning
    minuteOfDay in AFTERNOON_STARTS_AT_MINUTE until EVENING_STARTS_AT_MINUTE -> TimeOfDayBand.Afternoon
    minuteOfDay in EVENING_STARTS_AT_MINUTE until NIGHT_STARTS_AT_MINUTE -> TimeOfDayBand.Evening
    else -> TimeOfDayBand.Night
}

/** The weekday of [epochDay]; day 0, 1970-01-01, was a Thursday. */
public fun weekdayOf(epochDay: Long): Weekday = Weekday.entries[(epochDay + THURSDAY_INDEX).mod(DAYS_PER_WEEK).toInt()]

/**
 * The mean of the metric on each weekday from [fromDay] to [toDay], both included, one entry for each of the seven
 * weekdays in order. Several samples on one day are averaged into that day's value first, then a weekday's value is the
 * mean of its days' values. A weekday with no day in the range is a gap.
 *
 * Fails with [AppError.Invalid] when [toDay] is before [fromDay] or a value in the range is not finite.
 */
public fun weekdayPattern(samples: List<PatternSample>, fromDay: Long, toDay: Long): Outcome<List<WeekdayValue>> {
    val inRange = samples.filter { it.epochDay in fromDay..toDay }
    return if (toDay < fromDay || inRange.any { !it.value.isFinite() }) {
        Outcome.Failure(AppError.Invalid)
    } else {
        val dayValues = inRange.groupBy { it.epochDay }.mapValues { (_, day) -> day.map { it.value }.average() }
        Outcome.Success(
            Weekday.entries.map { weekday ->
                WeekdayValue(weekday, patternValue(dayValues.filterKeys { weekdayOf(it) == weekday }.values))
            },
        )
    }
}

/**
 * The mean of the metric in each time-of-day band from [fromDay] to [toDay], both included (a sample is in the range
 * by its own local day), one entry for each band in order. Within a band, several samples on one day are averaged into
 * that day's value first, then a band's value is the mean of its days' values; a day counts for every band it has a
 * sample in. A night belongs to the day it began on (owner, 2026-12-07: "Same night"): a sample before
 * [MORNING_STARTS_AT_MINUTE] counts for the previous day's night, so one night is one day. A band with no sample in
 * the range is a gap.
 *
 * Fails with [AppError.Invalid] when [toDay] is before [fromDay], or a value in the range is not finite, or a minute of
 * the day in the range is outside 0 to 1439.
 */
public fun timeOfDayPattern(samples: List<PatternSample>, fromDay: Long, toDay: Long): Outcome<List<BandValue>> {
    val inRange = samples.filter { it.epochDay in fromDay..toDay }
    return if (toDay < fromDay || inRange.any { !it.value.isFinite() || it.minuteOfDay !in 0 until MINUTES_PER_DAY }) {
        Outcome.Failure(AppError.Invalid)
    } else {
        Outcome.Success(
            TimeOfDayBand.entries.map { band ->
                val dayValues = inRange
                    .filter { bandOf(it.minuteOfDay) == band }
                    .groupBy { bandDayOf(it) }
                    .map { (_, day) -> day.map { it.value }.average() }
                BandValue(band, patternValue(dayValues))
            },
        )
    }
}

/** The day a sample counts for in its band: the previous day for the part of the night after midnight. */
private fun bandDayOf(sample: PatternSample): Long =
    if (sample.minuteOfDay < MORNING_STARTS_AT_MINUTE) sample.epochDay - 1 else sample.epochDay

private fun patternValue(dayValues: Collection<Double>): PatternValue =
    PatternValue(mean = if (dayValues.isEmpty()) null else dayValues.average(), days = dayValues.size)

/**
 * A flare episode as the statistics read it: the local days it starts and ends on, and a null [endDay] while it is
 * ongoing.
 */
public data class FlareSpan(public val startDay: Long, public val endDay: Long?) {
    internal fun isValid(todayEpochDay: Long): Boolean =
        if (endDay == null) startDay <= todayEpochDay else startDay <= endDay
}

/**
 * The flares over a range.
 *
 * @property count the flares that overlap the range; one that started before it or is still going counts once.
 * @property meanDurationDays the mean duration, in days, of those flares, or null when there are none.
 * @property longestDurationDays the longest duration, in days, or null when there are none.
 */
public data class FlareFrequency(
    public val count: Int,
    public val meanDurationDays: Double?,
    public val longestDurationDays: Long?,
)

/**
 * The flare frequency and durations for the range from [fromDay] to [toDay], both included. A flare overlaps the range
 * when it starts on or before [toDay] and has not ended before [fromDay]. Durations are the whole flare's, not cut to
 * the range, both end days counted ([episodeDurationDays]); an ongoing flare is counted to [todayEpochDay]. A rate per
 * month is left to the screen.
 *
 * Fails with [AppError.Invalid] when [toDay] is before [fromDay], a flare ends before it starts, or an ongoing flare
 * starts after [todayEpochDay].
 */
public fun flareFrequency(
    flares: List<FlareSpan>,
    fromDay: Long,
    toDay: Long,
    todayEpochDay: Long,
): Outcome<FlareFrequency> = if (toDay < fromDay || flares.any { !it.isValid(todayEpochDay) }) {
    Outcome.Failure(AppError.Invalid)
} else {
    val overlapping = flares.filter { it.startDay <= toDay && (it.endDay == null || it.endDay >= fromDay) }
    val durations = overlapping.map { episodeDurationDays(it.startDay, it.endDay, todayEpochDay) }
    Outcome.Success(
        FlareFrequency(
            count = overlapping.size,
            meanDurationDays = if (durations.isEmpty()) null else durations.average(),
            longestDurationDays = durations.maxOrNull(),
        ),
    )
}

/**
 * How many days of a range have a value (SPEC D1's data-completeness meter, shown neutrally as "N of M days").
 *
 * @property daysWithEntries the distinct days in the range with at least one entry.
 * @property daysInRange the length of the range in days, both end days counted.
 */
public data class DataCompleteness(public val daysWithEntries: Int, public val daysInRange: Long)

/**
 * The completeness of the range from [fromDay] to [toDay], both included, over the local days of the entries. Days
 * outside the range are ignored, and a day with several entries counts once.
 *
 * Fails with [AppError.Invalid] when [toDay] is before [fromDay].
 */
public fun dataCompleteness(entryDays: List<Long>, fromDay: Long, toDay: Long): Outcome<DataCompleteness> =
    if (toDay < fromDay) {
        Outcome.Failure(AppError.Invalid)
    } else {
        Outcome.Success(
            DataCompleteness(
                daysWithEntries = entryDays.filter { it in fromDay..toDay }.distinct().size,
                daysInRange = toDay - fromDay + 1,
            ),
        )
    }

private const val DAYS_PER_WEEK: Long = 7

// Day 0 of the epoch, 1970-01-01, was a Thursday: Monday is 0, so Thursday is 3.
private const val THURSDAY_INDEX: Long = 3
