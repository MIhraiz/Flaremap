package com.raddware.flaremap.core.data.illnesses

import androidx.sqlite.SQLiteException
import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.ApplicationScope
import com.raddware.flaremap.core.common.IdGenerator
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.people.storageFailures
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.koin.core.annotation.Single
import kotlin.time.Clock

/**
 * [MetricRepository] over the `metric` table, with the failure and write behaviour of [RoomIllnessRepository].
 */
@Single
internal class RoomMetricRepository(
    private val dao: MetricDao,
    private val ids: IdGenerator,
    private val clock: Clock,
    private val applicationScope: ApplicationScope,
) : MetricRepository {
    override fun observeActive(illnessId: String): Flow<Outcome<List<Metric>>> = dao.observeActive(illnessId)
        .map { rows -> rows.toMetricsOutcome() }
        .storageFailures()

    override fun observeAll(illnessId: String): Flow<Outcome<List<Metric>>> = dao.observeAll(illnessId)
        .map { rows -> rows.toMetricsOutcome() }
        .storageFailures()

    override suspend fun metric(metricId: String): Outcome<Metric> = write {
        when (val row = dao.get(metricId)) {
            null -> Outcome.Failure(AppError.NotFound)
            else -> row.toMetricOrNull()?.let { Outcome.Success(it) } ?: Outcome.Failure(AppError.Storage)
        }
    }

    override suspend fun add(illnessId: String, details: MetricDetails): Outcome<Metric> {
        val valid = IllnessRules.validMetric(details) ?: return Outcome.Failure(AppError.Invalid)
        val row = valid.toEntity(ids.next(), personId = "", illnessId = illnessId, position = 0)
        return write { dao.addLast(row).toOutcome() }
    }

    override suspend fun update(metricId: String, details: MetricDetails): Outcome<Metric> {
        val valid = IllnessRules.validMetric(details) ?: return Outcome.Failure(AppError.Invalid)
        val newId = ids.next()
        val now = clock.now().toEpochMilliseconds()
        return write {
            when (val edit = dao.edit(metricId, valid, newId, now)) {
                MetricEdit.NotFound -> Outcome.Failure(AppError.NotFound)
                MetricEdit.Retired -> Outcome.Failure(AppError.Invalid)
                MetricEdit.Unreadable -> Outcome.Failure(AppError.Storage)
                is MetricEdit.Saved -> edit.metric.toOutcome()
            }
        }
    }

    override suspend fun remove(metricId: String): Outcome<Unit> {
        val now = clock.now().toEpochMilliseconds()
        return write { dao.retire(metricId, now).toOutcome() }
    }

    override suspend fun reorder(illnessId: String, metricIds: List<String>): Outcome<Unit> = write {
        when (dao.reorder(illnessId, metricIds)) {
            MetricReorder.Done -> Outcome.Success(Unit)
            MetricReorder.NotFound -> Outcome.Failure(AppError.NotFound)
            MetricReorder.Invalid -> Outcome.Failure(AppError.Invalid)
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

private fun MetricEntity?.toOutcome(): Outcome<Metric> = when (this) {
    null -> Outcome.Failure(AppError.NotFound)
    else -> toMetricOrNull()?.let { Outcome.Success(it) } ?: Outcome.Failure(AppError.Storage)
}

/** Every row as a model, or [AppError.Storage] when one cannot be read. */
private fun List<MetricEntity>.toMetricsOutcome(): Outcome<List<Metric>> {
    val metrics = mapNotNull { it.toMetricOrNull() }
    return if (metrics.size == size) Outcome.Success(metrics) else Outcome.Failure(AppError.Storage)
}
