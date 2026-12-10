package com.raddware.flaremap.core.analysis.episode

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/**
 * Table tests of flare-episode detection (SPEC D3, B6 notes 11-b1 and 11-b7; P1 plan A2) over synthetic series. The
 * threshold is a test value (plan Q14); band entries are compared by their midpoint (owner decision).
 */
class EpisodeDetectionTest {
    private class Case(
        val name: String,
        val history: EpisodeHistory,
        val policy: DetectionPolicy,
        val expected: Outcome<List<DetectedEpisode>>,
    )

    private val firstDay = 20_000L
    private val origin = Instant.fromEpochSeconds(firstDay * SECONDS_PER_DAY)

    /** Threshold 6; a single calm day ends an episode, the shortest the setting allows, so cases read as entry runs. */
    private val atSix = DetectionPolicy(threshold = 6.0, calmDaysToEnd = 1)

    /** The same with the owner's default of three calm days. */
    private val withDefaultCalmDays = atSix.copy(calmDaysToEnd = DEFAULT_CALM_DAYS_TO_END)

    /** An exact entry at noon UTC of day [day] after [firstDay], [hour] hours later than noon. */
    private fun exact(day: Long, value: Double, hour: Int = 0) = reading(day, value, value, hour)

    private fun band(day: Long, low: Double, high: Double) = reading(day, low, high, hour = 0)

    private fun reading(day: Long, low: Double, high: Double, hour: Int) = SeverityReading(
        at = origin + (day * HOURS_PER_DAY + NOON + hour).hours,
        epochDay = firstDay + day,
        low = low,
        high = high,
    )

    private fun history(
        vararg readings: SeverityReading,
        exclusions: List<DayRange> = emptyList(),
        pinned: List<PinnedEpisode> = emptyList(),
    ) = EpisodeHistory(readings.toList(), exclusions, pinned)

    private fun days(from: Long, to: Long) = DayRange(firstDay + from, firstDay + to)

    private fun episode(start: Long, end: Long?, peak: SeverityReading, count: Int) = DetectedEpisode(
        startDay = firstDay + start,
        endDay = end?.let { firstDay + it },
        peak = peak,
        entryCount = count,
    )

    private fun found(vararg episodes: DetectedEpisode): Outcome<List<DetectedEpisode>> =
        Outcome.Success(episodes.toList())

    private val invalid: Outcome<List<DetectedEpisode>> = Outcome.Failure(AppError.Invalid)
    private val invalidPeak: Outcome<SeverityReading?> = Outcome.Failure(AppError.Invalid)

