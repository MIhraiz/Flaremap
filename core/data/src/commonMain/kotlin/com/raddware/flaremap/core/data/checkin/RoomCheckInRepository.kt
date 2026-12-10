package com.raddware.flaremap.core.data.checkin

import androidx.sqlite.SQLiteException
import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.ApplicationScope
import com.raddware.flaremap.core.common.IdGenerator
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.illnesses.Illness
import com.raddware.flaremap.core.data.illnesses.Metric
import com.raddware.flaremap.core.data.illnesses.toIllnessOrNull
import com.raddware.flaremap.core.data.illnesses.toMetricOrNull
import com.raddware.flaremap.core.data.people.storageFailures
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.koin.core.annotation.Single
import kotlin.time.Clock

/**
 * [CheckInRepository] over the check-in tables. A failure of SQLite itself ([SQLiteException]) becomes
 * [AppError.Storage] (ARCH-03); anything else is a programming error and is not caught. Writes run on the
 * [ApplicationScope] (MVI-11). A sheet is checked by [CheckInRules] against the person's illnesses and metrics read
 * just before it is written: a new sheet may use only active illnesses, an edit any of them.
 */
@Single
internal class RoomCheckInRepository(
    private val dao: CheckInDao,
    private val ids: IdGenerator,
    private val clock: Clock,
    private val applicationScope: ApplicationScope,
    private val afterWrite: EntryWriteListener,
    private val transactions: TransactionRunner,
) : CheckInRepository {
    override fun observeDay(personId: String, epochDay: Long): Flow<Outcome<List<CheckIn>>> =
        observeRange(personId, epochDay, epochDay)

    override fun observeRange(personId: String, fromDay: Long, toDay: Long): Flow<Outcome<List<CheckIn>>> =
        dao.observeRange(personId, fromDay, toDay)
            .map { dao.loadRange(personId, fromDay, toDay).toOutcome() }
            .storageFailures()

    override fun observe(checkInId: String): Flow<Outcome<CheckIn?>> = dao.observe(checkInId)
        .map { row ->
            when (row) {
                null -> Outcome.Success(null)
                else -> dao.loadSheet(row.id).toOutcome().mapSingle()
            }
        }
        .storageFailures()

    override suspend fun lastEntry(personId: String, illnessId: String): Outcome<IllnessEntry?> = write {
        val row = dao.latestFor(personId, illnessId, clock.now().toEpochMilliseconds())
        when (val sheet = row?.let { dao.loadSheet(it.id).toOutcome() }) {
            null -> Outcome.Success(null)

            is Outcome.Failure -> sheet

            is Outcome.Success -> {
                val retired = dao.metricsOf(personId).filter { it.retiredAt != null }.map { it.id }.toSet()
                val entry = sheet.value.single().entries.firstOrNull { it.illnessId == illnessId }
                Outcome.Success(entry?.copy(readings = entry.readings.filterNot { it.metricId in retired }))
            }
        }
    }

    override suspend fun entryOn(personId: String, illnessId: String, epochDay: Long): Outcome<CheckIn?> = write {
        val entry = dao.entriesOn(personId, illnessId, epochDay).firstOrNull()
        if (entry == null) Outcome.Success(null) else dao.loadSheet(entry.checkInId).toOutcome().mapSingle()
    }

    override suspend fun create(personId: String, details: CheckInDetails): Outcome<CheckInSave> = write {
        if (!dao.personExists(personId)) return@write Outcome.Failure(AppError.NotFound)
        val context = dao.context(personId)
        val valid = context?.let { validate(details, it, activeOnly = true, keep = emptySet(), previousDay = null) }
        when {
            context == null -> Outcome.Failure(AppError.Storage)

            valid == null -> Outcome.Failure(AppError.Invalid)

            else -> {
                val now = clock.now().toEpochMilliseconds()
                val id = ids.next()
                val row = valid.toRow(id, personId, createdAt = now, updatedAt = now)
                val rows = rowsOf(personId, id, valid.localDay, valid.details.entries, ids::next)
                transactions.run {
                    val taken = dao.entryTakenBy(personId, valid, exceptCheckInId = id)
                    if (taken != null) return@run Outcome.Success(taken)
                    dao.save(row, rows)
                    val saved = row.toCheckInOrNull(rows)?.let { Outcome.Success(CheckInSave.Saved(it)) }
                        ?: Outcome.Failure(AppError.Storage)
                    saved.afterWrite(personId, valid.details.entries.map { it.illnessId }.toSet(), valid.details.zoneId)
                }
            }
        }
    }

    override suspend fun update(checkInId: String, details: CheckInDetails): Outcome<CheckInSave> = write {
        val loaded = dao.loadSheet(checkInId)
        val current = loaded.sheets.firstOrNull() ?: return@write Outcome.Failure(AppError.NotFound)
        val before = loaded.toOutcome()
        val context = dao.context(current.personId)
        val sheet = (before as? Outcome.Success)?.value?.single()
        val valid = if (sheet != null && context != null) {
            val keep = sheet.entries.flatMap { entry -> entry.readings.map { it.metricId } }.toSet()
            validate(details, context, activeOnly = false, keep = keep, previousDay = current.localDay)
        } else {
            null
        }
        when {
            sheet == null || context == null -> Outcome.Failure(AppError.Storage)

            valid == null -> Outcome.Failure(AppError.Invalid)

            else -> {
                val row =
                    valid.toRow(current.id, current.personId, current.createdAt, clock.now().toEpochMilliseconds())
                val rows = rowsOf(current.personId, current.id, valid.localDay, valid.details.entries, ids::next)
                transactions.run {
                    val taken = dao.entryTakenBy(current.personId, valid, exceptCheckInId = current.id)
                    if (taken != null) return@run Outcome.Success(taken)
                    when (dao.replace(row, rows)) {
                        0 -> Outcome.Failure(AppError.NotFound)

                        else -> {
                            val saved = row.toCheckInOrNull(rows)?.let { Outcome.Success(CheckInSave.Saved(it)) }
                                ?: Outcome.Failure(AppError.Storage)
                            val illnesses =
                                sheet.entries.map { it.illnessId } + valid.details.entries.map { it.illnessId }
                            saved.afterWrite(current.personId, illnesses.toSet(), valid.details.zoneId)
                        }
                    }
                }
            }
        }
    }

    override suspend fun delete(checkInId: String): Outcome<Unit> = write {
        val current = dao.get(checkInId)
        val illnesses = dao.entriesOfSheet(checkInId).map { it.illnessId }.toSet()
        transactions.run {
            when (dao.deleteSheet(checkInId)) {
                0 -> Outcome.Failure(AppError.NotFound)

                else -> Outcome.Success(Unit)
                    .afterWrite(current?.personId.orEmpty(), illnesses, current?.zoneId.orEmpty())
            }
        }
    }

    /** Runs the update of what is computed from entries after [this] write succeeded; its failure is the result. */
    private suspend fun <T> Outcome<T>.afterWrite(
        personId: String,
        illnessIds: Set<String>,
        zoneId: String,
    ): Outcome<T> = when (this) {
        is Outcome.Failure -> this

        is Outcome.Success -> when (val done = afterWrite.entriesChanged(personId, illnessIds, zoneId)) {
            is Outcome.Failure -> done
            is Outcome.Success -> this
        }
    }

    private fun validate(
        details: CheckInDetails,
        context: Context,
        activeOnly: Boolean,
        keep: Set<String>,
        previousDay: Long?,
    ): ValidCheckIn? {
        val metricsByIllness = context.illnesses
            .filter { !(activeOnly && it.isArchived) }
            .associate { illness -> illness.id to context.metrics.filter { it.illnessId == illness.id } }
        return CheckInRules.validate(details, clock.now(), metricsByIllness, keep, previousDay)
    }

    private suspend fun <T> write(work: suspend () -> Outcome<T>): Outcome<T> = applicationScope.finish {
        try {
            work()
        } catch (_: SQLiteException) {
            Outcome.Failure(AppError.Storage)
        }
    }
}

