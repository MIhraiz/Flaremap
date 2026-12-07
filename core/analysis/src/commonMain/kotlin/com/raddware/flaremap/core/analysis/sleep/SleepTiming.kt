package com.raddware.flaremap.core.analysis.sleep

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import kotlin.math.sqrt

/** The timing of the main sleep over a window, or the explicit absence of it when there are too few nights (H3). */
public sealed interface SleepTiming {
    /**
     * Clock times are minutes after local midnight, from 0 (included) to 1440 (not included), measured on the
     * person's own local clock at each night.
     *
     * @property nights how many nights it uses.
     * @property meanMidpointMinute the circular mean of the middle of sleep.
     * @property meanOnsetMinute the circular mean of the time sleep began.
     * @property meanWakeMinute the circular mean of the time sleep ended.
     * @property midpointSpreadMinutes the sample standard deviation of the midpoints around their circular mean, in
     *   minutes.
     * @property meanDurationMinutes the mean length of the nights, in minutes.
     */
    public data class Established(
        public val nights: Int,
        public val meanMidpointMinute: Double,
        public val meanOnsetMinute: Double,
        public val meanWakeMinute: Double,
        public val midpointSpreadMinutes: Double,
        public val meanDurationMinutes: Double,
    ) : SleepTiming

    /** Too few nights; the screen shows the count and "not enough nights". */
    public data class NotEnoughNights(public val nights: Int, public val nightsNeeded: Int) : SleepTiming
}

/** Social jetlag, or the explicit absence of it when a kind of day has too few nights (H3). */
public sealed interface SocialJetlag {
    /**
     * @property minutes the circular mean midpoint of the free-day nights minus that of the work-day nights, in
     *   minutes from -720 to 720: positive when sleep is later on free days.
     */
    public data class Established(public val minutes: Double, public val workNights: Int, public val freeNights: Int) :
        SocialJetlag

    public data class NotEnoughNights(
        public val workNights: Int,
        public val freeNights: Int,
        public val nightsNeededPerKind: Int,
    ) : SocialJetlag
}

/**
 * The plain counts of sleep in a window: the nights, their mean length, and the naps.
 *
 * @property meanNightMinutes the mean length of the nights in minutes, or null with no night.
 * @property napCount how many naps.
 * @property napMinutes the total minutes of naps.
 */
public data class SleepVolume(
    public val nights: Int,
    public val meanNightMinutes: Double?,
    public val napCount: Int,
    public val napMinutes: Double,
)

/**
 * The timing of the main sleep ([SleepKind.Night] only; naps are left out) of the nights whose wake day is from
 * [fromDay] to [toDay], both included. Onset, wake and midpoint are read on the local clock, using each night's own
 * offsets, and averaged as circular means so a midnight crossing does not distort them. The midpoint is the middle of
 * the two wall-clock times. The spread is measured around the circular mean, with each midpoint unwrapped to within 12
 * hours of it. With fewer than [minNights] nights the result is [SleepTiming.NotEnoughNights].
 *
 * Fails with [AppError.Invalid] when [toDay] is before [fromDay], [minNights] is under 2, an episode ends before it
 * starts, or a wake day has two nights.
 */
public fun sleepTiming(
    episodes: List<SleepEpisode>,
    fromDay: Long,
    toDay: Long,
    minNights: Int,
): Outcome<SleepTiming> = if (toDay < fromDay || minNights < 2 || !episodesAreValid(episodes)) {
    Outcome.Failure(AppError.Invalid)
} else {
    val nights = nightsIn(episodes, fromDay, toDay)
    Outcome.Success(
        if (nights.size < minNights) {
            SleepTiming.NotEnoughNights(nights = nights.size, nightsNeeded = minNights)
        } else {
            val midpoints = nights.map { it.midpointMinute() }
            val center = circularMean(midpoints)
            SleepTiming.Established(
                nights = nights.size,
                meanMidpointMinute = center,
                meanOnsetMinute = circularMean(nights.map { it.onsetMinute() }),
                meanWakeMinute = circularMean(nights.map { it.wakeMinute() }),
                midpointSpreadMinutes = sqrt(
                    midpoints.sumOf { unwrapAround(it, center).let { d -> d * d } } / (nights.size - 1),
                ),
                meanDurationMinutes = nights.map { minutesOf(it) }.average(),
            )
        },
    )
}

/**
 * Social jetlag from the nights whose wake day is from [fromDay] to [toDay]: the circular mean midpoint of the nights
 * stored as [DayKind.Free] minus that of the nights stored as [DayKind.Work], using each night's stored label (a night
 * with no label is left out). It needs at least [minNightsPerKind] nights of each kind.
 *
 * Fails with [AppError.Invalid] when [toDay] is before [fromDay], [minNightsPerKind] is under 1, an episode ends before
 * it starts, or a wake day has two nights.
 */
public fun socialJetlag(
    episodes: List<SleepEpisode>,
    fromDay: Long,
    toDay: Long,
    minNightsPerKind: Int,
): Outcome<SocialJetlag> = if (toDay < fromDay || minNightsPerKind < 1 || !episodesAreValid(episodes)) {
    Outcome.Failure(AppError.Invalid)
} else {
    val nights = nightsIn(episodes, fromDay, toDay)
    val work = nights.filter { it.dayKind == DayKind.Work }.map { it.midpointMinute() }
    val free = nights.filter { it.dayKind == DayKind.Free }.map { it.midpointMinute() }
    Outcome.Success(
        if (work.size < minNightsPerKind || free.size < minNightsPerKind) {
            SocialJetlag.NotEnoughNights(work.size, free.size, minNightsPerKind)
        } else {
            SocialJetlag.Established(
                minutes = unwrapAround(circularMean(free), circularMean(work)),
                workNights = work.size,
                freeNights = free.size,
            )
        },
    )
}

/**
 * The plain counts of sleep for the days from [fromDay] to [toDay], both included: nights by wake day, naps by the day
 * they were taken.
 *
 * Fails with [AppError.Invalid] when [toDay] is before [fromDay], an episode ends before it starts, or a wake day has
 * two nights.
 */
public fun sleepVolume(episodes: List<SleepEpisode>, fromDay: Long, toDay: Long): Outcome<SleepVolume> =
    if (toDay < fromDay || !episodesAreValid(episodes)) {
        Outcome.Failure(AppError.Invalid)
    } else {
        val inRange = episodes.filter { it.day in fromDay..toDay }
        val nights = inRange.filter { it.kind == SleepKind.Night }.map { minutesOf(it) }
        val naps = inRange.filter { it.kind == SleepKind.Nap }.map { minutesOf(it) }
        Outcome.Success(
            SleepVolume(
                nights = nights.size,
                meanNightMinutes = if (nights.isEmpty()) null else nights.average(),
                napCount = naps.size,
                napMinutes = naps.sum(),
            ),
        )
    }