    private val cases = listOf(
        Case(
            name = "entries above the threshold make an episode that one calm day ends",
            history = history(exact(0, 3.0), exact(1, 7.0), exact(2, 9.0), exact(3, 2.0)),
            policy = atSix,
            expected = found(episode(start = 1, end = 2, peak = exact(2, 9.0), count = 2)),
        ),
        Case(
            name = "the owner's example: 8, 8, one calmer 5, then 8, 8 is one flare",
            history = history(exact(0, 8.0), exact(1, 8.0), exact(2, 5.0), exact(3, 8.0), exact(4, 8.0)),
            policy = withDefaultCalmDays,
            expected = found(episode(start = 0, end = null, peak = exact(0, 8.0), count = 4)),
        ),
        Case(
            name = "three calm days after the last entry above the threshold end the flare on that entry's day",
            history = history(
                exact(0, 8.0),
                exact(1, 8.0),
                exact(2, 5.0),
                exact(3, 8.0),
                exact(4, 8.0),
                *(5L..7L).map { exact(it, 2.0) }.toTypedArray(),
            ),
            policy = withDefaultCalmDays,
            expected = found(episode(start = 0, end = 4, peak = exact(0, 8.0), count = 4)),
        ),
        Case(
            name = "two calm days are not enough with the default of three, so the flare is ongoing",
            history = history(exact(0, 8.0), exact(1, 8.0), *(2L..3L).map { exact(it, 2.0) }.toTypedArray()),
            policy = withDefaultCalmDays,
            expected = found(episode(start = 0, end = null, peak = exact(0, 8.0), count = 2)),
        ),
        Case(
            name = "days without entries neither count as calm nor break the calm run",
            history = history(exact(0, 8.0), exact(1, 8.0), exact(2, 5.0), exact(6, 5.0), exact(7, 5.0), exact(8, 8.0)),
            policy = atSix.copy(calmDaysToEnd = 3),
            expected = found(
                episode(start = 0, end = 1, peak = exact(0, 8.0), count = 2),
                episode(start = 8, end = null, peak = exact(8, 8.0), count = 1),
            ),
        ),
        Case(
            name = "a gap does not complete the calm run: two calm days and a gap leave the flare going",
            history = history(exact(0, 8.0), exact(1, 8.0), exact(2, 5.0), exact(6, 5.0), exact(9, 8.0)),
            policy = atSix.copy(calmDaysToEnd = 3),
            expected = found(episode(start = 0, end = null, peak = exact(0, 8.0), count = 3)),
        ),
        Case(
            name = "a day with a calm entry and an entry above the threshold is not calm",
            history = history(
                exact(0, 8.0),
                exact(1, 8.0),
                exact(2, 5.0),
                exact(3, 5.0),
                exact(3, 8.0, hour = 3),
                exact(4, 5.0),
            ),
            policy = atSix.copy(calmDaysToEnd = 2),
            expected = found(episode(start = 0, end = null, peak = exact(0, 8.0), count = 3)),
        ),
        Case(
            name = "8, 5, 8, 5 is one flare, still ongoing before the calm days are over",
            history = history(exact(0, 8.0), exact(1, 5.0), exact(2, 8.0), exact(3, 5.0)),
            policy = withDefaultCalmDays,
            expected = found(episode(start = 0, end = null, peak = exact(0, 8.0), count = 2)),
        ),
        Case(
            name = "an entry above the threshold, a calmer one, then a run is one episode from the first entry",
            history = history(exact(0, 8.0), exact(1, 5.0), exact(2, 8.0), exact(3, 8.0)),
            policy = withDefaultCalmDays,
            expected = found(episode(start = 0, end = null, peak = exact(0, 8.0), count = 3)),
        ),
        Case(
            name = "an exclusion between a flare and later entries ends it at its last entry above the threshold",
            history = history(
                exact(0, 8.0),
                exact(1, 8.0),
                exact(2, 5.0),
                exact(3, 8.0),
                exact(4, 8.0),
                exclusions = listOf(days(2, 2)),
            ),
            policy = withDefaultCalmDays,
            expected = found(
                episode(start = 0, end = 1, peak = exact(0, 8.0), count = 2),
                episode(start = 3, end = null, peak = exact(3, 8.0), count = 2),
            ),
        ),
        Case(
            name = "a day that shows up twice after a time-zone change counts as one calm day",
            history = history(
                exact(3, 8.0),
                exact(5, 5.0),
                exact(4, 5.0).copy(at = exact(5, 5.0, hour = 1).at),
                exact(5, 5.0, hour = 2),
            ),
            policy = atSix.copy(calmDaysToEnd = 3),
            expected = found(episode(start = 3, end = null, peak = exact(3, 8.0), count = 1)),
        ),
        Case(
            name = "the highest calm days setting is valid",
            history = history(exact(0, 8.0), exact(1, 8.0)),
            policy = atSix.copy(calmDaysToEnd = MAX_CALM_DAYS_TO_END),
            expected = found(episode(start = 0, end = null, peak = exact(0, 8.0), count = 2)),
        ),
        Case(
            name = "calm days under the lowest bound are invalid",
            history = history(exact(0, 8.0)),
            policy = atSix.copy(calmDaysToEnd = MIN_CALM_DAYS_TO_END - 1),
            expected = invalid,
        ),
        Case(
            name = "calm days over the highest bound are invalid",
            history = history(exact(0, 8.0)),
            policy = atSix.copy(calmDaysToEnd = MAX_CALM_DAYS_TO_END + 1),
            expected = invalid,
        ),
        Case(
            name = "a single entry above the threshold starts a flare",
            history = history(exact(0, 8.0), exact(1, 2.0), exact(2, 8.0), exact(3, 2.0)),
            policy = atSix,
            expected = found(
                episode(start = 0, end = 0, peak = exact(0, 8.0), count = 1),
                episode(start = 2, end = 2, peak = exact(2, 8.0), count = 1),
            ),
        ),
        Case(
            name = "an entry at the threshold is not above it",
            history = history(exact(0, 6.0), exact(1, 6.0), exact(2, 7.0), exact(3, 2.0)),
            policy = atSix,
            expected = found(episode(start = 2, end = 2, peak = exact(2, 7.0), count = 1)),
        ),
        Case(
            name = "a calm day splits two runs into two episodes when one day suffices",
            history = history(exact(0, 7.0), exact(1, 8.0), exact(2, 3.0), exact(3, 9.0), exact(4, 7.0), exact(5, 1.0)),
            policy = atSix,
            expected = found(
                episode(start = 0, end = 1, peak = exact(1, 8.0), count = 2),
                episode(start = 3, end = 4, peak = exact(3, 9.0), count = 2),
            ),
        ),
        Case(
            name = "days without entries neither break nor end a run",
            history = history(exact(0, 7.0), exact(5, 8.0), exact(9, 7.0), exact(12, 2.0)),
            policy = atSix,
            expected = found(episode(start = 0, end = 9, peak = exact(5, 8.0), count = 3)),
        ),
        Case(
            name = "several entries on one day count as consecutive entries",
            history = history(exact(4, 7.0), exact(4, 8.0, hour = 3), exact(5, 1.0)),
            policy = atSix,
            expected = found(episode(start = 4, end = 4, peak = exact(4, 8.0, hour = 3), count = 2)),
        ),
        Case(
            name = "a run that reaches the latest entry is ongoing",
            history = history(exact(0, 2.0), exact(1, 7.0), exact(2, 8.0)),
            policy = atSix,
            expected = found(episode(start = 1, end = null, peak = exact(2, 8.0), count = 2)),
        ),
        Case(
            name = "entries are taken in time order, not input order",
            history = history(exact(3, 2.0), exact(1, 8.0), exact(0, 2.0), exact(2, 7.0)),
            policy = atSix,
            expected = found(episode(start = 1, end = 2, peak = exact(1, 8.0), count = 2)),
        ),
        Case(
            name = "the peak on a tie is the earliest entry",
            history = history(exact(0, 8.0), exact(1, 7.0), exact(2, 8.0), exact(3, 1.0)),
            policy = atSix,
            expected = found(episode(start = 0, end = 2, peak = exact(0, 8.0), count = 3)),
        ),
        Case(
            name = "an excluded day breaks a run, so no episode spans it",
            history = history(
                exact(0, 7.0),
                exact(1, 8.0),
                exact(2, 9.0),
                exact(3, 8.0),
                exact(4, 7.0),
                exclusions = listOf(days(2, 2)),
            ),
            policy = atSix,
            expected = found(
                episode(start = 0, end = 1, peak = exact(1, 8.0), count = 2),
                episode(start = 3, end = null, peak = exact(3, 8.0), count = 2),
            ),
        ),
        Case(
            name = "entries on excluded days are never marked again",
            history = history(
                exact(0, 7.0),
                exact(1, 8.0),
                exact(2, 9.0),
                exact(3, 1.0),
                exclusions = listOf(days(0, 2)),
            ),
            policy = atSix,
            expected = found(),
        ),
        Case(
            name = "excluded days without entries still break a run",
            history = history(
                exact(0, 7.0),
                exact(1, 8.0),
                exact(4, 9.0),
                exact(5, 8.0),
                exclusions = listOf(days(2, 3)),
            ),
            policy = atSix,
            expected = found(
                episode(start = 0, end = 1, peak = exact(1, 8.0), count = 2),
                episode(start = 4, end = null, peak = exact(4, 9.0), count = 2),
            ),
        ),
        Case(
            name = "single entries on each side of excluded days without entries are two flares",
            history = history(exact(1, 8.0), exact(4, 9.0), exact(5, 1.0), exclusions = listOf(days(2, 3))),
            policy = atSix,
            expected = found(
                episode(start = 1, end = 1, peak = exact(1, 8.0), count = 1),
                episode(start = 4, end = 4, peak = exact(4, 9.0), count = 1),
            ),
        ),
        Case(
            name = "a pinned episode's days without entries still break a run",
            history = history(
                exact(0, 7.0),
                exact(1, 8.0),
                exact(4, 9.0),
                exact(5, 8.0),
                exact(6, 1.0),
                pinned = listOf(PinnedEpisode(startDay = firstDay + 2, endDay = firstDay + 3)),
            ),
            policy = atSix,
            expected = found(
                episode(start = 0, end = 1, peak = exact(1, 8.0), count = 2),
                episode(start = 4, end = 5, peak = exact(4, 9.0), count = 2),
            ),
        ),
        Case(
            name = "a pinned episode's days are not detected and break the runs around them",
            history = history(
                exact(0, 7.0),
                exact(1, 8.0),
                exact(2, 9.0),
                exact(3, 9.0),
                exact(4, 8.0),
                exact(5, 7.0),
                exact(6, 1.0),
                pinned = listOf(PinnedEpisode(startDay = firstDay + 2, endDay = firstDay + 3)),
            ),
            policy = atSix,
            expected = found(
                episode(start = 0, end = 1, peak = exact(1, 8.0), count = 2),
                episode(start = 4, end = 5, peak = exact(4, 8.0), count = 2),
            ),
        ),
        Case(
            name = "a pinned episode without an end holds every later day",
            history = history(
                exact(0, 7.0),
                exact(1, 8.0),
                exact(2, 1.0),
                exact(3, 9.0),
                exact(4, 8.0),
                pinned = listOf(PinnedEpisode(startDay = firstDay + 3, endDay = null)),
            ),
            policy = atSix,
            expected = found(episode(start = 0, end = 1, peak = exact(1, 8.0), count = 2)),
        ),
        Case(
            name = "a pinned episode with an end after the last entry closes the run",
            history = history(
                exact(0, 7.0),
                exact(1, 8.0),
                pinned = listOf(PinnedEpisode(startDay = firstDay + 3, endDay = firstDay + 5)),
            ),
            policy = atSix,
            expected = found(episode(start = 0, end = 1, peak = exact(1, 8.0), count = 2)),
        ),
        Case(
            name = "a pinned episode without an end after the last entry closes the run",
            history = history(
                exact(0, 7.0),
                exact(1, 8.0),
                pinned = listOf(PinnedEpisode(startDay = firstDay + 3, endDay = null)),
            ),
            policy = atSix,
            expected = found(episode(start = 0, end = 1, peak = exact(1, 8.0), count = 2)),
        ),
        Case(
            name = "an exclusion after the last entry closes the run",
            history = history(exact(0, 7.0), exact(1, 8.0), exclusions = listOf(days(3, 4))),
            policy = atSix,
            expected = found(episode(start = 0, end = 1, peak = exact(1, 8.0), count = 2)),
        ),
        Case(
            name = "a pinned episode before the last entry leaves the run ongoing",
            history = history(
                exact(2, 7.0),
                exact(3, 8.0),
                pinned = listOf(PinnedEpisode(startDay = firstDay, endDay = firstDay + 1)),
            ),
            policy = atSix,
            expected = found(episode(start = 2, end = null, peak = exact(3, 8.0), count = 2)),
        ),
        Case(
            name = "a band entry is compared by its midpoint: 7 to 8 is 7.5, above a threshold of 7",
            history = history(band(0, 7.0, 8.0), band(1, 7.0, 8.0), exact(2, 1.0)),
            policy = atSix.copy(threshold = 7.0),
            expected = found(episode(start = 0, end = 1, peak = band(0, 7.0, 8.0), count = 2)),
        ),
        Case(
            name = "a band whose midpoint equals the threshold is not above it, though its high end is",
            history = history(band(0, 6.0, 8.0), band(1, 6.0, 8.0), exact(2, 1.0)),
            policy = atSix.copy(threshold = 7.0),
            expected = found(),
        ),
        Case(
            name = "the peak is ranked by the midpoint of a band entry",
            history = history(band(0, 7.0, 8.0), exact(1, 7.4), exact(2, 1.0)),
            policy = atSix,
            expected = found(episode(start = 0, end = 1, peak = band(0, 7.0, 8.0), count = 2)),
        ),
        Case(
            name = "a wide band ranks by its midpoint, not its high end",
            history = history(band(0, 2.0, 10.0), exact(1, 7.0), exact(2, 7.0), exact(3, 1.0)),
            policy = atSix,
            expected = found(episode(start = 1, end = 2, peak = exact(1, 7.0), count = 2)),
        ),
        Case(
            name = "a later entry on an earlier local day, after a time-zone change, keeps the start before the end",
            history = history(
                exact(5, 7.0),
                exact(4, 8.0).copy(at = exact(5, 8.0, hour = 2).at),
                exact(6, 1.0),
            ),
            policy = atSix,
            expected = found(
                episode(start = 4, end = 5, peak = exact(4, 8.0).copy(at = exact(5, 8.0, hour = 2).at), count = 2),
            ),
        ),
        Case(
            name = "no entries find no episode",
            history = history(),
            policy = atSix,
            expected = found(),
        ),
        Case(
            name = "a threshold that is not a number is invalid",
            history = history(exact(0, 7.0)),
            policy = atSix.copy(threshold = Double.NaN),
            expected = invalid,
        ),
        Case(
            name = "a value that is not finite is invalid",
            history = history(exact(0, 7.0), exact(1, Double.POSITIVE_INFINITY)),
            policy = atSix,
            expected = invalid,
        ),
        Case(
            name = "a band whose low end is above its high end is invalid",
            history = history(band(0, 8.0, 7.0)),
            policy = atSix,
            expected = invalid,
        ),
        Case(
            name = "an exclusion that ends before it starts is invalid",
            history = history(exact(0, 7.0), exclusions = listOf(days(3, 2))),
            policy = atSix,
            expected = invalid,
        ),
        Case(
            name = "a pinned episode that ends before it starts is invalid",
            history = history(exact(0, 7.0), pinned = listOf(PinnedEpisode(firstDay + 3, firstDay + 2))),
            policy = atSix,
            expected = invalid,
        ),
    )

