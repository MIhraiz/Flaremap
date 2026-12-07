package com.raddware.flaremap.core.data.trackers

import com.raddware.flaremap.core.common.Outcome
import kotlinx.coroutines.flow.Flow
import kotlin.time.Instant

/**
 * One logged amount of a tracker. [time] is the instant and [zoneId] the zone it was logged in; [localDay] is the
 * local day (days since 1970-01-01) worked out from both when it was saved. [checkInId] is the sheet it was logged
 * with, if any, and [mealId] the meal, so a drink logged with a meal is this one record (SPEC B2).
 */
public data class TrackerEntry(
    val id: String,
    val personId: String,
    val trackerKey: String,
    val time: Instant,
    val zoneId: String,
    val localDay: Long,
    val amount: Int,
    val checkInId: String?,
    val mealId: String?,
)

/** What a caller gives to log an amount. */
public data class TrackerEntryDetails(
    val trackerKey: String,
    val time: Instant,
    val zoneId: String,
    val amount: Int,
    val checkInId: String? = null,
    val mealId: String? = null,
)

/**
 * Which trackers a person has switched on and what they logged. Trackers are per person (SPEC B4) and every call is
 * scoped to one (DATA-04). `AppError.Invalid` is an unknown tracker key, an amount the tracker's style does not allow,
 * an unknown zone, a day outside the backfill window or a sheet that is not the person's; `NotFound` is an unknown
 * person or entry; `Storage` is a failure of storage.
 */
public interface TrackerRepository {
    /** The keys of the trackers switched on for [personId]. Every tracker starts off. */
    public fun observeEnabled(personId: String): Flow<Outcome<Set<String>>>

    /** Switches a tracker on or off at once. The entries it already has stay. */
    public suspend fun setEnabled(personId: String, trackerKey: String, enabled: Boolean): Outcome<Unit>

    /**
     * Switches exactly [trackerKeys] on and every other tracker off, all or nothing: what onboarding calls with the
     * trackers the person chose. A key that is not a tracker makes the whole call `Invalid`.
     */
    public suspend fun replaceEnabled(personId: String, trackerKeys: Set<String>): Outcome<Unit>

    /** Entries with a local day from [fromDay] to [toDay] inclusive, earliest first. */
    public fun observeEntries(personId: String, fromDay: Long, toDay: Long): Flow<Outcome<List<TrackerEntry>>>

    /** Logs an amount. A tracker need not be switched on to be logged. */
    public suspend fun add(personId: String, details: TrackerEntryDetails): Outcome<TrackerEntry>

    /**
     * Replaces what an entry holds, keeping its id and person. The tracker cannot change. The entry may keep its day
     * however old it is, so the entries of an old sheet can be edited (SPEC C4), but it cannot move to a day outside
     * the window. `NotFound` for an unknown entry.
     */
    public suspend fun update(entryId: String, details: TrackerEntryDetails): Outcome<TrackerEntry>

    public suspend fun delete(entryId: String): Outcome<Unit>
}
