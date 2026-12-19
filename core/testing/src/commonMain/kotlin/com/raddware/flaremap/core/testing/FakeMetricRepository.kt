package com.raddware.flaremap.core.testing

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.illnesses.IllnessRules
import com.raddware.flaremap.core.data.illnesses.Metric
import com.raddware.flaremap.core.data.illnesses.MetricDetails
import com.raddware.flaremap.core.data.illnesses.MetricRepository
import com.raddware.flaremap.core.data.illnesses.MetricSave
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

/**
 * A [MetricRepository] in memory over the metrics of a [FakeIllnessRepository], applying the same [IllnessRules] as
 * the real one. Set [failure] to make every later call fail with it, as storage would; a flow collected while it is
 * set emits it once and completes.
 */
public class FakeMetricRepository(private val illnesses: FakeIllnessRepository) : MetricRepository {
    private val stored get() = illnesses.stored

    /** Makes every later call fail with this error, until set back to `null`. */
    public var failure: AppError? = null

    override fun observeActive(illnessId: String): Flow<Outcome<List<Metric>>> = orFailure(
        stored.map { data -> Outcome.Success(data.metricsOf(illnessId).filterNot { it.isRetired }) },
    )

    override fun observeAll(illnessId: String): Flow<Outcome<List<Metric>>> = orFailure(
        stored.map { data -> Outcome.Success(data.metricsOf(illnessId)) },
    )

    override suspend fun metric(metricId: String): Outcome<Metric> = unlessFailing {
        stored.value.metrics.firstOrNull { it.id == metricId }?.let { Outcome.Success(it) }
            ?: Outcome.Failure(AppError.NotFound)
    }

    override suspend fun add(illnessId: String, details: MetricDetails): Outcome<MetricSave<Metric>> = unlessFailing {
        val valid = IllnessRules.validMetric(details)
        val data = stored.value
        when {
            valid == null -> Outcome.Failure(AppError.Invalid)

            data.illnesses.none { it.id == illnessId } -> Outcome.Failure(AppError.NotFound)

            IllnessRules.isNameTaken(valid.name, data.otherActiveNames(illnessId, exceptId = null)) ->
                Outcome.Success(MetricSave.NameTaken(valid.name))

            else -> {
                val position = data.nextMetricPosition(illnessId)
                val metric = valid.toMetric(illnesses.ids.next(), illnessId, position)
                stored.value = data.copy(metrics = data.metrics + metric)
                Outcome.Success(MetricSave.Saved(metric))
            }
        }
    }

    override suspend fun update(metricId: String, details: MetricDetails): Outcome<MetricSave<Metric>> = unlessFailing {
        val data = stored.value
        val current = data.metrics.firstOrNull { it.id == metricId }
        val valid = IllnessRules.validMetric(details)
        when {
            current == null -> Outcome.Failure(AppError.NotFound)

            valid == null || current.isRetired -> Outcome.Failure(AppError.Invalid)

            IllnessRules.isNameTaken(valid.name, data.otherActiveNames(current.illnessId, exceptId = metricId)) ->
                Outcome.Success(MetricSave.NameTaken(valid.name))

            IllnessRules.needsReplacement(current, valid) -> {
                val replacement = valid.toMetric(illnesses.ids.next(), current.illnessId, current.position)
                    .copy(replacesMetricId = current.id)
                val retired = current.copy(retiredAt = illnesses.clock.now())
                val others = data.metrics.map { if (it.id == metricId) retired else it }
                stored.value = data.copy(metrics = others + replacement)
                Outcome.Success(MetricSave.Saved(replacement))
            }

            else -> {
                val changed = current.copy(name = valid.name, required = valid.required, direction = valid.direction)
                stored.value = data.copy(metrics = data.metrics.map { if (it.id == metricId) changed else it })
                Outcome.Success(MetricSave.Saved(changed))
            }
        }
    }

    override suspend fun remove(metricId: String): Outcome<Unit> = unlessFailing {
        val data = stored.value
        if (data.metrics.none { it.id == metricId }) return@unlessFailing Outcome.Failure(AppError.NotFound)
        val now = illnesses.clock.now()
        stored.value = data.copy(
            metrics = data.metrics.map { if (it.id == metricId) it.copy(retiredAt = it.retiredAt ?: now) else it },
        )
        Outcome.Success(Unit)
    }

    override suspend fun reorder(illnessId: String, metricIds: List<String>): Outcome<Unit> = unlessFailing {
        val data = stored.value
        val active = data.metricsOf(illnessId).filterNot { it.isRetired }
        when {
            data.illnesses.none { it.id == illnessId } -> Outcome.Failure(AppError.NotFound)

            !IllnessRules.isCompleteOrder(active.map { it.id }, metricIds) -> Outcome.Failure(AppError.Invalid)

            else -> {
                val positions = metricIds.withIndex().associate { (index, id) -> id to index }
                stored.value = data.copy(
                    metrics = data.metrics.map { metric ->
                        positions[metric.id]?.let { metric.copy(position = it) } ?: metric
                    },
                )
                Outcome.Success(Unit)
            }
        }
    }

    /** The set [failure], else what [work] returns. */
    private inline fun <T> unlessFailing(work: () -> Outcome<T>): Outcome<T> =
        failure?.let { Outcome.Failure(it) } ?: work()

    private fun <T> orFailure(values: Flow<Outcome<T>>): Flow<Outcome<T>> = flow {
        val error = failure
        if (error != null) emit(Outcome.Failure(error)) else emitAll(values)
    }
}