/** The refusal for the first illness of [valid] that has an entry that day in a sheet other than the excepted one. */
private suspend fun CheckInDao.entryTakenBy(
    personId: String,
    valid: ValidCheckIn,
    exceptCheckInId: String,
): CheckInSave.EntryTaken? = valid.details.entries.firstNotNullOfOrNull { entry ->
    entriesOn(personId, entry.illnessId, valid.localDay).firstOrNull { it.checkInId != exceptCheckInId }
        ?.let { CheckInSave.EntryTaken(entry.illnessId, valid.localDay, it.checkInId) }
}

/** What a sheet is checked against: the person's illnesses and all their metrics. */
private class Context(val illnesses: List<Illness>, val metrics: List<Metric>)

/** The person's illnesses and metrics as models, or `null` when a stored key cannot be read. */
private suspend fun CheckInDao.context(personId: String): Context? {
    val illnesses = illnessesOf(personId).map { it.toIllnessOrNull() }
    val metrics = metricsOf(personId).map { it.toMetricOrNull() }
    return if (illnesses.any { it == null } || metrics.any { it == null }) {
        null
    } else {
        Context(illnesses.filterNotNull(), metrics.filterNotNull())
    }
}

/** The sheets with everything below them, or [AppError.Storage] when a stored key cannot be read. */
private fun LoadedSheets.toOutcome(): Outcome<List<CheckIn>> {
    val models = sheets.map { it.toCheckInOrNull(rows) }
    return if (models.any { it == null }) Outcome.Failure(AppError.Storage) else Outcome.Success(models.filterNotNull())
}

private fun Outcome<List<CheckIn>>.mapSingle(): Outcome<CheckIn?> = when (this) {
    is Outcome.Success -> Outcome.Success(value.single())
    is Outcome.Failure -> this
}

private fun ValidCheckIn.toRow(id: String, personId: String, createdAt: Long, updatedAt: Long) = CheckInEntity(
    id = id,
    personId = personId,
    time = details.time.toEpochMilliseconds(),
    zoneId = details.zoneId,
    localDay = localDay,
    note = details.note,
    travel = details.travel,
    stress = details.stress,
    createdAt = createdAt,
    updatedAt = updatedAt,
)
