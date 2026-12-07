package com.raddware.flaremap.core.analysis.sleep

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome

/** The Sleep Regularity Index of a window, or the explicit absence of one when there are too few valid pairs (H3). */
public sealed interface SleepRegularity {
    /**
     * @property index the index from -100 to 100: 100 is the same sleep and wake state at every slot on every
     *   consecutive valid day.
     * @property validPairs the consecutive-day pairs it was computed from.
     * @property comparedSlots the slots compared in all of them.
     */
    public data class Established(
        public val index: Double,
        public val validPairs: Int,
        public val comparedSlots: Int,
    ) : SleepRegularity

    /** Too few valid pairs; the screen shows the pair count and "not enough nights". */
    public data class NotEnoughNights(public val validPairs: Int, public val pairsNeeded: Int) : SleepRegularity
}

/**
 * The Sleep Regularity Index (Phillips 2017) from [fromDay] to [toDay], both included, from all logged sleep, naps
 * included. A day is valid when the night that ends on it and the night that ends on the next day are both logged
 * ([SleepKind.Night] with that wake day) and its slot grid is in [days]; time not logged as sleep counts as awake. A
 * pair is two consecutive valid days that both lie in the window and share a time zone: a pair across a zone change is
 * dropped. The two days of a pair are compared on the slots they both have, told apart by clock index and occurrence,
 * so a day with 46 or 50 slots is compared on the slots that exist on both days. A slot is asleep when at least
 * [ASLEEP_MIN_COVERED_MINUTES] of its minutes are covered by logged sleep. The index is
 * -100 + 200 * (matching slots) / (compared slots) over all pairs. It is a
 * coarser measure than the published one (30-minute slots from a self-log) and is not comparable with cohort figures,
 * only with the same person's earlier values.
 *
 * Fails with [AppError.Invalid] when [toDay] is before [fromDay], [minValidPairs] is under 1, an episode ends before it
 * starts, a wake day has two nights, a grid repeats a day or a slot (a clock index with an occurrence), a clock
 * index is outside 0 to 47, or an occurrence is not 0 or 1.
 */
public fun sleepRegularityIndex(
    days: List<SleepDayGrid>,
    episodes: List<SleepEpisode>,
    fromDay: Long,
    toDay: Long,
    minValidPairs: Int,
): Outcome<SleepRegularity> = if (toDay < fromDay || minValidPairs < 1 || !inputIsValid(days, episodes)) {
    Outcome.Failure(AppError.Invalid)
} else {
    val nightDays = episodes.filter { it.kind == SleepKind.Night }.map { it.day }.toSet()
    val gridByDay = days.filter { it.epochDay in fromDay..toDay && isValidDay(it.epochDay, nightDays) }
        .associateBy { it.epochDay }
    val merged = mergedSleep(episodes)
    var pairs = 0
    var compared = 0
    var matching = 0
    for (day in fromDay until toDay) {
        val first = gridByDay[day]
        val second = gridByDay[day + 1]
        if (first != null && second != null && first.zoneId == second.zoneId) {
            val firstStates = first.slots.associate { it.key() to isAsleep(it, merged) }
            val shared = second.slots.filter { it.key() in firstStates }
            if (shared.isNotEmpty()) {
                pairs++
                compared += shared.size
                matching += shared.count { isAsleep(it, merged) == firstStates[it.key()] }
            }
        }
    }
    Outcome.Success(
        if (pairs < minValidPairs) {
            SleepRegularity.NotEnoughNights(validPairs = pairs, pairsNeeded = minValidPairs)
        } else {
            SleepRegularity.Established(
                index = -SRI_SCALE + 2 * SRI_SCALE * matching / compared,
                validPairs = pairs,
                comparedSlots = compared,
            )
        },
    )
}

/**
 * The rolling index: [sleepRegularityIndex] over the [SLEEP_ROLLING_WINDOW_DAYS] days that end on [asOfDay] and include
 * it. A day whose next night is not logged yet is not valid, so the newest pairs usually lag by a day.
 */
public fun rollingSleepRegularity(
    days: List<SleepDayGrid>,
    episodes: List<SleepEpisode>,
    asOfDay: Long,
    minValidPairs: Int,
): Outcome<SleepRegularity> =
    sleepRegularityIndex(days, episodes, asOfDay - SLEEP_ROLLING_WINDOW_DAYS + 1, asOfDay, minValidPairs)

private fun inputIsValid(days: List<SleepDayGrid>, episodes: List<SleepEpisode>): Boolean =
    episodesAreValid(episodes) && gridsAreValid(days)

private fun gridsAreValid(days: List<SleepDayGrid>): Boolean = days.map { it.epochDay }.distinct().size == days.size &&
    days.all { grid ->
        grid.slots.map { it.key() }.distinct().size == grid.slots.size &&
            grid.slots.all { it.clockIndex in 0 until SLOTS_PER_DAY && it.occurrence in 0..1 }
    }

/** A slot's identity on a day: its clock index and which time that clock reading it is. */
private fun ClockSlot.key(): Pair<Int, Int> = clockIndex to occurrence

private const val SRI_SCALE: Double = 100.0

private fun isValidDay(day: Long, nightDays: Set<Long>): Boolean = day in nightDays && day + 1 in nightDays

/** The logged sleep as sorted, non-overlapping spans of epoch seconds, so overlaps are not counted twice. */
private fun mergedSleep(episodes: List<SleepEpisode>): List<LongRange> {
    val merged = mutableListOf<LongRange>()
    for (span in episodes.map { it.start.epochSeconds until it.end.epochSeconds }.sortedBy { it.first }) {
        val last = merged.lastOrNull()
        if (last != null && span.first <= last.last + 1) {
            merged[merged.lastIndex] = last.first..maxOf(last.last, span.last)
        } else {
            merged += span
        }
    }
    return merged
}

private fun isAsleep(slot: ClockSlot, merged: List<LongRange>): Boolean {
    val from = slot.start.epochSeconds
    val to = from + SLOT_MINUTES * SECONDS_PER_MINUTE
    val covered = merged.sumOf { maxOf(0L, minOf(it.last + 1, to) - maxOf(it.first, from)) }
    return covered >= ASLEEP_MIN_COVERED_MINUTES * SECONDS_PER_MINUTE
}
