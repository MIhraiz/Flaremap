package com.raddware.flaremap.core.analysis.association

import com.raddware.flaremap.core.analysis.baseline.BASELINE_AS_OF_DAYS_BEFORE_TODAY
import com.raddware.flaremap.core.analysis.baseline.Baseline
import com.raddware.flaremap.core.analysis.baseline.BaselinePolicy
import com.raddware.flaremap.core.analysis.baseline.BaselineSample
import com.raddware.flaremap.core.analysis.baseline.rollingBaseline
import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import kotlin.math.sqrt
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/**
 * A span of lag after an exposure: a reading is in the window when it is at or after [start] and before [end] counted
 * from the exposure's instant. The end is not included, so the windows of [DEFAULT_LAG_WINDOWS] do not overlap.
 */
public data class LagWindow(public val start: Duration, public val end: Duration)

/** The three windows of SPEC D2: 0 to 6 h, 6 to 24 h and 24 to 72 h after an exposure. */
public val DEFAULT_LAG_WINDOWS: List<LagWindow> = listOf(
    LagWindow(start = 0.hours, end = 6.hours),
    LagWindow(start = 6.hours, end = 24.hours),
    LagWindow(start = 24.hours, end = 72.hours),
)

/**
 * One logged severity value of the illness's flare metric, at [at], on the local day the record stores ([epochDay],
 * days since the epoch; P1 plan, decision 7). The caller reduces band entries to one value first: the midpoint of
 * the band (owner answer, `docs/plans/2026-12-05-p1-features.md` section 12, "Band entries in flare detection").
 */
public data class SeverityObservation(public val at: Instant, public val epochDay: Long, public val value: Double)

/**
 * Every time one candidate (a food tag, a context tracker) was taken or present, under a caller-chosen [key]. A time
 * that repeats counts once, so a meal logged twice at the same instant is one exposure.
 */
public data class ExposureSeries(public val key: String, public val times: List<Instant>)

/**
 * How the engine runs. The gates have no product values yet (X6; open questions Q14 and Q15): every caller and test
 * passes its own.
 *
 * @property minExposures the fewest distinct exposures with at least one exposed reading in a window before its numbers
 *   are given (SPEC D2: "at least N exposures"); at least 1.
 * @property minUnexposedDays the fewest distinct days with a reading and no exposure in the span of all windows
 *   (SPEC D2: "N non-exposures"); at least 1.
 * @property baseline how each reading's personal baseline is found (A1, SPEC D8).
 * @property windows the lag windows; [DEFAULT_LAG_WINDOWS], the default, are the ones SPEC D2 names.
 */
public data class AssociationPolicy(
    public val minExposures: Int,
    public val minUnexposedDays: Int,
    public val baseline: BaselinePolicy,
    public val windows: List<LagWindow> = DEFAULT_LAG_WINDOWS,
)

/** What one window shows for one exposure: the explicit absence of a result below the gate (H3) or the measurement. */
public sealed interface WindowEvidence {
    /** Fewer exposures or unexposed days than the gate needs; no number is given, only the progress. */
    public data class BelowGate(
        public val exposures: Int,
        public val unexposedDays: Int,
        public val exposuresNeeded: Int,
        public val unexposedDaysNeeded: Int,
    ) : WindowEvidence

    /**
     * Baseline-adjusted readings (value minus the baseline median) compared between the two groups.
     *
     * @property meanDifference the mean adjusted value of the exposed readings minus that of the unexposed, in the
     *   metric's own units; positive means worse after exposure when higher is worse.
     * @property tStatistic Welch's t of [meanDifference]: the difference over its standard error, so it grows with
     *   both the effect and the number of readings. Null when a group has under two readings or neither group has any
     *   spread. It treats readings as independent, which readings of one day are not, so it ranks evidence and is not
     *   a p-value.
     */
    public data class Measured(
        public val exposures: Int,
        public val unexposedDays: Int,
        public val exposedReadings: Int,
        public val unexposedReadings: Int,
        public val exposedMean: Double,
        public val unexposedMean: Double,
        public val meanDifference: Double,
        public val tStatistic: Double?,
    ) : WindowEvidence
}

/** The evidence of one [window]. */
public data class WindowAssociation(public val window: LagWindow, public val evidence: WindowEvidence)

/**
 * The evidence for one exposure, one entry per policy window in order.
 *
 * @property readingsWithoutBaseline readings left out because the baseline had too few days at their day (SPEC D8).
 */
public data class ExposureAssociation(
    public val key: String,
    public val windows: List<WindowAssociation>,
    public val readingsWithoutBaseline: Int,
)

/**
 * The lagged association between each exposure and later severity (SPEC D2). Each reading is adjusted by the
 * rolling baseline as of the day before its own day ([rollingBaseline] over [readings]; today is left out). For one
 * exposure and one window, a reading is exposed when some exposure lies before it by a lag inside the window; it is
 * unexposed when no exposure lies before it by any lag inside the span of all windows; a reading exposed only in
 * another window is left out of this window's comparison. An exposure after a reading never counts for it. Windows
 * of one exposure can share a reading when exposures are frequent (a reading 20 h after one exposure and 44 h after
 * another is exposed in both), so a frequent exposure blurs which window carries an effect.
 *
 * Deterministic and pure: no clock, no randomness.
 *
 * Fails with [AppError.Invalid] when a gate is under 1, a window is empty or starts before zero, the baseline policy is
 * not usable, a reading's value is not finite, a key repeats, or no window is given.
 */
