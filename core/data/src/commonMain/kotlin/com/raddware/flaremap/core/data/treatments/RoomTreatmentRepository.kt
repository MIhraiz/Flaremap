package com.raddware.flaremap.core.data.treatments

import androidx.sqlite.SQLiteException
import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.ApplicationScope
import com.raddware.flaremap.core.common.IdGenerator
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.checkin.CheckInRules
import com.raddware.flaremap.core.data.people.storageFailures
import com.raddware.flaremap.core.data.sleep.WorkDaysCodec
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.koin.core.annotation.Single
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * [TreatmentRepository] over the treatment tables. A failure of SQLite itself ([SQLiteException]) becomes
 * [AppError.Storage] (ARCH-03); anything else is a programming error and is not caught. Writes run on the
 * [ApplicationScope] (MVI-11). What can be saved is decided by [TreatmentRules].
 */
@Single
internal class RoomTreatmentRepository(
    private val dao: TreatmentDao,
    private val ids: IdGenerator,
    private val clock: Clock,
    private val applicationScope: ApplicationScope,
) : TreatmentRepository {
    override fun observe(personId: String): Flow<Outcome<List<Treatment>>> = dao.observeTreatmentChanges(personId)
        .map { _ -> dao.load(personId).toTreatmentsOrNull().orStorage() }
        .storageFailures()

    override fun observeDoses(personId: String, fromDay: Long, toDay: Long): Flow<Outcome<List<Dose>>> =
        dao.observeDoseChanges(personId)
            .map { _ ->
                val models = dao.dosesInRange(personId, fromDay, toDay).map { row -> row.toDoseOrNull() }
                if (models.any { it == null }) {
                    Outcome.Failure(AppError.Storage)
                } else {
                    Outcome.Success(
                        models.filterNotNull(),
                    )
                }
            }
            .storageFailures()

    override suspend fun create(personId: String, details: TreatmentDetails): Outcome<Treatment> =
        applicationScope.guarded {
            val valid = TreatmentRules.validate(details)
            when {
                !dao.personExists(personId) -> Outcome.Failure(AppError.NotFound)
                valid == null || !dao.ownsAll(personId, valid.details.illnessIds) -> Outcome.Failure(AppError.Invalid)
                else -> dao.persist(valid.toRows(ids.next(), personId), isNew = true)
            }
        }

    override suspend fun update(treatmentId: String, details: TreatmentDetails): Outcome<Treatment> =
        applicationScope.guarded {
            val current = dao.treatmentById(treatmentId)
            val valid = TreatmentRules.validate(details)
            when {
                current == null -> Outcome.Failure(AppError.NotFound)

                valid == null || !dao.ownsAll(current.personId, valid.details.illnessIds) ->
                    Outcome.Failure(AppError.Invalid)

                else -> dao.persist(valid.toRows(current.id, current.personId), isNew = false)
            }
        }

    override suspend fun delete(treatmentId: String): Outcome<Unit> = applicationScope.guarded {
        if (dao.deleteTreatment(treatmentId) == 0) Outcome.Failure(AppError.NotFound) else Outcome.Success(Unit)
    }

    override suspend fun doseCount(treatmentId: String): Outcome<Int> = applicationScope.guarded {
        val exists = dao.treatmentById(treatmentId) != null
        if (exists) Outcome.Success(dao.doseCount(treatmentId)) else Outcome.Failure(AppError.NotFound)
    }

    override suspend fun mark(
        treatmentId: String,
        day: Long,
        minute: Int,
        status: DoseStatus,
        zoneId: String,
    ): Outcome<Dose> = applicationScope.guarded {
        val treatment = dao.loadOne(treatmentId).toTreatmentsOrNull()?.firstOrNull()
        val today = CheckInRules.localDay(clock.now(), zoneId)
        val scheduled = treatment != null && TreatmentRules.hasDose(treatment, day, minute)
        val fits = scheduled && today != null && TreatmentRules.dayAllowed(day, today)
        when {
            dao.treatmentById(treatmentId) == null -> Outcome.Failure(AppError.NotFound)

            treatment == null -> Outcome.Failure(AppError.Storage)

            !fits -> Outcome.Failure(AppError.Invalid)

            else -> {
                val row = DoseEntity(
                    ids.next(), treatment.personId, treatmentId, day, minute, status.storedName,
                    clock.now().toEpochMilliseconds(), zoneId, null,
                )
                dao.mark(row).toDoseOrNull()?.let { Outcome.Success(it) } ?: Outcome.Failure(AppError.Storage)
            }
        }
    }

    override suspend fun logAsNeeded(
        treatmentId: String,
        at: Instant,
        zoneId: String,
        reason: String?,
    ): Outcome<Dose> = applicationScope.guarded {
        val treatment = dao.loadOne(treatmentId).toTreatmentsOrNull()?.firstOrNull()
        val day = CheckInRules.localDay(at, zoneId)
        val today = CheckInRules.localDay(clock.now(), zoneId)
        val text = TreatmentRules.cleanReason(reason)
        val fits = asNeededFits(treatment, day, today, text)
        when {
            dao.treatmentById(treatmentId) == null -> Outcome.Failure(AppError.NotFound)

            treatment == null -> Outcome.Failure(AppError.Storage)

            !fits || day == null -> Outcome.Failure(AppError.Invalid)

            else -> {
                val row = DoseEntity(
                    ids.next(), treatment.personId, treatmentId, day, null, DoseStatus.Taken.storedName,
                    at.toEpochMilliseconds(), zoneId, text,
                )
                dao.insertDose(row)
                row.toDoseOrNull()?.let { Outcome.Success(it) } ?: Outcome.Failure(AppError.Storage)
            }
        }
    }

    override suspend fun deleteDose(doseId: String): Outcome<Unit> = applicationScope.guarded {
        if (dao.deleteDose(doseId) == 0) Outcome.Failure(AppError.NotFound) else Outcome.Success(Unit)
    }

    override suspend fun isMarked(treatmentId: String, day: Long, minute: Int): Outcome<Boolean> =
        applicationScope.guarded {
            if (dao.treatmentById(treatmentId) == null) {
                Outcome.Failure(AppError.NotFound)
            } else {
                Outcome.Success(dao.scheduledDose(treatmentId, day, minute) != null)
            }
        }

    override suspend fun next(personId: String, zoneId: String): Outcome<List<ScheduledDose>> =
        applicationScope.guarded {
            val now = clock.now()
            val day = CheckInRules.localDay(now, zoneId)
            when {
                !dao.personExists(personId) -> Outcome.Failure(AppError.NotFound)

                day == null -> Outcome.Failure(AppError.Invalid)

                else -> {
                    val read = dao.loadWithDoses(personId, day)
                    val treatments = read.loaded.toTreatmentsOrNull()
                    val doses = read.doses.map { it.toDoseOrNull() }
                    if (treatments == null || doses.any { it == null }) {
                        Outcome.Failure(AppError.Storage)
                    } else {
                        Outcome.Success(TreatmentRules.next(treatments, doses.filterNotNull(), now, zoneId))
                    }
                }
            }
        }
}

