package com.raddware.flaremap.core.data.reminders

import com.raddware.flaremap.core.common.Outcome
import kotlinx.coroutines.flow.Flow

/**
 * When each person wants their evening reminder (SPEC A3, B10). Onboarding sets it; nothing is sent yet. The reminders
 * data step keeps this contract and takes over where the time is stored (ADR 0014, decision 6).
 */
public interface EveningTimeRepository {
    /**
     * The person's evening time in minutes after local midnight, `null` for no reminder, then each change. A storage
     * failure is `AppError.Storage`, emitted once before the flow completes; collect it again to retry (ARCH-03).
     */
    public fun observe(personId: String): Flow<Outcome<Int?>>

    /**
     * Sets the evening time, or none with `null`. `AppError.Invalid` for a minute outside the day
     * ([EveningTimeRules.isValid]), `AppError.NotFound` for an unknown person. It finishes even if the caller is
     * cancelled (MVI-11).
     */
    public suspend fun set(personId: String, minuteOfDay: Int?): Outcome<Unit>
}
