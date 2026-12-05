package com.raddware.flaremap.core.analysis.baseline

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome

/**
 * One logged value of one metric, on the local day the record stores (P1 plan, decision 7), as days since the epoch.
 * The caller chooses which values count: one metric's values, and whether band entries or several entries of a day
 * are passed as they are or reduced first.
 */
public data class BaselineSample(public val epochDay: Long, public val value: Double)

/** The length of the baseline window in days: SPEC D8 sets a rolling 28-day median. */
public const val BASELINE_WINDOW_DAYS: Int = 28

/**
 * How the baseline is computed.
 *
 * @property minDaysWithEntries the fewest days in the window with at least one value for a baseline to exist. It has
 *   no default: the value is the owner's (plan Q14).
 * @property windowDays the length of the window in days, ending on the as-of day and including it. Callers use
 *   [BASELINE_WINDOW_DAYS], the default; tests pass shorter windows.
 */
public data class BaselinePolicy(public val minDaysWithEntries: Int, public val windowDays: Int = BASELINE_WINDOW_DAYS)

/** A personal baseline (SPEC D8), or the explicit absence of one when there are too few days with entries (H3). */
public sealed interface Baseline {
    /** The median of every value in the window, unrounded. */
    public data class Established(public val median: Double, public val daysWithEntries: Int) : Baseline

    /** Too few days with entries in the window; the screen shows absolute values (SPEC D8). */
    public data class NotEnoughData(public val daysWithEntries: Int, public val daysNeeded: Int) : Baseline
}

/**
 * The rolling median of [samples] over the [BaselinePolicy.windowDays] days that end on [asOfEpochDay], including
 * it. Days without values are gaps: they add nothing and count toward nothing. Values outside the window are ignored.
 *
 * Fails with [AppError.Invalid] when the policy is not usable (a window or gate under one day, or a gate longer than
 * the window) or when a value in the window is not finite.
 */
public fun rollingBaseline(
    samples: List<BaselineSample>,
    asOfEpochDay: Long,
    policy: BaselinePolicy,
): Outcome<Baseline> {
    val policyIsUsable = policy.windowDays >= 1 &&
        policy.minDaysWithEntries >= 1 &&
        policy.minDaysWithEntries <= policy.windowDays
    val firstDay = asOfEpochDay - policy.windowDays + 1
    val inWindow = samples.filter { it.epochDay in firstDay..asOfEpochDay }
    val daysWithEntries = inWindow.map { it.epochDay }.distinct().size

    return when {
        !policyIsUsable || inWindow.any { !it.value.isFinite() } -> Outcome.Failure(AppError.Invalid)

        daysWithEntries < policy.minDaysWithEntries -> Outcome.Success(
            Baseline.NotEnoughData(daysWithEntries = daysWithEntries, daysNeeded = policy.minDaysWithEntries),
        )

        else -> Outcome.Success(
            Baseline.Established(median = median(inWindow.map { it.value }), daysWithEntries = daysWithEntries),
        )
    }
}

/** The median of a list that is not empty; an even count gives the mean of the two middle values. */
private fun median(values: List<Double>): Double {
    val sorted = values.sorted()
    val middle = sorted.size / 2
    return if (sorted.size % 2 == 1) sorted[middle] else (sorted[middle - 1] + sorted[middle]) / 2
}
