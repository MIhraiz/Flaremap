package com.raddware.flaremap.core.data

import com.raddware.flaremap.core.common.Outcome
import kotlinx.coroutines.flow.Flow

/** App-level settings, one text value per [SettingKey]; `null` means not set (ADR 0006, decision D1). */
public interface SettingsStore {
    /**
     * The current value, then each change. A storage failure is emitted once as `Outcome.Failure(AppError.Storage)`,
     * and the flow then completes; collect it again to retry.
     */
    public fun observe(key: SettingKey): Flow<Outcome<String?>>

    /** Stores [value], or removes the setting when it is `null`; the write finishes even if the caller is cancelled. */
    public suspend fun put(key: SettingKey, value: String?): Outcome<Unit>
}