private class TreatmentRows(
    val treatment: TreatmentEntity,
    val times: List<TreatmentTimeEntity>,
    val links: List<TreatmentIllnessEntity>,
)

private fun <T> List<T>?.orStorage(): Outcome<List<T>> =
    this?.let { Outcome.Success(it) } ?: Outcome.Failure(AppError.Storage)

private suspend fun TreatmentDao.ownsAll(personId: String, illnessIds: List<String>) =
    illnessIds.all { illnessOwner(it) == personId }

private suspend fun TreatmentDao.persist(rows: TreatmentRows, isNew: Boolean): Outcome<Treatment> {
    if (isNew) save(rows.treatment, rows.times, rows.links) else replace(rows.treatment, rows.times, rows.links)
    val saved = rows.treatment.toTreatmentOrNull(rows.times, rows.links)
    return if (saved == null) Outcome.Failure(AppError.Storage) else Outcome.Success(saved)
}

private fun ValidTreatment.toRows(id: String, personId: String): TreatmentRows = TreatmentRows(
    TreatmentEntity(
        id = id,
        personId = personId,
        name = details.name,
        kind = details.kind.storedName,
        doseNote = details.doseNote,
        asNeeded = details.asNeeded,
        weekdays = WorkDaysCodec.encode(details.weekdays),
        startDay = details.startDay,
        stopDay = details.stopDay,
        reminderOn = details.reminderOn,
    ),
    details.times.map { TreatmentTimeEntity(personId, id, it) },
    details.illnessIds.map { TreatmentIllnessEntity(personId, id, it) },
)

private suspend fun <T> ApplicationScope.guarded(work: suspend () -> Outcome<T>): Outcome<T> = finish {
    try {
        work()
    } catch (_: SQLiteException) {
        Outcome.Failure(AppError.Storage)
    }
}

private fun asNeededFits(treatment: Treatment?, day: Long?, today: Long?, reason: String?): Boolean =
    treatment != null && treatment.asNeeded && day != null && today != null &&
        TreatmentRules.dayAllowed(day, today) && TreatmentRules.runsOn(treatment, day) &&
        (reason?.length ?: 0) <= TreatmentRules.MAX_REASON
