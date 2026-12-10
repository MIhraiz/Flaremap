package com.raddware.flaremap.core.analysis.gate

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome

/** The fewest days a range must span for Patterns and Insights to show: 14 (owner, 2026-12-10, Q14). */
public const val GATE_MIN_SPAN_DAYS: Int = 14

/** The fewest days with entries in the range for Patterns and Insights to show: 7 (owner, 2026-12-10, Q14). */
public const val GATE_MIN_DAYS_WITH_ENTRIES: Int = 7

/**
 * Whether Patterns and Insights have enough data for the range [fromDay] to [toDay], both included, as days since the
 * epoch: the range spans at least [minSpanDays] days and [entryDays] has at least [minDaysWithEntries] distinct days
 * inside it. Days outside the range and repeated days count for nothing. Callers pass [GATE_MIN_SPAN_DAYS] and
 * [GATE_MIN_DAYS_WITH_ENTRIES].
 *
 * Fails with [AppError.Invalid] when [toDay] is before [fromDay], [minDaysWithEntries] is under 1, or
 * [minDaysWithEntries] is more than [minSpanDays]
 * (which covers [minSpanDays] under 1).
 */
public fun dataGateIsMet(
    entryDays: Collection<Long>,
    fromDay: Long,
    toDay: Long,
    minSpanDays: Int,
    minDaysWithEntries: Int,
): Outcome<Boolean> = if (toDay < fromDay || minDaysWithEntries !in 1..minSpanDays) {
    Outcome.Failure(AppError.Invalid)
} else {
    val spanDays = toDay - fromDay + 1
    val daysWithEntries = entryDays.filter { it in fromDay..toDay }.distinct().size
    Outcome.Success(spanDays >= minSpanDays && daysWithEntries >= minDaysWithEntries)
}
