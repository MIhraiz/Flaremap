package com.raddware.flaremap.core.analysis.baseline

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Table tests of the rolling baseline (SPEC D8, P1 plan A1) over synthetic series. The policy values are test values,
 * not the product's: the gate is an owner decision (plan Q14), and the product's window is SPEC D8's 28 days.
 */
class RollingBaselineTest {
    private class Case(
        val name: String,
        val samples: List<BaselineSample>,
        val asOfEpochDay: Long,
        val policy: BaselinePolicy,
        val expected: Outcome<Baseline>,
    )

    private val asOf = 20_000L
    private val week = BaselinePolicy(windowDays = 7, minDaysWithEntries = 3)

    private fun sample(daysBefore: Long, value: Double) = BaselineSample(epochDay = asOf - daysBefore, value = value)

    private fun established(median: Double, days: Int): Outcome<Baseline> =
        Outcome.Success(Baseline.Established(median = median, daysWithEntries = days))

    private fun notEnough(days: Int, needed: Int): Outcome<Baseline> =
        Outcome.Success(Baseline.NotEnoughData(daysWithEntries = days, daysNeeded = needed))

    private val cases = listOf(
        Case(
            name = "an odd number of values gives the middle one",
            samples = listOf(sample(0, 5.0), sample(1, 1.0), sample(2, 3.0)),
            asOfEpochDay = asOf,
            policy = week,
            expected = established(median = 3.0, days = 3),
        ),
        Case(
            name = "an even number of values gives the mean of the two middle ones",
            samples = listOf(sample(0, 4.0), sample(1, 1.0), sample(2, 3.0), sample(3, 8.0)),
            asOfEpochDay = asOf,
            policy = week,
            expected = established(median = 3.5, days = 4),
        ),
        Case(
            name = "the order of the input does not matter",
            samples = listOf(sample(3, 8.0), sample(0, 4.0), sample(2, 3.0), sample(1, 1.0)),
            asOfEpochDay = asOf,
            policy = week,
            expected = established(median = 3.5, days = 4),
        ),
        Case(
            name = "the window includes the as-of day and the first day of the window",
            samples = listOf(sample(0, 2.0), sample(3, 2.0), sample(6, 2.0)),
            asOfEpochDay = asOf,
            policy = week,
            expected = established(median = 2.0, days = 3),
        ),
        Case(
            name = "a value the day before the window is left out",
            samples = listOf(sample(0, 2.0), sample(1, 2.0), sample(2, 2.0), sample(7, 9.0)),
            asOfEpochDay = asOf,
            policy = week,
            expected = established(median = 2.0, days = 3),
        ),
        Case(
            name = "a value after the as-of day is left out",
            samples = listOf(sample(0, 2.0), sample(1, 2.0), sample(2, 2.0), sample(-1, 9.0)),
            asOfEpochDay = asOf,
            policy = week,
            expected = established(median = 2.0, days = 3),
        ),
        Case(
            name = "the window moves with the as-of day",
            samples = listOf(sample(0, 9.0), sample(2, 1.0), sample(3, 1.0), sample(4, 1.0), sample(9, 9.0)),
            asOfEpochDay = asOf - 2,
            policy = BaselinePolicy(windowDays = 3, minDaysWithEntries = 3),
            expected = established(median = 1.0, days = 3),
        ),
        Case(
            name = "every value of a day with several entries counts in the median, the day counts once for the gate",
            samples = listOf(sample(0, 1.0), sample(0, 1.0), sample(0, 1.0), sample(1, 7.0), sample(2, 8.0)),
            asOfEpochDay = asOf,
            policy = week,
            expected = established(median = 1.0, days = 3),
        ),
        Case(
            name = "several entries on too few days are not enough data",
            samples = listOf(sample(0, 1.0), sample(0, 2.0), sample(1, 3.0), sample(1, 4.0)),
            asOfEpochDay = asOf,
            policy = week,
            expected = notEnough(days = 2, needed = 3),
        ),
        Case(
            name = "days with entries exactly at the gate give a baseline",
            samples = listOf(sample(0, 6.0), sample(3, 2.0), sample(6, 4.0)),
            asOfEpochDay = asOf,
            policy = week,
            expected = established(median = 4.0, days = 3),
        ),
        Case(
            name = "gaps between entries do not matter once the gate is met",
            samples = listOf(sample(0, 6.0), sample(13, 2.0), sample(27, 4.0)),
            asOfEpochDay = asOf,
            policy = BaselinePolicy(windowDays = 28, minDaysWithEntries = 3),
            expected = established(median = 4.0, days = 3),
        ),
        Case(
            name = "the default window is the 28 days of SPEC D8, ending on the as-of day",
            samples = listOf(sample(0, 1.0), sample(1, 1.0), sample(27, 1.0), sample(28, 9.0), sample(28, 9.0)),
            asOfEpochDay = asOf,
            policy = BaselinePolicy(minDaysWithEntries = 3),
            expected = established(median = 1.0, days = 3),
        ),
        Case(
            name = "one day short of the gate is not enough data, not a number",
            samples = listOf(sample(0, 6.0), sample(3, 2.0)),
            asOfEpochDay = asOf,
            policy = week,
            expected = notEnough(days = 2, needed = 3),
        ),
        Case(
            name = "values outside the window do not count toward the gate",
            samples = listOf(sample(0, 6.0), sample(1, 2.0), sample(7, 4.0), sample(30, 4.0)),
            asOfEpochDay = asOf,
            policy = week,
            expected = notEnough(days = 2, needed = 3),
        ),
        Case(
            name = "no entries at all is not enough data",
            samples = emptyList(),
            asOfEpochDay = asOf,
            policy = week,
            expected = notEnough(days = 0, needed = 3),
        ),
        Case(
            name = "a window of no days is invalid",
            samples = listOf(sample(0, 1.0)),
            asOfEpochDay = asOf,
            policy = BaselinePolicy(windowDays = 0, minDaysWithEntries = 1),
            expected = Outcome.Failure(AppError.Invalid),
        ),
        Case(
            name = "a gate of no days is invalid",
            samples = listOf(sample(0, 1.0)),
            asOfEpochDay = asOf,
            policy = BaselinePolicy(windowDays = 7, minDaysWithEntries = 0),
            expected = Outcome.Failure(AppError.Invalid),
        ),
        Case(
            name = "a gate longer than the window is invalid",
            samples = listOf(sample(0, 1.0)),
            asOfEpochDay = asOf,
            policy = BaselinePolicy(windowDays = 7, minDaysWithEntries = 8),
            expected = Outcome.Failure(AppError.Invalid),
        ),
        Case(
            name = "a value that is not a number is invalid",
            samples = listOf(sample(0, 1.0), sample(1, Double.NaN), sample(2, 1.0)),
            asOfEpochDay = asOf,
            policy = week,
            expected = Outcome.Failure(AppError.Invalid),
        ),
        Case(
            name = "an infinite value is invalid",
            samples = listOf(sample(0, 1.0), sample(1, Double.POSITIVE_INFINITY), sample(2, 1.0)),
            asOfEpochDay = asOf,
            policy = week,
            expected = Outcome.Failure(AppError.Invalid),
        ),
    )

    @Test
    fun everyCaseGivesItsExpectedBaseline() {
        val failures = cases.mapNotNull { case ->
            val actual = rollingBaseline(case.samples, case.asOfEpochDay, case.policy)
            if (actual == case.expected) null else "${case.name}: expected ${case.expected}, got $actual"
        }

        assertEquals(emptyList(), failures)
    }
}
