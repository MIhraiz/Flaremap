package com.raddware.flaremap.core.analysis.aggregation

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome

/** The longest range, in days, drawn one value per day: 90 (SPEC C4, owner 2026-11-30, design review 13-b10). */
public const val AGGREGATE_WEEKLY_BEYOND_DAYS: Long = 90

/** The longest range, in days, that is drawn by week: 365; longer ranges are drawn by month (SPEC C4, 13-b10). */
public const val AGGREGATE_MONTHLY_BEYOND_DAYS: Long = 365

/** The span one bucket covers. */
public enum class RangeGranularity { Daily, Weekly, Monthly }

/** The first day of the week, which follows the locale (SPEC C4); the caller passes it. */
public enum class WeekStart { Monday, Tuesday, Wednesday, Thursday, Friday, Saturday, Sunday }

/**
 * One logged value of one metric, on the local day the record stores ([epochDay], days since the epoch; P1 plan,
 * decision 7). The caller reduces entries as for A1 and A3; several samples on one day are averaged into that day's
 * value first.
 */
public data class DayValue(public val epochDay: Long, public val value: Double)

/**
 * One bucket of a range.
 *
 * @property startDay the first day of the bucket's span, which can lie before the range.
 * @property endDay the last day of the bucket's span, which can lie after the range.
 * @property value the mean of the day values of the days in the bucket that are inside the range, or null when none
 *   has a value: the bucket is a gap, not a zero (H3).
 * @property daysWithData how many days inside the range have a value.
 * @property isPartial whether the span reaches outside the range, so the bucket covers fewer days than a whole one.
 */
public data class AggregateBucket(
    public val startDay: Long,
    public val endDay: Long,
    public val value: Double?,
    public val daysWithData: Int,
    public val isPartial: Boolean,
)

/** The buckets of a range, in time order, one for every span the range touches, empty ones included. */
public data class AggregatedRange(public val granularity: RangeGranularity, public val buckets: List<AggregateBucket>)

/**
 * The granularity for a range of [rangeDays] days, both end days counted: [AGGREGATE_WEEKLY_BEYOND_DAYS] or fewer is
 * daily, up to [AGGREGATE_MONTHLY_BEYOND_DAYS] is weekly, and more is monthly.
 */
public fun granularityFor(rangeDays: Long): RangeGranularity = when {
    rangeDays <= AGGREGATE_WEEKLY_BEYOND_DAYS -> RangeGranularity.Daily
    rangeDays <= AGGREGATE_MONTHLY_BEYOND_DAYS -> RangeGranularity.Weekly
    else -> RangeGranularity.Monthly
}

/**
 * Buckets the values of [samples] from [fromDay] to [toDay], both included, by [granularityFor] the range's length.
 * The value of a bucket is the mean of its days' values (owner, 2026-12-07: "Average"). Samples outside the range are
 * ignored. A bucket with no value is returned as a gap with a null value.
 *
 * Fails with [AppError.Invalid] when [toDay] is before [fromDay] or a value in the range is not finite.
 */
public fun aggregateRange(
    samples: List<DayValue>,
    fromDay: Long,
    toDay: Long,
    weekStart: WeekStart,
): Outcome<AggregatedRange> {
    val inRange = samples.filter { it.epochDay in fromDay..toDay }
    return if (toDay < fromDay || inRange.any { !it.value.isFinite() }) {
        Outcome.Failure(AppError.Invalid)
    } else {
        val granularity = granularityFor(toDay - fromDay + 1)
        val dayValues = inRange.groupBy { it.epochDay }.mapValues { (_, day) -> day.map { it.value }.average() }
        val buckets = mutableListOf<AggregateBucket>()
        var bucketStart = spanOf(fromDay, granularity, weekStart).first
        while (bucketStart <= toDay) {
            val (start, end) = spanOf(bucketStart, granularity, weekStart)
            val values = (start..end).mapNotNull { dayValues[it] }
            buckets += AggregateBucket(
                startDay = start,
                endDay = end,
                value = if (values.isEmpty()) null else values.average(),
                daysWithData = values.size,
                isPartial = start < fromDay || end > toDay,
            )
            bucketStart = end + 1
        }
        Outcome.Success(AggregatedRange(granularity, buckets))
    }
}

/** The first and last day of the bucket that holds [day]. */
private fun spanOf(day: Long, granularity: RangeGranularity, weekStart: WeekStart): Pair<Long, Long> =
    when (granularity) {
        RangeGranularity.Daily -> day to day

        RangeGranularity.Weekly -> {
            // Day 0 of the epoch, 1970-01-01, was a Thursday: Monday is 0, so Thursday is 3.
            val daysIntoWeek = (day + THURSDAY_INDEX - weekStart.ordinal).mod(DAYS_PER_WEEK)
            (day - daysIntoWeek) to (day - daysIntoWeek + DAYS_PER_WEEK - 1)
        }

        RangeGranularity.Monthly -> {
            val current = yearAndMonth(day)
            daysFromCivil(current.year, current.month, 1) to
                daysFromCivil(nextMonth(current.year, current.month), 1) - 1
        }
    }

private const val DAYS_PER_WEEK: Long = 7
private const val THURSDAY_INDEX: Long = 3

// The calendar below is the proleptic Gregorian one, by days since 1970-01-01 (Howard Hinnant's civil-date algorithms).
private const val DAYS_FROM_0000_TO_EPOCH: Long = 719_468
private const val DAYS_PER_ERA: Long = 146_097
private const val YEARS_PER_ERA: Long = 400
private const val DECEMBER: Long = 12
private const val MONTH_STEP_FACTOR: Long = 5
private const val DAYS_PER_FIVE_MONTHS: Long = 153

private class YearAndMonth(val year: Long, val month: Long)

private fun yearAndMonth(epochDay: Long): YearAndMonth {
    val shifted = epochDay + DAYS_FROM_0000_TO_EPOCH
    val era = shifted.floorDiv(DAYS_PER_ERA)
    val dayOfEra = shifted - era * DAYS_PER_ERA
    val yearOfEra = (dayOfEra - dayOfEra / 1460 + dayOfEra / 36_524 - dayOfEra / 146_096) / 365
    val dayOfYear = dayOfEra - (365 * yearOfEra + yearOfEra / 4 - yearOfEra / 100)
    val monthFromMarch = (MONTH_STEP_FACTOR * dayOfYear + 2) / DAYS_PER_FIVE_MONTHS
    val month = if (monthFromMarch < 10) monthFromMarch + 3 else monthFromMarch - 9
    val year = yearOfEra + era * YEARS_PER_ERA + if (month <= 2) 1 else 0
    return YearAndMonth(year, month)
}

private fun nextMonth(year: Long, month: Long): YearAndMonth =
    if (month == DECEMBER) YearAndMonth(year + 1, 1) else YearAndMonth(year, month + 1)

private fun daysFromCivil(year: Long, month: Long, day: Long): Long {
    val adjustedYear = if (month <= 2) year - 1 else year
    val era = adjustedYear.floorDiv(YEARS_PER_ERA)
    val yearOfEra = adjustedYear - era * YEARS_PER_ERA
    val dayOfYear = (DAYS_PER_FIVE_MONTHS * (if (month > 2) month - 3 else month + 9) + 2) / 5 + day - 1
    val dayOfEra = yearOfEra * 365 + yearOfEra / 4 - yearOfEra / 100 + dayOfYear
    return era * DAYS_PER_ERA + dayOfEra - DAYS_FROM_0000_TO_EPOCH
}

private fun daysFromCivil(next: YearAndMonth, day: Long): Long = daysFromCivil(next.year, next.month, day)
