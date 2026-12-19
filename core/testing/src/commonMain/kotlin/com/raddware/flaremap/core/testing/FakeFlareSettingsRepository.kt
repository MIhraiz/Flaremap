package com.raddware.flaremap.core.testing

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.flare.EffectiveFlareSettings
import com.raddware.flaremap.core.data.flare.FlareRules
import com.raddware.flaremap.core.data.flare.FlareSettings
import com.raddware.flaremap.core.data.flare.FlareSettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/**
 * A [FlareSettingsRepository] in memory for feature tests. Every illness is known. Set [baselineMedian] and
 * [baselineDays] to what the baseline should be (none by default); it applies the same defaults and limits as the
 * real one. Set [failure] to make every call fail with it; a flow collected while it is set emits it once and
 * completes.
 */
public class FakeFlareSettingsRepository : FlareSettingsRepository {
    private val state = MutableStateFlow<Map<String, FlareSettings>>(emptyMap())

    /** Makes every later call fail with this error, until set back to `null`. */
    public var failure: AppError? = null

    /** The settings stored for each illness id; an illness never changed is not in it. */
    public val settings: Map<String, FlareSettings> get() = state.value

    /** The baseline median every call to [effective] reports, or `null` for no baseline. */
    public var baselineMedian: Double? = null

    /** The days with entries every call to [effective] reports. */
    public var baselineDays: Int = 0

    override fun observe(illnessId: String): Flow<Outcome<FlareSettings>> = flow {
        val error = failure
        if (error != null) {
            emit(Outcome.Failure(error))
        } else {
            emitAll(state.map { Outcome.Success(it[illnessId] ?: FlareSettings()) })
        }
    }

    override suspend fun set(illnessId: String, settings: FlareSettings, zoneId: String): Outcome<Unit> {
        val error = failure
        return when {
            error != null -> Outcome.Failure(error)

            !FlareRules.settingsFit(settings) -> Outcome.Failure(AppError.Invalid)

            else -> {
                state.update { it + (illnessId to settings) }
                Outcome.Success(Unit)
            }
        }
    }

    override suspend fun effective(illnessId: String, zoneId: String): Outcome<EffectiveFlareSettings> {
        val error = failure
        val own = state.value[illnessId]
        return if (error != null) {
            Outcome.Failure(error)
        } else {
            Outcome.Success(
                EffectiveFlareSettings(
                    FlareRules.effectiveThreshold(own?.threshold, baselineMedian),
                    FlareRules.effectiveCalmDays(own?.calmDays),
                    baselineMedian,
                    baselineDays,
                ),
            )
        }
    }
}
