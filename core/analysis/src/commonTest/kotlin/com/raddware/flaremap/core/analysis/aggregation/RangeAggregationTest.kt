package com.raddware.flaremap.core.analysis.aggregation

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

/**
 * Table tests of range aggregation (SPEC C4, P1 plan A4) over synthetic series. Epoch day 19723 is Monday 2024-01-01;
 * 2024 is a leap year, so February has 29 days.
 */
class RangeAggregationTest {
    private val monday = 19_723L
    private val jan1 = monday
    private val feb1 = monday + 31
    private val mar1 = feb1 + 29
    private val jan2025 = monday + 366

    private fun success(outcome: Outcome<AggregatedRange>): AggregatedRange {
        val result = outcome as? Outcome.Success
        assertNotNull(result, "expected success but got $outcome")
        return result.value
    }

    private fun bucket(start: Long, end: Long, value: Double?, days: Int, partial: Boolean = false) =
        AggregateBucket(startDay = start, endDay = end, value = value, daysWithData = days, isPartial = partial)

    @Test
    fun theGranularityFollowsTheRangeLengthWithBothEndDaysCounted() {
        val lengths = listOf(1L, 90L, 91L, 365L, 366L)
        assertEquals(
            listOf(
                RangeGranularity.Daily,
                RangeGranularity.Daily,
                RangeGranularity.Weekly,
                RangeGranularity.Weekly,
                RangeGranularity.Monthly,
            ),
            lengths.map { granularityFor(it) },
        )
        assertEquals(listOf(90L, 365L), listOf(AGGREGATE_WEEKLY_BEYOND_DAYS, AGGREGATE_MONTHLY_BEYOND_DAYS))
    }

    @Test
    fun aRangeOf90DaysIsDailyAndOf91IsWeekly() {
        val daily = success(aggregateRange(emptyList(), jan1, jan1 + 89, WeekStart.Monday))
        val weekly = success(aggregateRange(emptyList(), jan1, jan1 + 90, WeekStart.Monday))
        assertEquals(RangeGranularity.Daily, daily.granularity)
        assertEquals(90, daily.buckets.size)
        assertEquals(RangeGranularity.Weekly, weekly.granularity)
    }

    @Test
    fun dailyBucketsAverageSeveralSamplesOfADayAndKeepGapsAsGaps() {
        val samples = listOf(
            DayValue(jan1, 2.0),
            DayValue(jan1, 4.0),
            DayValue(jan1 + 2, 6.0),
            DayValue(jan1 - 1, 9.0),
            DayValue(jan1 + 5, 9.0),
        )
        val result = success(aggregateRange(samples, jan1, jan1 + 3, WeekStart.Monday))
        assertEquals(
            listOf(
                bucket(jan1, jan1, 3.0, 1),
                bucket(jan1 + 1, jan1 + 1, null, 0),
                bucket(jan1 + 2, jan1 + 2, 6.0, 1),
                bucket(jan1 + 3, jan1 + 3, null, 0),
            ),
            result.buckets,
        )
    }

    @Test
    fun aWeeklyBucketIsTheMeanOfItsDaysValuesNotOfItsSamples() {
        // Day 1 has samples 2 and 4 (day value 3); day 2 has 6. Mean of days 4.5; mean of samples would be 4.0.
        val samples = listOf(DayValue(jan1, 2.0), DayValue(jan1, 4.0), DayValue(jan1 + 1, 6.0))
        val result = success(aggregateRange(samples, jan1, jan1 + 99, WeekStart.Monday))
        assertEquals(RangeGranularity.Weekly, result.granularity)
        assertEquals(bucket(jan1, jan1 + 6, 4.5, 2), result.buckets.first())
    }

    @Test
    fun weeklyBucketsStartOnTheLocalesFirstDayAndEdgeBucketsArePartial() {
        val from = monday + 2
        val monthly = success(aggregateRange(emptyList(), from, from + 99, WeekStart.Monday))
        val sunday = success(aggregateRange(emptyList(), from, from + 99, WeekStart.Sunday))
        assertEquals(bucket(monday, monday + 6, null, 0, partial = true), monthly.buckets.first())
        assertEquals(monday + 7 * 14, monthly.buckets.last().startDay)
        assertEquals(true, monthly.buckets.last().isPartial)
        assertEquals(bucket(monday - 1, monday + 5, null, 0, partial = true), sunday.buckets.first())
        assertEquals(listOf(monday - 1, monday + 6), sunday.buckets.take(2).map { it.startDay })
    }

