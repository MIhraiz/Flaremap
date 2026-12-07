package com.raddware.flaremap.core.analysis.episode

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import kotlin.time.Instant

/**
 * How many consecutive calm days end a flare when the illness has no setting of its own: 5 (owner decision; a single
 * calmer entry does not end a flare). Callers pass the illness's setting, or this, as [DetectionPolicy.calmDaysToEnd].
 */
public const val DEFAULT_CALM_DAYS_TO_END: Int = 5

/** The fewest calm days a per-illness setting may ask for before a flare ends: 1. */
public const val MIN_CALM_DAYS_TO_END: Int = 1

/** The most calm days a per-illness setting may ask for before a flare ends: 14. */
public const val MAX_CALM_DAYS_TO_END: Int = 14

/**
 * One logged severity value of the illness's flare metric, at [at], on the local day the record stores
 * ([epochDay], days since the epoch; P1 plan, decision 7). An exact entry has [low] equal to [high]; a band entry from
 * flare mode (11-b1) carries the band's range. Detection compares an entry by the midpoint of its range (owner
 * decision: a band "7 to 8" is 7.5, above a threshold of 7).
 */
public data class SeverityReading(
    public val at: Instant,
    public val epochDay: Long,
    public val low: Double,
    public val high: Double,
) {
    /** Whether both ends are finite and [low] is not above [high]. */
    internal val isValid: Boolean get() = low.isFinite() && high.isFinite() && low <= high

    /** The value detection compares with the threshold and ranks the peak by: the midpoint of [low] and [high]. */
    internal val compared: Double get() = (low + high) / 2
}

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
 * @property calmDaysToEnd how many consecutive calm days end a flare, from [MIN_CALM_DAYS_TO_END] to
 *   [MAX_CALM_DAYS_TO_END]. It is a per-illness setting with no default here; callers use [DEFAULT_CALM_DAYS_TO_END]
 *   when the illness has not set one.
 */
public data class DetectionPolicy(public val threshold: Double, public val calmDaysToEnd: Int)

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
 * An episode found in the entries. [endDay] is null while it is ongoing: fewer than the policy's calm days have
 * followed its last entry above the threshold. Otherwise it is the day of that last entry. [peak] is the entry with
 * the highest compared value, the earliest one on a tie. [entryCount] counts the entries above the threshold.
 */
public data class DetectedEpisode(
    public val startDay: Long,
    public val endDay: Long?,
    public val peak: SeverityReading,
    public val entryCount: Int,
)

/**
 * Detects flare episodes (SPEC D3). A single entry above the threshold starts an episode (owner answer, plan section
 * 12), which holds the entries above the threshold from its first to its last. A calmer entry does not end it: it
 * ends only after [DetectionPolicy.calmDaysToEnd] consecutive calm days, and its end day is its last entry above
 * the threshold. A calm day is a day with entries, all at or below the threshold;
 * a day with any entry above the threshold is not calm and restarts the count. Days without entries are gaps and
 * neither count as calm nor break the run (H3). An excluded day or a pinned episode's day ends an episode at once,
 * whether or not it has entries, so no detected episode covers those days.
 *
 * Fails with [AppError.Invalid] when a value or the threshold is not finite, a reading's low is above its high, a
 * range ends before it starts, or the calm days are outside
 * [MIN_CALM_DAYS_TO_END]..[MAX_CALM_DAYS_TO_END].
 */
public fun detectEpisodes(history: EpisodeHistory, policy: DetectionPolicy): Outcome<List<DetectedEpisode>> =
    if (isValid(history, policy)) Outcome.Success(findRuns(history, policy)) else Outcome.Failure(AppError.Invalid)

/**
 * The peak of any episode, also one the person marked: the reading between [startDay] and [endDay] (both included;
 * a null end means no end) with the highest compared value, the earliest on a tie, or null when there is none.
 *
 * Fails with [AppError.Invalid] when a value is not finite or a reading's low is above its high.
 */
