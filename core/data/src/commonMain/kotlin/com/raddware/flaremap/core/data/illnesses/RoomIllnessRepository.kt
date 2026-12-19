package com.raddware.flaremap.core.data.illnesses

import androidx.sqlite.SQLiteException
import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.ApplicationScope
import com.raddware.flaremap.core.common.IdGenerator
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.people.storageFailures
import com.raddware.flaremap.core.data.storedName
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.koin.core.annotation.Single
import kotlin.time.Clock

/**
 * [IllnessRepository] over the `illness` table. A failure of SQLite itself ([SQLiteException]) becomes
 * [AppError.Storage] (ARCH-03); anything else is a programming error and is not caught. Writes run on the
 * [ApplicationScope] (MVI-11).
 */
@Single
internal class RoomIllnessRepository(
    private val dao: IllnessDao,
    private val metricDao: MetricDao,
    private val ids: IdGenerator,
    private val clock: Clock,
    private val applicationScope: ApplicationScope,
) : IllnessRepository {
    override fun observeActive(personId: String): Flow<Outcome<List<Illness>>> = dao.observeActive(personId)
        .map { rows -> rows.toIllnessesOutcome() }
        .storageFailures()

    override fun observeArchived(personId: String): Flow<Outcome<List<Illness>>> = dao.observeArchived(personId)
        .map { rows -> rows.toIllnessesOutcome() }
        .storageFailures()

    override fun observe(illnessId: String): Flow<Outcome<Illness?>> = dao.observe(illnessId)
        .map { row ->
            when (row) {
                null -> Outcome.Success(null)
                else -> row.toIllnessOrNull()?.let { Outcome.Success(it) } ?: Outcome.Failure(AppError.Storage)
            }
        }
        .storageFailures()

    override suspend fun create(
        personId: String,
        details: IllnessDetails,
        metrics: List<MetricDetails>,
        templateKey: String?,
    ): Outcome<MetricSave<Illness>> {
        val name = IllnessRules.validName(details.name)
        val valid = metrics.map { IllnessRules.validMetric(it) }
        if (name == null || valid.any { it == null }) return Outcome.Failure(AppError.Invalid)
        val illness = IllnessEntity(
            id = ids.next(),
            personId = personId,
            name = name,
            accent = details.accent.storedName,
            shape = details.shape.storedName,
            templateKey = templateKey,
            position = 0,
            archivedAt = null,
            createdAt = clock.now().toEpochMilliseconds(),
        )
        val rows = valid.filterNotNull().mapIndexed { index, metric ->
            metric.toEntity(ids.next(), personId, illness.id, index)
        }
        // The metrics are all the illness will have, so nothing stored can repeat one of their names.
        val repeated = IllnessRules.repeatedName(metrics.map { it.name })
        return if (repeated == null) store(illness, rows) else Outcome.Success(MetricSave.NameTaken(repeated))
    }

    private suspend fun store(illness: IllnessEntity, rows: List<MetricEntity>): Outcome<MetricSave<Illness>> = write {
        when (val placed = dao.createWithMetrics(illness, rows)) {
            null -> Outcome.Failure(AppError.NotFound)

            else -> placed.toIllnessOrNull()?.let { Outcome.Success(MetricSave.Saved(it)) }
                ?: Outcome.Failure(AppError.Storage)
        }
    }

    override suspend fun update(illnessId: String, details: IllnessDetails): Outcome<Unit> {
        val name = IllnessRules.validName(details.name) ?: return Outcome.Failure(AppError.Invalid)
        return write {
            dao.updateDetails(illnessId, name, details.accent.storedName, details.shape.storedName).toOutcome()
        }
    }

    override suspend fun saveEdits(
        illnessId: String,
        details: IllnessDetails,
        metrics: List<EditedMetric>,
    ): Outcome<MetricSave<Unit>> {
        val name = IllnessRules.validName(details.name)
        val valid = metrics.map { edited ->
            IllnessRules.validMetric(edited.details)?.let { edited.copy(details = it) }
        }
        if (name == null || valid.any { it == null }) return Outcome.Failure(AppError.Invalid)
        val newIds = metrics.map { ids.next() }
        val now = clock.now().toEpochMilliseconds()
        return write {
            when (
                val saved =
                    metricDao.saveEdits(illnessId, details.copy(name = name), valid.filterNotNull(), newIds, now)
            ) {
                IllnessEditSave.Done -> Outcome.Success(MetricSave.Saved(Unit))
                is IllnessEditSave.NameTaken -> Outcome.Success(MetricSave.NameTaken(saved.name))
                IllnessEditSave.NotFound -> Outcome.Failure(AppError.NotFound)
                IllnessEditSave.Invalid -> Outcome.Failure(AppError.Invalid)
                IllnessEditSave.Unreadable -> Outcome.Failure(AppError.Storage)
            }
        }
    }

    override suspend fun archive(illnessId: String): Outcome<Unit> {
        val now = clock.now().toEpochMilliseconds()
        return write { dao.archive(illnessId, now).toOutcome() }
    }

    override suspend fun restore(illnessId: String): Outcome<Unit> = write { dao.restore(illnessId).toOutcome() }

    override suspend fun reorder(personId: String, illnessIds: List<String>): Outcome<Unit> = write {
        when (dao.reorder(personId, illnessIds)) {
            IllnessReorder.Done -> Outcome.Success(Unit)
            IllnessReorder.NotFound -> Outcome.Failure(AppError.NotFound)
            IllnessReorder.Invalid -> Outcome.Failure(AppError.Invalid)
        }
    }

    private suspend fun <T> write(work: suspend () -> Outcome<T>): Outcome<T> = applicationScope.finish {
        try {
            work()
        } catch (_: SQLiteException) {
            Outcome.Failure(AppError.Storage)
        }
    }
}

/** Every row as a model, or [AppError.Storage] when one cannot be read. */
private fun List<IllnessEntity>.toIllnessesOutcome(): Outcome<List<Illness>> {
    val illnesses = mapNotNull { it.toIllnessOrNull() }
    return if (illnesses.size == size) Outcome.Success(illnesses) else Outcome.Failure(AppError.Storage)
}

internal fun Int.toOutcome(): Outcome<Unit> =
    if (this == 0) Outcome.Failure(AppError.NotFound) else Outcome.Success(Unit)
