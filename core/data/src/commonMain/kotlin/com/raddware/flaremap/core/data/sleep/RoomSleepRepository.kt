package com.raddware.flaremap.core.data.sleep

import androidx.sqlite.SQLiteException
import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.ApplicationScope
import com.raddware.flaremap.core.common.IdGenerator
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.people.PersonSettingDao
import com.raddware.flaremap.core.data.people.storageFailures
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.koin.core.annotation.Single
import kotlin.time.Clock

/**
 * [SleepRepository] over the sleep tables. A failure of SQLite itself ([SQLiteException]) becomes [AppError.Storage]
 * (ARCH-03); anything else is a programming error and is not caught. Writes run on the [ApplicationScope] (MVI-11). A
 * night or nap is checked by [SleepRules], and for overlaps and the one-night-per-wake-day rule in the same
 * transaction that writes it.
 */
@Single
internal class RoomSleepRepository(
    private val dao: SleepDao,
    private val settings: PersonSettingDao,
    private val ids: IdGenerator,
    private val clock: Clock,
    private val applicationScope: ApplicationScope,
) : SleepRepository {
    override fun observeNights(personId: String, fromDay: Long, toDay: Long): Flow<Outcome<List<Night>>> =
        dao.observeNightChanges(personId)
            .map { _ -> dao.loadRange(personId, fromDay, toDay).toNightsOrNull().orStorage() }
            .storageFailures()

    override fun observeNaps(personId: String, fromDay: Long, toDay: Long): Flow<Outcome<List<Nap>>> =
        dao.observeNapChanges(personId)
            .map { _ -> Outcome.Success(dao.napsInRange(personId, fromDay, toDay).map { row -> row.toNap() }) }
            .storageFailures()

    override suspend fun prefill(personId: String, wakeDay: Long): Outcome<SleepPrefill> = write {
        val workDays = settings.workDaysOf(personId)
        if (!dao.personExists(personId)) return@write Outcome.Failure(AppError.NotFound)
        if (workDays is Outcome.Failure) return@write workDays
        val kind = (workDays as Outcome.Success).value?.let { SleepRules.dayKindOf(it, wakeDay) }
        val models = dao.latest(personId, kind?.storedName, SleepRules.SCHEDULE_NIGHTS)
            .map { it.toNightOrNull(emptyList()) }
        if (models.any { it == null }) {
            Outcome.Failure(AppError.Storage)
        } else {
            Outcome.Success(SleepRules.typicalSchedule(models.filterNotNull()))
        }
    }

    override suspend fun createNight(personId: String, details: NightDetails): Outcome<SleepSave<Night>> = write {
        val valid = SleepRules.validateNight(details, clock.now())
        val illnessFits = details.wokeForIllnessId == null || dao.illnessOwner(details.wokeForIllnessId) == personId
        val workDays = settings.workDaysOf(personId)
        when {
            !dao.personExists(personId) -> Outcome.Failure(AppError.NotFound)

            workDays is Outcome.Failure -> workDays

            valid == null || !illnessFits -> Outcome.Failure(AppError.Invalid)

            else -> {
                val kind = (workDays as Outcome.Success).value?.let { SleepRules.dayKindOf(it, valid.wakeDay) }
                dao.persistNight(valid.toRows(ids.next(), personId, kind?.storedName), isNew = true)
            }
        }
    }

    override suspend fun updateNight(nightId: String, details: NightDetails): Outcome<SleepSave<Night>> = write {
        val current = dao.nightById(nightId)
        val valid = SleepRules.validateNight(details, clock.now(), current?.wakeDay)
        val illnessFits = current != null &&
            (details.wokeForIllnessId == null || dao.illnessOwner(details.wokeForIllnessId) == current.personId)
        when {
            current == null -> Outcome.Failure(AppError.NotFound)
            valid == null || !illnessFits -> Outcome.Failure(AppError.Invalid)
            else -> dao.persistNight(valid.toRows(current.id, current.personId, current.dayKind), isNew = false)
        }
    }

    override suspend fun deleteNight(nightId: String): Outcome<Unit> = write {
        if (dao.deleteNight(nightId) == 0) Outcome.Failure(AppError.NotFound) else Outcome.Success(Unit)
    }

    override suspend fun createNap(personId: String, details: NapDetails): Outcome<SleepSave<Nap>> = write {
        val valid = SleepRules.validateNap(details, clock.now())
        when {
            !dao.personExists(personId) -> Outcome.Failure(AppError.NotFound)
            valid == null -> Outcome.Failure(AppError.Invalid)
            else -> dao.persistNap(valid.toRow(ids.next(), personId), isNew = true)
        }
    }

    override suspend fun updateNap(napId: String, details: NapDetails): Outcome<SleepSave<Nap>> = write {
        val current = dao.napById(napId)
        val valid = SleepRules.validateNap(details, clock.now(), current?.localDay)
        when {
            current == null -> Outcome.Failure(AppError.NotFound)
            valid == null -> Outcome.Failure(AppError.Invalid)
            else -> dao.persistNap(valid.toRow(current.id, current.personId), isNew = false)
        }
    }

    override suspend fun deleteNap(napId: String): Outcome<Unit> = write {
        if (dao.deleteNap(napId) == 0) Outcome.Failure(AppError.NotFound) else Outcome.Success(Unit)
    }

    private suspend fun <T> write(work: suspend () -> Outcome<T>): Outcome<T> = applicationScope.finish {
        try {
            work()
        } catch (_: SQLiteException) {
            Outcome.Failure(AppError.Storage)
        }
    }
}

