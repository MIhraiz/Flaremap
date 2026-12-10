package com.raddware.flaremap.core.data.flare

import androidx.sqlite.SQLiteException
import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.ApplicationScope
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.people.storageFailures
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.koin.core.annotation.Single
import kotlin.time.Clock

/**
 * [FlareSettingsRepository] over `flare_setting`. A failure of SQLite itself ([SQLiteException]) becomes
 * [AppError.Storage] (ARCH-03); anything else is a programming error and is not caught. Writes run on the
 * [ApplicationScope] (MVI-11).
 */
@Single
internal class RoomFlareSettingsRepository(
    private val dao: FlareDao,
    private val detection: EpisodeDetection,
    private val clock: Clock,
    private val applicationScope: ApplicationScope,
) : FlareSettingsRepository {
    override fun observe(illnessId: String): Flow<Outcome<FlareSettings>> = dao.observeSetting(illnessId)
        .map { row -> Outcome.Success(FlareSettings(row?.threshold, row?.calmDays)) }
        .storageFailures()

    override suspend fun set(illnessId: String, settings: FlareSettings, zoneId: String): Outcome<Unit> =
        guardedStorage(applicationScope) {
            val owner = dao.illnessOwner(illnessId)
            when {
                owner == null -> Outcome.Failure(AppError.NotFound)

                !FlareRules.settingsFit(settings) -> Outcome.Failure(AppError.Invalid)

                else -> {
                    dao.putSetting(FlareSettingEntity(illnessId, owner, settings.threshold, settings.calmDays))
                    detection.run(owner, illnessId, zoneId)
                }
            }
        }

    override suspend fun effective(illnessId: String, zoneId: String): Outcome<EffectiveFlareSettings> =
        guardedStorage(applicationScope) {
            val today = FlareRules.dayOf(clock.now(), zoneId)
            val metric = dao.severityMetric(illnessId)
            val rows = if (metric == null) emptyList() else dao.severityReadings(metric)
            val baseline = today?.let { baselineOf(rows, it) }
            val setting = dao.settingOf(illnessId)
            when {
                dao.illnessOwner(illnessId) == null -> Outcome.Failure(AppError.NotFound)

                baseline == null -> Outcome.Failure(AppError.Invalid)

                baseline is Outcome.Failure -> Outcome.Failure(AppError.Storage)

                else -> {
                    val found = (baseline as Outcome.Success).value
                    val median = medianOf(found)
                    Outcome.Success(
                        EffectiveFlareSettings(
                            FlareRules.effectiveThreshold(setting?.threshold, median),
                            FlareRules.effectiveCalmDays(setting?.calmDays),
                            median,
                            daysOf(found),
                        ),
                    )
                }
            }
        }
}
