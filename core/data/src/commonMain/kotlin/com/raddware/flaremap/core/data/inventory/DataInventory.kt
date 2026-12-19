package com.raddware.flaremap.core.data.inventory

import com.raddware.flaremap.core.common.Outcome
import kotlinx.coroutines.flow.Flow

/**
 * What the app has stored on this device, for "What is stored" (SPEC I3). It covers everyone, hidden people included
 * (owner, 2026-12-19), so it is a named exception to DATA-04. A storage failure is `AppError.Storage` (ARCH-03).
 */
public interface DataInventory {
    /**
     * How many records of each kind there are, then each change. A storage failure is emitted once and the flow then
     * completes; collect it again to retry.
     */
    public fun observeCounts(): Flow<Outcome<DataCounts>>
}

/**
 * The number of records of each kind, for everyone on the device, each record counted once (S877).
 *
 * @param illnesses archived ones included.
 * @param checkIns the saved sheets and the tracker entries logged on their own; an entry logged with a sheet or a meal
 *   belongs to that record.
 * @param sleep nights and naps.
 * @param treatments treatments, not their doses.
 */
public data class DataCounts(
    val people: Int,
    val illnesses: Int,
    val checkIns: Int,
    val meals: Int,
    val sleep: Int,
    val treatments: Int,
)