private fun <T> List<T>?.orStorage(): Outcome<List<T>> =
    this?.let { Outcome.Success(it) } ?: Outcome.Failure(AppError.Storage)

private class NightRows(val night: NightEntity, val tags: List<NightTagEntity>)

private fun ValidNight.toRows(id: String, personId: String, dayKind: String?): NightRows = NightRows(
    NightEntity(
        id = id,
        personId = personId,
        bed = details.bed.toEpochMilliseconds(),
        wake = details.wake.toEpochMilliseconds(),
        zoneId = details.zoneId,
        wakeDay = wakeDay,
        quality = details.quality,
        wakings = details.wakings,
        wokeForIllnessId = details.wokeForIllnessId,
        dayKind = dayKind,
    ),
    details.tags.map { NightTagEntity(personId, id, it.storedName) },
)

private fun ValidNap.toRow(id: String, personId: String) = NapEntity(
    id = id,
    personId = personId,
    startTime = details.start.toEpochMilliseconds(),
    minutes = details.minutes,
    zoneId = details.zoneId,
    localDay = localDay,
)

private suspend fun PersonSettingDao.workDaysOf(personId: String): Outcome<Set<Weekday>?> =
    decoded(get(personId, WorkDaysCodec.KEY))

private suspend fun SleepDao.persistNight(rows: NightRows, isNew: Boolean): Outcome<SleepSave<Night>> {
    val conflict = if (isNew) saveNight(rows.night, rows.tags) else replaceNight(rows.night, rows.tags)
    val saved = LoadedNights(listOf(rows.night), rows.tags).toNightsOrNull()?.single()
    return when {
        conflict != null -> conflict.toSave()?.let { Outcome.Success(it) } ?: Outcome.Failure(AppError.Storage)
        saved == null -> Outcome.Failure(AppError.Storage)
        else -> Outcome.Success(SleepSave.Saved(saved))
    }
}

private suspend fun SleepDao.persistNap(row: NapEntity, isNew: Boolean): Outcome<SleepSave<Nap>> {
    val conflict = if (isNew) saveNap(row) else replaceNap(row)
    return Outcome.Success(conflict?.toSave() ?: SleepSave.Saved(row.toNap()))
}
