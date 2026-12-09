package com.raddware.flaremap.core.data.sleep

import com.raddware.flaremap.core.common.Outcome
import kotlinx.coroutines.flow.Flow

/**
 * The nights and naps of each person (SPEC B3). Every call is scoped to one person (DATA-04). Every write runs to the
 * end even if its caller is cancelled (MVI-11). A storage failure is `AppError.Storage`; a flow emits it once and
 * completes (ARCH-03). What can be saved is decided by [SleepRules]; `AppError.Invalid` means it cannot be, and
 * nothing changes. A night or nap that overlaps another saved one, and a second night for a wake day, are not errors:
 * they come back as a [SleepSave] that names the entry in the way (owner, 2026-12-09, Q12c).
 */
public interface SleepRepository {
    /** The nights with a wake day from [fromDay] to [toDay], both included, earliest first, then each change. */
    public fun observeNights(personId: String, fromDay: Long, toDay: Long): Flow<Outcome<List<Night>>>

    /** The person's naps from local day [fromDay] to [toDay], both included, earliest first, then each change. */
    public fun observeNaps(personId: String, fromDay: Long, toDay: Long): Flow<Outcome<List<Nap>>>

    /**
     * The bed and wake times a night that ends on [wakeDay] starts from: the typical schedule of the person's logged
     * nights of the same kind, work day or free day by the person's work days setting ([SleepRules.typicalSchedule]).
     * When the work days are not set, all logged nights count.
     */
    public suspend fun prefill(personId: String, wakeDay: Long): Outcome<SleepPrefill>

    /**
     * Saves a night, labelled work or free by the person's work days at this moment. `AppError.NotFound` for an
     * unknown person; `AppError.Invalid` for a night [SleepRules.validateNight] refuses or an illness that is not the
     * person's.
     */
    public suspend fun createNight(personId: String, details: NightDetails): Outcome<SleepSave<Night>>

    /** Replaces what the night holds, keeping its id, person and label. Any past night can be edited. */
    public suspend fun updateNight(nightId: String, details: NightDetails): Outcome<SleepSave<Night>>

    public suspend fun deleteNight(nightId: String): Outcome<Unit>

    public suspend fun createNap(personId: String, details: NapDetails): Outcome<SleepSave<Nap>>

    public suspend fun updateNap(napId: String, details: NapDetails): Outcome<SleepSave<Nap>>

    public suspend fun deleteNap(napId: String): Outcome<Unit>
}
