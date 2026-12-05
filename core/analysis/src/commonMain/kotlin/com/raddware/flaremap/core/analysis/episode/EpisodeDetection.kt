package com.raddware.flaremap.core.analysis.episode

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import kotlin.time.Instant

/** The fewest consecutive entries above the threshold that make a flare episode: SPEC D3 says two or more. */
public const val FLARE_MIN_CONSECUTIVE_ENTRIES: Int = 2

/**
 * One logged severity value of the illness's flare metric, at [at], on the local day the record stores
 * ([epochDay], days since the epoch; P1 plan, decision 7). An exact entry has [low] equal to [high]; a band entry from
 * flare mode (11-b1) carries the band's range.
 */
public data class SeverityReading(
    public val at: Instant,
    public val epochDay: Long,
    public val low: Double,
    public val high: Double,
) {
    /** Whether both ends are finite and [low] is not above [high]. */
    internal val isValid: Boolean get() = low.isFinite() && high.isFinite() && low <= high
}

/** Which end of a band entry's range is compared with the threshold and ranks the peak. It has no default (11-b1). */
public enum class BandBound { Low, High }

/** Days from [fromDay] to [toDay], both included, as days since the epoch. */
public data class DayRange(public val fromDay: Long, public val toDay: Long)

/**
 * An episode whose edges the person set: marked by hand, or detected and then edited (SPEC D3: manual edits win).
 * Detection never moves it and never marks its days. A null [endDay] means it has no end yet and holds every day from
 * [startDay] on.
 */
public data class PinnedEpisode(public val startDay: Long, public val endDay: Long?)

/**
 * How detection runs.
 *
 * @property threshold an entry is part of a flare when its compared value is strictly above this.
 * @property bandBound which end of a band entry is compared.
 * @property minConsecutiveEntries callers use [FLARE_MIN_CONSECUTIVE_ENTRIES]; tests may pass other values.
 */
public data class DetectionPolicy(
    public val threshold: Double,
    public val bandBound: BandBound,
    public val minConsecutiveEntries: Int = FLARE_MIN_CONSECUTIVE_ENTRIES,
)

/**
 * What detection reads for one illness.
 *
 * @property exclusions the days "Not a flare" removed (11-b7); detection never marks them again.
 * @property pinned the episodes the person marked or edited.
 */
public data class EpisodeHistory(
    public val readings: List<SeverityReading>,
    public val exclusions: List<DayRange>,
    public val pinned: List<PinnedEpisode>,
)

/**
 * An episode found in the entries. [endDay] is null while it is ongoing: no entry has been logged after its last entry
 * above the threshold. [peak] is the entry with the highest compared value, the earliest one on a tie.
 */
public data class DetectedEpisode(
    public val startDay: Long,
    public val endDay: Long?,
    public val peak: SeverityReading,
    public val entryCount: Int,
)

/**
 * Detects flare episodes (SPEC D3): runs of at least [DetectionPolicy.minConsecutiveEntries] consecutive entries, in
 * time order, whose compared value is above the threshold. Days without entries are gaps and neither break nor extend
 * a run (H3). An excluded day or a pinned episode's day breaks the run, whether or not it has entries, so no detected
 * episode covers those days. An episode starts on the earliest local day of its entries and ends on the latest.
 *
 * Fails with [AppError.Invalid] when a value or the threshold is not finite, a reading's low is above its high, a
 * range ends before it starts, or the run length is under one.
 */
public fun detectEpisodes(history: EpisodeHistory, policy: DetectionPolicy): Outcome<List<DetectedEpisode>> =
    if (isValid(history, policy)) Outcome.Success(findRuns(history, policy)) else Outcome.Failure(AppError.Invalid)

/**
 * The peak of any episode, also one the person marked: the reading between [startDay] and [endDay] (both included;
 * a null end means no end) with the highest compared value, the earliest on a tie, or null when there is none.
 *
 * Fails with [AppError.Invalid] when a value is not finite or a reading's low is above its high.
 */
