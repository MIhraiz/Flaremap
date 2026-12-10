package com.raddware.flaremap.core.data.flare

import com.raddware.flaremap.core.common.Outcome
import kotlinx.coroutines.flow.Flow

/**
 * The flare threshold and calm days of each illness, and the baseline they default from (SPEC D8). The settings are
 * stored only when the person changes them; the defaults are computed on read (owner, 2026-12-10, Q14). A storage
 * failure is `AppError.Storage`; a flow emits it once and completes.
 */
public interface FlareSettingsRepository {
    /** The values the person set, `null` fields where they have not, then each change. */
    public fun observe(illnessId: String): Flow<Outcome<FlareSettings>>

    /**
     * Saves the person's values and runs detection again with them. `AppError.Invalid` for a threshold outside 0 to
     * 10 or calm days outside 1 to 14; `AppError.NotFound` for an unknown illness. [zoneId] gives today's day.
     */
    public suspend fun set(illnessId: String, settings: FlareSettings, zoneId: String): Outcome<Unit>

    /** The values in force today in [zoneId], with the baseline median and its days with entries. */
    public suspend fun effective(illnessId: String, zoneId: String): Outcome<EffectiveFlareSettings>
}
