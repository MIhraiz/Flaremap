package com.raddware.flaremap.core.analysis.patterns

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

/** Tests of the pattern statistics (SPEC D1, P1 plan A5). Epoch day 19723 is Monday 2024-01-01. */
class PatternsTest {
    private val monday = 19_723L

    private fun at(day: Long, hour: Int, minute: Int = 0, value: Double) =
        PatternSample(epochDay = day, minuteOfDay = hour * 60 + minute, value = value)

    private fun <T> success(outcome: Outcome<T>): T {
        val result = outcome as? Outcome.Success
        assertNotNull(result, "expected success but got $outcome")
        return result.value
    }

    private val invalid = Outcome.Failure(AppError.Invalid)

    @Test
    fun theBandsFollowTheOwnersHoursAtEveryBoundary() {
        val minutes = listOf(0, 299, 300, 719, 720, 1019, 1020, 1319, 1320, 1439)
        assertEquals(
            listOf(
                TimeOfDayBand.Night,
                TimeOfDayBand.Night,
                TimeOfDayBand.Morning,
                TimeOfDayBand.Morning,
                TimeOfDayBand.Afternoon,
                TimeOfDayBand.Afternoon,
                TimeOfDayBand.Evening,
                TimeOfDayBand.Evening,
                TimeOfDayBand.Night,
                TimeOfDayBand.Night,
            ),
            minutes.map { bandOf(it) },
        )
    }

    @Test
    fun theWeekdayOfADayIsRightBeforeAndAfterTheEpoch() {
        assertEquals(
            listOf(Weekday.Monday, Weekday.Sunday, Weekday.Thursday, Weekday.Wednesday, Weekday.Monday),
            listOf(weekdayOf(monday), weekdayOf(monday + 6), weekdayOf(0), weekdayOf(-1), weekdayOf(-3)),
        )
    }

    @Test
    fun theWeekdayMeanAveragesADaysSamplesFirstAndCountsDays() {
        // Two Mondays: the first has samples 2 and 4 (day value 3), the second 7. Mean of days 5.0, not 13/3.
        val samples = listOf(
            at(monday, 8, value = 2.0),
            at(monday, 20, value = 4.0),
            at(monday + 7, 9, value = 7.0),
            at(monday + 1, 9, value = 1.0),
            at(monday + 14, 9, value = 99.0),
            at(monday + 13, 9, value = 3.0),
        )
        val result = success(weekdayPattern(samples, monday, monday + 13))
        assertEquals(7, result.size)
        assertEquals(WeekdayValue(Weekday.Monday, PatternValue(5.0, 2)), result[0])
        assertEquals(WeekdayValue(Weekday.Tuesday, PatternValue(1.0, 1)), result[1])
        assertEquals(WeekdayValue(Weekday.Wednesday, PatternValue(null, 0)), result[2])
        assertEquals(WeekdayValue(Weekday.Sunday, PatternValue(3.0, 1)), result[6], "a sample on the last day counts")
    }

    @Test
    fun theTimeOfDayMeanAveragesEachDaysSamplesWithinTheBandAndCountsDays() {
        val samples = listOf(
            at(monday, 6, value = 2.0),
            at(monday, 10, value = 4.0),
            at(monday + 1, 7, value = 8.0),
            at(monday, 23, value = 6.0),
            at(monday + 1, 3, value = 2.0),
            at(monday, 18, value = 5.0),
        )
        val result = success(timeOfDayPattern(samples, monday, monday + 1))
        assertEquals(TimeOfDayBand.entries, result.map { it.band })
        assertEquals(PatternValue(5.5, 2), result[0].value) // morning: day 1 mean 3, day 2 mean 8
        assertEquals(PatternValue(null, 0), result[1].value) // afternoon: gap
        assertEquals(PatternValue(5.0, 1), result[2].value) // evening
        assertEquals(PatternValue(4.0, 1), result[3].value) // night: 23:00 and 03:00 next day are one night
    }

    @Test
    fun aNightCountsForTheDayItBeganOnAcrossMidnight() {
        // Nights of days 0 and 1: 23:00 on day 0 and 03:00 on day 1 are one night (mean 4); 23:00 on day 1 is another.
        // The 02:00 sample on the first day of the range belongs to the night of the day before the range.
        val samples = listOf(
            at(monday, 2, value = 10.0),
            at(monday, 23, value = 6.0),
            at(monday + 1, 3, value = 2.0),
            at(monday + 1, 23, value = 8.0),
            at(monday + 2, 4, minute = 59, value = 4.0),
        )
        val night = success(timeOfDayPattern(samples, monday, monday + 2)).first { it.band == TimeOfDayBand.Night }
        // Nights: day-1 -> 10; day 0 -> mean(6, 2) = 4; day 1 -> mean(8, 4) = 6. Three nights, mean 20 / 3.
        assertEquals(PatternValue((10.0 + 4.0 + 6.0) / 3, 3), night.value)
    }