public fun episodePeak(
    readings: List<SeverityReading>,
    startDay: Long,
    endDay: Long?,
    bandBound: BandBound,
): Outcome<SeverityReading?> = if (readings.all { it.isValid }) {
    Outcome.Success(
        readings
            .filter { it.epochDay >= startDay && (endDay == null || it.epochDay <= endDay) }
            .sortedBy { it.at }
            .peakBy(bandBound),
    )
} else {
    Outcome.Failure(AppError.Invalid)
}

/**
 * The length of an episode in days, both ends included. An ongoing episode is counted to [todayEpochDay]. An end
 * before the start (a time-zone change can do that) counts as one day.
 */
public fun episodeDurationDays(startDay: Long, endDay: Long?, todayEpochDay: Long): Long =
    ((endDay ?: todayEpochDay) - startDay + 1).coerceAtLeast(1)

private fun isValid(history: EpisodeHistory, policy: DetectionPolicy): Boolean = policy.threshold.isFinite() &&
    policy.minConsecutiveEntries >= 1 &&
    history.readings.all { it.isValid } &&
    history.exclusions.all { it.fromDay <= it.toDay } &&
    history.pinned.all { it.endDay == null || it.startDay <= it.endDay }

/**
 * The one place that decides where a run ends: at its last entry above the threshold, when the next entry is not above
 * it, or when an excluded or pinned day lies between the two, even a day without entries. The last run is ongoing
 * unless an excluded or pinned day comes after its last entry.
 */
private fun findRuns(history: EpisodeHistory, policy: DetectionPolicy): List<DetectedEpisode> {
    val episodes = mutableListOf<DetectedEpisode>()
    var run = emptyList<SeverityReading>()
    for (reading in history.readings.sortedBy { it.at }) {
        val previous = run.lastOrNull()
        if (previous != null && isBlockedBetween(previous.epochDay, reading.epochDay, history)) {
            episodes += toEpisode(run, policy, ongoing = false)
            run = emptyList()
        }
        if (isAbove(reading, history, policy)) {
            run = run + reading
        } else {
            episodes += toEpisode(run, policy, ongoing = false)
            run = emptyList()
        }
    }
    val lastDay = run.maxOfOrNull { it.epochDay }
    val ongoing = lastDay == null || !isBlocked(lastDay + 1, Long.MAX_VALUE, history)
    episodes += toEpisode(run, policy, ongoing = ongoing)
    return episodes
}

private fun isAbove(reading: SeverityReading, history: EpisodeHistory, policy: DetectionPolicy): Boolean =
    !isBlocked(reading.epochDay, reading.epochDay, history) &&
        reading.compared(policy.bandBound) > policy.threshold

/** Whether a day strictly between [oneDay] and [otherDay] is excluded or pinned. */
private fun isBlockedBetween(oneDay: Long, otherDay: Long, history: EpisodeHistory): Boolean {
    val fromDay = minOf(oneDay, otherDay) + 1
    val toDay = maxOf(oneDay, otherDay) - 1
    return fromDay <= toDay && isBlocked(fromDay, toDay, history)
}

/** Whether a day from [fromDay] to [toDay], both included, is excluded or pinned. */
private fun isBlocked(fromDay: Long, toDay: Long, history: EpisodeHistory): Boolean =
    history.exclusions.any { it.fromDay <= toDay && it.toDay >= fromDay } ||
        history.pinned.any { it.startDay <= toDay && (it.endDay == null || it.endDay >= fromDay) }

private fun toEpisode(run: List<SeverityReading>, policy: DetectionPolicy, ongoing: Boolean): List<DetectedEpisode> {
    val peak = run.peakBy(policy.bandBound)
    return if (run.size < policy.minConsecutiveEntries || peak == null) {
        emptyList()
    } else {
        listOf(
            DetectedEpisode(
                startDay = run.minOf { it.epochDay },
                endDay = if (ongoing) null else run.maxOf { it.epochDay },
                peak = peak,
                entryCount = run.size,
            ),
        )
    }
}

private fun SeverityReading.compared(bound: BandBound): Double = when (bound) {
    BandBound.Low -> low
    BandBound.High -> high
}

/** The first of the highest readings, so the earliest wins a tie when the list is in time order. */
private fun List<SeverityReading>.peakBy(bound: BandBound): SeverityReading? =
    fold(null as SeverityReading?) { best, next ->
        if (best == null || next.compared(bound) > best.compared(bound)) next else best
    }
