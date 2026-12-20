package com.raddware.flaremap.core.data.sleep

import com.raddware.flaremap.core.common.Outcome
import kotlinx.coroutines.flow.Flow

/**
 * Which weekdays a person works; the rest are their free days. Onboarding sets it, where choosing no day means that
 * every day is free (owner, 2026-12-19), and Settings edits it later. Until then it is `null`. A night takes its work
 * or free label from this when it is recorded and keeps it, so changing the days never relabels past nights.
 */
public interface WorkDaysRepository {
    /** The person's work days, `null` while not set, then each change. */
    public fun observe(personId: String): Flow<Outcome<Set<Weekday>?>>

    /** Sets the work days; any set is allowed, none or all seven too. `AppError.NotFound` for an unknown person. */
    public suspend fun set(personId: String, workDays: Set<Weekday>): Outcome<Unit>
}
