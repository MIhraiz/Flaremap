package com.raddware.flaremap.core.data.checkin

import com.raddware.flaremap.core.common.Outcome
import kotlinx.coroutines.flow.Flow

/**
 * The saved sheets of each person (SPEC B1). Every write runs to the end even if its caller is cancelled (MVI-11). A
 * storage failure is `AppError.Storage`; a flow emits it once and completes, so collect it again to retry (ARCH-03).
 * What can be saved is decided by [CheckInRules]; anything else is `AppError.Invalid` and nothing changes.
 */
public interface CheckInRepository {
    /** The person's sheets on the local day [epochDay], earliest first, then each change. */
    public fun observeDay(personId: String, epochDay: Long): Flow<Outcome<List<CheckIn>>>

    /** The person's sheets from local day [fromDay] to [toDay], both included, earliest first, then each change. */
    public fun observeRange(personId: String, fromDay: Long, toDay: Long): Flow<Outcome<List<CheckIn>>>

    /** One sheet, then each change; `null` when there is none with [checkInId] (or no longer). */
    public fun observe(checkInId: String): Flow<Outcome<CheckIn?>>

    /**
     * The person's latest entry for the illness (the sheet with the latest time, not in the future), keeping only the
     * readings of metrics that are not retired: what a new sheet is prefilled with (SPEC B1). `null` when there is
     * none.
     */
    public suspend fun lastEntry(personId: String, illnessId: String): Outcome<IllnessEntry?>

    /**
     * The sheet that holds the person's entry for the illness on local day [epochDay], `null` when there is none: what
     * check-in opens for editing, since an illness has one entry a day. The sheet may hold other illnesses' entries
     * too.
     */
    public suspend fun entryOn(personId: String, illnessId: String, epochDay: Long): Outcome<CheckIn?>

    /**
     * Saves a new sheet for the person. `AppError.Invalid` when [details] cannot be saved ([CheckInRules.validate]),
     * `AppError.NotFound` for an unknown person. [CheckInSave.EntryTaken] when an illness in it already has an entry
     * that day; nothing is saved.
     */
    public suspend fun create(personId: String, details: CheckInDetails): Outcome<CheckInSave>

    /**
     * Replaces everything of the sheet but its id and creation time, and sets its updated time. A sheet older than 30
     * days can be edited, but not moved to another day beyond that window. `AppError.Invalid` when [details] cannot
     * be saved, `AppError.NotFound` for an unknown id. [CheckInSave.EntryTaken] when the sheet would hold an
     * illness's second entry on a day (moved onto a taken day, or an illness added to it); nothing changes.
     */
    public suspend fun update(checkInId: String, details: CheckInDetails): Outcome<CheckInSave>

    /** Deletes the sheet with its entries and readings. `AppError.NotFound` for an unknown id. */
    public suspend fun delete(checkInId: String): Outcome<Unit>
}
