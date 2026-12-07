package com.raddware.flaremap.core.analysis.sleep

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

internal const val SECONDS_PER_MINUTE_D: Double = 60.0
internal const val HALF_DAY_MINUTES: Double = 720.0

internal fun nightsIn(episodes: List<SleepEpisode>, fromDay: Long, toDay: Long): List<SleepEpisode> =
    episodes.filter { it.kind == SleepKind.Night && it.day in fromDay..toDay }

internal fun minutesOf(episode: SleepEpisode): Double =
    (episode.end - episode.start).inWholeSeconds / SECONDS_PER_MINUTE_D

internal fun SleepEpisode.onsetLocalSeconds(): Double = (start.epochSeconds + startOffsetSeconds).toDouble()

internal fun SleepEpisode.wakeLocalSeconds(): Double = (end.epochSeconds + endOffsetSeconds).toDouble()

internal fun SleepEpisode.onsetMinute(): Double = clockMinute(onsetLocalSeconds())

internal fun SleepEpisode.wakeMinute(): Double = clockMinute(wakeLocalSeconds())

internal fun SleepEpisode.midpointMinute(): Double = clockMinute((onsetLocalSeconds() + wakeLocalSeconds()) / 2)

/** Minutes after local midnight, from 0 up to but not including 1440, of a local time in seconds since the epoch. */
internal fun clockMinute(localSeconds: Double): Double {
    val minutes = localSeconds / SECONDS_PER_MINUTE_D
    val wrapped = minutes - floor(minutes / MINUTES_PER_DAY_SLEEP) * MINUTES_PER_DAY_SLEEP
    return if (wrapped >= MINUTES_PER_DAY_SLEEP) 0.0 else wrapped
}

/** The circular mean of clock minutes, from 0 up to but not including 1440. */
internal fun circularMean(minutes: List<Double>): Double {
    val angles = minutes.map { 2 * PI * it / MINUTES_PER_DAY_SLEEP }
    val mean = atan2(angles.sumOf { sin(it) }, angles.sumOf { cos(it) }) * MINUTES_PER_DAY_SLEEP / (2 * PI)
    return clockMinute(mean * SECONDS_PER_MINUTE_D)
}

/** [minute] as a distance from [center] on the clock, from -720 up to but not including 720. */
internal fun unwrapAround(minute: Double, center: Double): Double {
    val shifted = minute - center + HALF_DAY_MINUTES
    val wrapped = shifted - floor(shifted / MINUTES_PER_DAY_SLEEP) * MINUTES_PER_DAY_SLEEP
    return wrapped - HALF_DAY_MINUTES
}