public fun laggedAssociations(
    exposures: List<ExposureSeries>,
    readings: List<SeverityObservation>,
    policy: AssociationPolicy,
): Outcome<List<ExposureAssociation>> {
    // An empty list still proves the baseline policy is usable, so a bad policy fails even without readings.
    val policyCheck = rollingBaseline(emptyList(), 0, policy.baseline)
    val baselines = if (inputIsUsable(exposures, readings, policy) && policyCheck is Outcome.Success) {
        baselinesByDay(readings, policy.baseline)
    } else {
        null
    }
    if (baselines == null) return Outcome.Failure(AppError.Invalid)

    val adjusted = readings.mapNotNull { reading ->
        (baselines[reading.epochDay] as? Baseline.Established)?.let {
            AdjustedReading(reading.at, reading.epochDay, reading.value - it.median)
        }
    }
    return Outcome.Success(
        exposures.map { series ->
            ExposureAssociation(
                key = series.key,
                windows = windowsOf(series, adjusted, policy),
                readingsWithoutBaseline = readings.size - adjusted.size,
            )
        },
    )
}

private fun inputIsUsable(
    exposures: List<ExposureSeries>,
    readings: List<SeverityObservation>,
    policy: AssociationPolicy,
): Boolean {
    val windowsAreUsable = policy.windows.isNotEmpty() &&
        policy.windows.all { it.start >= Duration.ZERO && it.end > it.start }
    return windowsAreUsable &&
        policy.minExposures >= MIN_GATE &&
        policy.minUnexposedDays >= MIN_GATE &&
        readings.all { it.value.isFinite() } &&
        exposures.map { it.key }.distinct().size == exposures.size
}

/** The baseline as of the day before each distinct day of [readings], or null when the baseline policy is refused. */
private fun baselinesByDay(readings: List<SeverityObservation>, policy: BaselinePolicy): Map<Long, Baseline>? {
    val samples = readings.map { BaselineSample(epochDay = it.epochDay, value = it.value) }
    val outcomes = readings.map { it.epochDay }.distinct().associateWith {
        rollingBaseline(samples, it - BASELINE_AS_OF_DAYS_BEFORE_TODAY, policy)
    }
    val established = outcomes.mapNotNull { (day, outcome) -> (outcome as? Outcome.Success)?.let { day to it.value } }
    return if (established.size == outcomes.size) established.toMap() else null
}

/** A reading's value minus its baseline median, with the instant and stored day it was logged at. */
private class AdjustedReading(val at: Instant, val epochDay: Long, val value: Double)

/** One entry per policy window for one exposure. */
private fun windowsOf(
    series: ExposureSeries,
    adjusted: List<AdjustedReading>,
    policy: AssociationPolicy,
): List<WindowAssociation> {
    val span = policy.windows.maxOf { it.end }
    val sortedTimes = series.times.distinct().sorted()
    // For each reading, the position of every exposure before it within the span, with its lag.
    val lagsPerReading = adjusted.map { reading ->
        sortedTimes.mapIndexed { position, time -> position to reading.at - time }
            .filter { (_, lag) -> lag >= Duration.ZERO && lag < span }
    }
    return policy.windows.map { window ->
        val exposed = ArrayList<Double>()
        val exposureEvents = HashSet<Int>()
        val unexposed = ArrayList<Double>()
        val unexposedDays = HashSet<Long>()
        adjusted.forEachIndexed { index, reading ->
            val lags = lagsPerReading[index]
            val inWindow = lags.filter { (_, lag) -> lag >= window.start && lag < window.end }
            when {
                lags.isEmpty() -> {
                    unexposed.add(reading.value)
                    unexposedDays.add(reading.epochDay)
                }

                inWindow.isNotEmpty() -> {
                    exposed.add(reading.value)
                    inWindow.forEach { (position, _) -> exposureEvents.add(position) }
                }
            }
        }
        WindowAssociation(
            window,
            evidence(Group(exposed, exposureEvents.size), Group(unexposed, unexposedDays.size), policy),
        )
    }
}

private const val MIN_GATE: Int = 1

/** Adjusted values of one side of a comparison, and the count the gate looks at: exposures or unexposed days. */
private class Group(val values: List<Double>, val gateCount: Int)

private fun evidence(exposed: Group, unexposed: Group, policy: AssociationPolicy): WindowEvidence =
    if (exposed.gateCount < policy.minExposures || unexposed.gateCount < policy.minUnexposedDays) {
        WindowEvidence.BelowGate(
            exposures = exposed.gateCount,
            unexposedDays = unexposed.gateCount,
            exposuresNeeded = policy.minExposures,
            unexposedDaysNeeded = policy.minUnexposedDays,
        )
    } else {
        val exposedMean = exposed.values.average()
        val unexposedMean = unexposed.values.average()
        val canMeasureSpread = exposed.values.size >= 2 && unexposed.values.size >= 2
        val standardError = if (canMeasureSpread) {
            sqrt(
                sampleVariance(exposed.values) / exposed.values.size +
                    sampleVariance(unexposed.values) / unexposed.values.size,
            )
        } else {
            0.0
        }
        WindowEvidence.Measured(
            exposures = exposed.gateCount,
            unexposedDays = unexposed.gateCount,
            exposedReadings = exposed.values.size,
            unexposedReadings = unexposed.values.size,
            exposedMean = exposedMean,
            unexposedMean = unexposedMean,
            meanDifference = exposedMean - unexposedMean,
            tStatistic = if (standardError > 0.0) (exposedMean - unexposedMean) / standardError else null,
        )
    }

/** The sample variance of at least two values. */
private fun sampleVariance(values: List<Double>): Double {
    val mean = values.average()
    return values.sumOf { (it - mean) * (it - mean) } / (values.size - 1)
}