public fun episodePeak(readings: List<SeverityReading>, startDay: Long, endDay: Long?): Outcome<SeverityReading?> =
    if (readings.all { it.isValid }) {
        Outcome.Success(
            readings
                .filter { it.epochDay >= startDay && (endDay == null || it.epochDay <= endDay) }
                .sortedBy { it.at }
                .peak(),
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
    policy.calmDaysToEnd in MIN_CALM_DAYS_TO_END..MAX_CALM_DAYS_TO_END &&
    history.readings.all { it.isValid } &&
    history.exclusions.all { it.fromDay <= it.toDay } &&
    history.pinned.all { it.endDay == null || it.startDay <= it.endDay }

/** An episode being built: the entries above the threshold so far, and the calm days since the last of them. */
private class OpenEpisode {
    val entries = mutableListOf<SeverityReading>()
    var calmDays = 0
}

/**
 * The one place that decides where an episode ends: after the policy's calm days in a row, or when an excluded or
 * pinned day lies after its last day with an entry above the threshold (even a day without entries). The last episode
 * is ongoing unless one of those comes after its last entry above the threshold.
 */
private fun findRuns(history: EpisodeHistory, policy: DetectionPolicy): List<DetectedEpisode> {
    val episodes = mutableListOf<DetectedEpisode>()
    var open: OpenEpisode? = null
    var previousDay: Long? = null
    for (dayReadings in history.readings.sortedBy { it.at }.splitByDay()) {
        val day = dayReadings.first().epochDay
        val dayIsBlocked = isBlocked(day, day, history)
        if (dayIsBlocked || previousDay?.let { isBlockedBetween(it, day, history) } == true) {
            open?.let { episodes += toEpisode(it, ongoing = false) }
            open = null
        }
        if (!dayIsBlocked) {
            open = readDay(open, dayReadings, policy)?.let { current ->
                if (current.calmDays >= policy.calmDaysToEnd) {
                    episodes += toEpisode(current, ongoing = false)
                    null
                } else {
                    current
                }
            }
        }
        previousDay = day
    }
    open?.let { episode ->
        val lastDay = episode.entries.maxOfOrNull { it.epochDay }
        val ongoing = lastDay == null || !isBlocked(lastDay + 1, Long.MAX_VALUE, history)
        episodes += toEpisode(episode, ongoing = ongoing)
    }
    return episodes
}

/** Adds one unblocked day's entries to [open] (or starts an episode) and counts the day as calm when it is one. */
private fun readDay(open: OpenEpisode?, dayReadings: List<SeverityReading>, policy: DetectionPolicy): OpenEpisode? {
    val above = dayReadings.filter { it.compared > policy.threshold }
    val current = if (above.isEmpty()) open else open ?: OpenEpisode()
    current?.let {
        it.entries += above
        it.calmDays = if (above.isEmpty()) it.calmDays + 1 else 0
    }
    return current
}

/** Splits entries in time order into runs of neighbours that share a local day. */
private fun List<SeverityReading>.splitByDay(): List<List<SeverityReading>> {
    val days = mutableListOf<MutableList<SeverityReading>>()
    for (reading in this) {
        val last = days.lastOrNull()
        if (last != null &&
            last.first().epochDay == reading.epochDay
        ) {
            last += reading
        } else {
            days += mutableListOf(reading)
        }
    }
    return days
}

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

private fun toEpisode(episode: OpenEpisode, ongoing: Boolean): List<DetectedEpisode> {
    val peak = episode.entries.peak()
    return if (peak == null) {
        emptyList()
    } else {
        listOf(
            DetectedEpisode(
                startDay = episode.entries.minOf { it.epochDay },
                endDay = if (ongoing) null else episode.entries.maxOf { it.epochDay },
                peak = peak,
                entryCount = episode.entries.size,
            ),
        )
    }
}

/** The first of the readings with the highest compared value, so the earliest wins a tie in time order. */
private fun List<SeverityReading>.peak(): SeverityReading? = fold(null as SeverityReading?) { best, next ->
    if (best == null || next.compared > best.compared) next else best
}