    @Test
    fun badPatternInputIsInvalid() {
        val nan = listOf(at(monday, 8, value = Double.NaN))
        val badMinute = listOf(at(monday, 24, value = 1.0))
        assertEquals(
            listOf(invalid, invalid, invalid, invalid),
            listOf(
                weekdayPattern(emptyList(), monday + 1, monday),
                weekdayPattern(nan, monday, monday),
                timeOfDayPattern(badMinute, monday, monday),
                timeOfDayPattern(nan, monday, monday),
            ),
        )
        assertEquals(
            invalid,
            timeOfDayPattern(listOf(PatternSample(monday, -1, 1.0)), monday, monday),
        )
    }

    @Test
    fun aBadValueOutsideTheRangeIsIgnored() {
        val outside = listOf(at(monday - 5, 24, value = Double.NaN))
        assertEquals(7, success(weekdayPattern(outside, monday, monday)).size)
        assertEquals(4, success(timeOfDayPattern(outside, monday, monday)).size)
    }

    @Test
    fun aFlareThatOverlapsTheRangeCountsOnceWhateverItsEdges() {
        val flares = listOf(
            FlareSpan(startDay = 10, endDay = 12),
            FlareSpan(startDay = 28, endDay = 33),
            FlareSpan(startDay = 38, endDay = 50),
            FlareSpan(startDay = 29, endDay = 30),
            FlareSpan(startDay = 45, endDay = null),
            FlareSpan(startDay = 20, endDay = 29),
            FlareSpan(startDay = 41, endDay = 45),
            FlareSpan(startDay = 40, endDay = 42),
        )
        // Range 30..40: [28,33] overlaps; [38,50] overlaps; [29,30] ends on the first day; [20,29] ends the day
        // before; [10,12] is earlier; [40,42] starts on the last day; [45,null] and [41,45] start after.
        val result = success(flareFrequency(flares, fromDay = 30, toDay = 40, todayEpochDay = 100))
        assertEquals(4, result.count)
        assertEquals((6.0 + 13.0 + 2.0 + 3.0) / 4, result.meanDurationDays)
        assertEquals(13L, result.longestDurationDays)
    }

    @Test
    fun anOngoingFlareIsCountedToTodayAndAFlareStartedBeforeTheRangeCountsOnce() {
        val result = success(flareFrequency(listOf(FlareSpan(5, null)), fromDay = 30, toDay = 40, todayEpochDay = 60))
        assertEquals(FlareFrequency(1, 56.0, 56L), result, "counted to today, not to the end of the range")
    }

    @Test
    fun noFlaresInTheRangeIsZeroWithGapDurations() {
        assertEquals(FlareFrequency(0, null, null), success(flareFrequency(emptyList(), 0, 10, 20)))
        assertEquals(invalid, flareFrequency(emptyList(), 5, 4, 20))
    }

    @Test
    fun aFlareThatEndsBeforeItStartsOrAnOngoingOneStartingAfterTodayIsInvalid() {
        assertEquals(
            listOf(invalid, invalid, invalid),
            listOf(
                flareFrequency(listOf(FlareSpan(10, 9)), 0, 20, 30),
                flareFrequency(listOf(FlareSpan(31, null)), 0, 40, 30),
                flareFrequency(listOf(FlareSpan(12, 14), FlareSpan(10, 9)), 0, 20, 30),
            ),
        )
        assertEquals(FlareFrequency(1, 1.0, 1L), success(flareFrequency(listOf(FlareSpan(30, null)), 0, 40, 30)))
    }

    @Test
    fun completenessCountsDistinctDaysInsideTheRange() {
        val days = listOf(monday, monday, monday + 2, monday + 40, monday - 1)
        assertEquals(DataCompleteness(2, 30), success(dataCompleteness(days, monday, monday + 29)))
        assertEquals(DataCompleteness(0, 1), success(dataCompleteness(emptyList(), monday, monday)))
        assertEquals(invalid, dataCompleteness(days, monday + 1, monday))
    }
}