    @Test
    fun aRangeThatEndsOnTheLastDayOfAWeekHasNoPartialLastBucket() {
        val result = success(aggregateRange(emptyList(), monday, monday + 7 * 14 + 6, WeekStart.Monday))
        assertEquals(15, result.buckets.size)
        assertEquals(listOf(false), result.buckets.map { it.isPartial }.distinct())
    }

    @Test
    fun anEmptyWeekInTheMiddleIsAGapBucket() {
        val samples = listOf(DayValue(jan1, 2.0), DayValue(jan1 + 14, 8.0))
        val result = success(aggregateRange(samples, jan1, jan1 + 99, WeekStart.Monday))
        assertEquals(listOf(2.0, null, 8.0), result.buckets.take(3).map { it.value })
    }

    @Test
    fun monthlyBucketsFollowTheCalendarIncludingALeapFebruary() {
        val from = jan1 + 14
        val result = success(aggregateRange(emptyList(), from, from + 399, WeekStart.Monday))
        assertEquals(RangeGranularity.Monthly, result.granularity)
        assertEquals(
            listOf(
                bucket(jan1, feb1 - 1, null, 0, true),
                bucket(feb1, mar1 - 1, null, 0),
                bucket(mar1, mar1 + 30, null, 0),
            ),
            result.buckets.take(3),
        )
        val december = result.buckets.first { it.endDay == jan2025 - 1 }
        assertEquals(jan2025, result.buckets[result.buckets.indexOf(december) + 1].startDay)
        assertEquals(true, result.buckets.last().isPartial)
        assertEquals(jan2025 + 58, result.buckets.last().endDay, "the last bucket ends on 2025-02-28")
    }

    @Test
    fun monthlyBucketsBeforeTheEpochFollowTheCalendarToo() {
        // 1969-06-01 is epoch day -214; June has 30 days and July 31; 1970-01-01 is day 0.
        val from = -214L + 14
        val result = success(aggregateRange(emptyList(), from, from + 399, WeekStart.Monday))
        assertEquals(RangeGranularity.Monthly, result.granularity)
        assertEquals(
            listOf(bucket(-214, -185, null, 0, true), bucket(-184, -154, null, 0)),
            result.buckets.take(2),
        )
        assertEquals(-153L, result.buckets[2].startDay)
        val january1970 = result.buckets.first { it.startDay == 0L }
        assertEquals(-1L, result.buckets[result.buckets.indexOf(january1970) - 1].endDay)
        assertEquals(30L, january1970.endDay)
    }

    @Test
    fun aMonthlyBucketAveragesTheDaysInsideTheRangeOnly() {
        val samples = listOf(DayValue(jan1 + 14, 2.0), DayValue(jan1 + 20, 4.0), DayValue(jan1 + 3, 100.0))
        val result = success(aggregateRange(samples, jan1 + 14, jan1 + 14 + 399, WeekStart.Monday))
        assertEquals(bucket(jan1, feb1 - 1, 3.0, 2, partial = true), result.buckets.first())
    }

    @Test
    fun badInputIsInvalid() {
        val invalid = Outcome.Failure(AppError.Invalid)
        assertEquals(
            listOf(invalid, invalid),
            listOf(
                aggregateRange(emptyList(), jan1 + 1, jan1, WeekStart.Monday),
                aggregateRange(listOf(DayValue(jan1, Double.NaN)), jan1, jan1 + 3, WeekStart.Monday),
            ),
        )
    }

    @Test
    fun aValueThatIsNotFiniteOutsideTheRangeIsIgnored() {
        val result = success(aggregateRange(listOf(DayValue(jan1 - 5, Double.NaN)), jan1, jan1 + 3, WeekStart.Monday))
        assertEquals(4, result.buckets.size)
    }
}