    @Test
    fun everyCaseFindsItsExpectedEpisodes() {
        val failures = cases.mapNotNull { case ->
            val actual = detectEpisodes(case.history, case.policy)
            if (actual == case.expected) null else "${case.name}: expected ${case.expected}, got $actual"
        }

        assertEquals(emptyList(), failures)
    }

    @Test
    fun theCalmDaysDefaultAndBoundsAreTheOwners() {
        assertEquals(listOf(3, 1, 14), listOf(DEFAULT_CALM_DAYS_TO_END, MIN_CALM_DAYS_TO_END, MAX_CALM_DAYS_TO_END))
    }

    @Test
    fun thePeakOfAnyEpisodeIsItsHighestMidpointInItsDaysAndTheEarliestOnATie() {
        val readings = listOf(exact(0, 9.0), exact(1, 5.0), band(2, 7.0, 8.0), exact(3, 7.5), exact(4, 9.0))

        assertEquals(
            listOf(band(2, 7.0, 8.0), exact(4, 9.0), null).map { Outcome.Success(it) },
            listOf(
                episodePeak(readings, firstDay + 1, firstDay + 3),
                episodePeak(readings, firstDay + 1, null),
                episodePeak(readings, firstDay + 5, null),
            ),
        )
    }

    @Test
    fun thePeakOfReadingsThatAreNotValidIsInvalid() {
        val nan = exact(0, Double.NaN)
        val inverted = band(1, 8.0, 7.0)
        val infinite = exact(9, Double.POSITIVE_INFINITY)

        assertEquals(
            listOf(invalidPeak, invalidPeak, invalidPeak),
            listOf(
                episodePeak(listOf(nan, exact(1, 7.0)), firstDay, null),
                episodePeak(listOf(exact(0, 7.0), inverted), firstDay, null),
                episodePeak(listOf(exact(0, 7.0), infinite), firstDay, firstDay + 3),
            ),
        )
    }

    @Test
    fun theDurationCountsBothEndsAndAnOngoingEpisodeToToday() {
        assertEquals(
            listOf(1L, 3L, 6L, 1L),
            listOf(
                episodeDurationDays(firstDay, firstDay, todayEpochDay = firstDay + 9),
                episodeDurationDays(firstDay, firstDay + 2, todayEpochDay = firstDay + 9),
                episodeDurationDays(firstDay + 4, null, todayEpochDay = firstDay + 9),
                episodeDurationDays(firstDay + 4, firstDay + 3, todayEpochDay = firstDay + 9),
            ),
        )
    }

    private companion object {
        const val SECONDS_PER_DAY = 86_400L
        const val HOURS_PER_DAY = 24L
        const val NOON = 12L
    }
}
