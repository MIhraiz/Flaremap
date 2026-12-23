package com.raddware.flaremap.core.testing

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.IdGenerator
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.illnesses.EditedMetric
import com.raddware.flaremap.core.data.illnesses.Illness
import com.raddware.flaremap.core.data.illnesses.IllnessDetails
import com.raddware.flaremap.core.data.illnesses.IllnessRepository
import com.raddware.flaremap.core.data.illnesses.IllnessRules
import com.raddware.flaremap.core.data.illnesses.Metric
import com.raddware.flaremap.core.data.illnesses.MetricDetails
import com.raddware.flaremap.core.data.illnesses.MetricSave
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * An [IllnessRepository] in memory for feature tests, applying the same [IllnessRules] as the real one. Its metrics
 * are read and changed through a [FakeMetricRepository] made over it. Pass [people] to make an unknown person
 * `AppError.NotFound` and to drop a deleted person's illnesses, as the real one does; without it every person id is
 * accepted and nothing is dropped. Set [failure] to make every later call fail with it, as storage would; a flow
 * collected while it is set emits it once and completes.
 */
public class FakeIllnessRepository(
    internal val ids: IdGenerator = SequentialIdGenerator("illness-"),
    internal val clock: Clock = TestClock(),
    private val people: FakePersonRepository? = null,
) : IllnessRepository {
    internal val stored = MutableStateFlow(FakeIllnessData())

    init {
        people?.onDeleted?.add { personId -> stored.value = stored.value.without(personId) }
    }

    /** Makes every later call fail with this error, until set back to `null`. */
    public var failure: AppError? = null

    /** Every illness stored now, active and archived, in the order they were made. */
    public val illnesses: List<Illness> get() = stored.value.illnesses

    /** Every metric stored now, retired ones too, in the order they were made. */
    public val metrics: List<Metric> get() = stored.value.metrics

    override fun observeActive(personId: String): Flow<Outcome<List<Illness>>> = orFailure(
        stored.map { data ->
            Outcome.Success(
                data.illnesses.filter { it.personId == personId && !it.isArchived }.sortedBy { it.position },
            )
        },
    )

    override fun observeArchived(personId: String): Flow<Outcome<List<Illness>>> = orFailure(
        stored.map { data ->
            val archived = data.illnesses.filter { it.personId == personId && it.isArchived }
            Outcome.Success(archived.sortedByDescending { it.archivedAt })
        },
    )

    override fun observe(illnessId: String): Flow<Outcome<Illness?>> = orFailure(
        stored.map { data -> data.illnesses.firstOrNull { it.id == illnessId } }
            .distinctUntilChanged()
            .map { Outcome.Success(it) },
    )

    override suspend fun create(
        personId: String,
        details: IllnessDetails,
        metrics: List<MetricDetails>,
        templateKey: String?,
    ): Outcome<MetricSave<Illness>> = unlessFailing {
        val name = IllnessRules.validName(details.name)
        val valid = metrics.map { IllnessRules.validMetric(it) }
        val repeated = IllnessRules.repeatedName(metrics.map { it.name })
        when {
            name == null || valid.any { it == null } -> Outcome.Failure(AppError.Invalid)

            repeated != null -> Outcome.Success(MetricSave.NameTaken(repeated))

            people != null && people.people.none { it.id == personId } -> Outcome.Failure(AppError.NotFound)

            else -> {
                val data = stored.value
                val illness = Illness(
                    id = ids.next(),
                    personId = personId,
                    name = name,
                    accent = details.accent,
                    shape = details.shape,
                    templateKey = templateKey,
                    position = data.nextIllnessPosition(personId),
                    archivedAt = null,
                    created = clock.now(),
                )
                val made = valid.filterNotNull().mapIndexed { index, metric ->
                    metric.toMetric(ids.next(), illness.id, position = index)
                }
                stored.value = FakeIllnessData(data.illnesses + illness, data.metrics + made)
                Outcome.Success(MetricSave.Saved(illness))
            }
        }
    }

    override suspend fun update(illnessId: String, details: IllnessDetails): Outcome<Unit> = unlessFailing {
        when (val name = IllnessRules.validName(details.name)) {
            null -> Outcome.Failure(AppError.Invalid)

            else -> changeIllness(illnessId) {
                it.copy(name = name, accent = details.accent, shape = details.shape)
            }
        }
    }

    override suspend fun saveEdits(
        illnessId: String,
        details: IllnessDetails,
        metrics: List<EditedMetric>,
    ): Outcome<MetricSave<Unit>> = unlessFailing {
        val data = stored.value
        val illness = data.illnesses.firstOrNull { it.id == illnessId }
        val name = IllnessRules.validName(details.name)
        val valid = metrics.map { edited ->
            IllnessRules.validMetric(edited.details)?.let { edited.copy(details = it) }
        }
        val active = data.metricsOf(illnessId).filterNot { it.isRetired }
        val repeated = IllnessRules.repeatedName(metrics.map { it.details.name })
        when {
            name == null || valid.any { it == null } -> Outcome.Failure(AppError.Invalid)

            illness == null -> Outcome.Failure(AppError.NotFound)

            illness.isArchived || !IllnessRules.isValidEdit(active.map { it.id }, metrics.mapNotNull { it.metricId }) ->
                Outcome.Failure(AppError.Invalid)

            repeated != null -> Outcome.Success(MetricSave.NameTaken(repeated))

            else -> {
                stored.value = data.edited(illness.copy(name = name, accent = details.accent, shape = details.shape))
                    .withMetricEdits(illnessId, valid.filterNotNull(), ids, clock.now())
                Outcome.Success(MetricSave.Saved(Unit))
            }
        }
    }

    override suspend fun archive(illnessId: String): Outcome<Unit> = unlessFailing {
        changeIllness(illnessId) { it.copy(archivedAt = it.archivedAt ?: clock.now()) }
    }

    override suspend fun restore(illnessId: String): Outcome<Unit> = unlessFailing {
        changeIllness(illnessId) {
            if (it.isArchived) {
                it.copy(archivedAt = null, position = stored.value.nextIllnessPosition(it.personId))
            } else {
                it
            }
        }
    }

    override suspend fun reorder(personId: String, illnessIds: List<String>): Outcome<Unit> = unlessFailing {
        val data = stored.value
        val active = data.illnesses.filter { it.personId == personId && !it.isArchived }
        when {
            people != null && people.people.none { it.id == personId } -> Outcome.Failure(AppError.NotFound)

            !IllnessRules.isCompleteOrder(active.map { it.id }, illnessIds) -> Outcome.Failure(AppError.Invalid)

            else -> {
                val positions = illnessIds.withIndex().associate { (index, id) -> id to index }
                stored.value = data.copy(
                    illnesses = data.illnesses.map { illness ->
                        positions[illness.id]?.let { illness.copy(position = it) } ?: illness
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

private fun FakeIllnessRepository.changeIllness(illnessId: String, edit: (Illness) -> Illness): Outcome<Unit> {
    val data = stored.value
    if (data.illnesses.none { it.id == illnessId }) return Outcome.Failure(AppError.NotFound)
    stored.value = data.copy(illnesses = data.illnesses.map { if (it.id == illnessId) edit(it) else it })
    return Outcome.Success(Unit)
}

/** What the fakes share: the illnesses and their metrics, swapped as one so a reader never sees half a change. */
internal data class FakeIllnessData(
    val illnesses: List<Illness> = emptyList(),
    val metrics: List<Metric> = emptyList(),
) {
    fun metricsOf(illnessId: String): List<Metric> =
        metrics.filter { it.illnessId == illnessId }.sortedWith(compareBy({ it.position }, { it.isRetired }, { it.id }))

    /** The names of the illness's active metrics but [exceptId]. */
    fun otherActiveNames(illnessId: String, exceptId: String?): List<String> =
        metrics.filter { it.illnessId == illnessId && !it.isRetired && it.id != exceptId }.map { it.name }

    /** These data once the person is deleted. */
    fun without(personId: String): FakeIllnessData {
        val kept = illnesses.filterNot { it.personId == personId }
        val keptIds = kept.map { it.id }.toSet()
        return FakeIllnessData(kept, metrics.filter { it.illnessId in keptIds })
    }

    fun edited(illness: Illness): FakeIllnessData =
        copy(illnesses = illnesses.map { if (it.id == illness.id) illness else it })

    /** These data after [edits] of the illness's metrics, as `IllnessRepository.saveEdits` makes them. */
    fun withMetricEdits(illnessId: String, edits: List<EditedMetric>, ids: IdGenerator, now: Instant): FakeIllnessData {
        val listed = edits.mapNotNull { it.metricId }.toSet()
        val replaced = mutableListOf<Metric>()
        val positions = mutableMapOf<String, Pair<Int, MetricDetails>>()
        edits.forEachIndexed { index, edited ->
            val current = metrics.firstOrNull { it.id == edited.metricId }
            when {
                current == null -> replaced += edited.details.toMetric(ids.next(), illnessId, index)

                IllnessRules.needsReplacement(current, edited.details) -> {
                    val replacement = edited.details.toMetric(ids.next(), illnessId, index)
                    replaced += replacement.copy(replacesMetricId = current.id)
                }

                else -> positions[current.id] = index to edited.details
            }
        }
        val replacedIds = replaced.mapNotNull { it.replacesMetricId }.toSet()
        val kept = metrics.map { metric ->
            val edit = positions[metric.id]
            when {
                metric.illnessId != illnessId || metric.isRetired -> metric

                edit != null -> metric.copy(
                    name = edit.second.name,
                    required = edit.second.required,
                    direction = edit.second.direction,
                    position = edit.first,
                )

                metric.id in replacedIds || metric.id !in listed -> metric.copy(retiredAt = now)

                else -> metric
            }
        }
        return copy(metrics = kept + replaced)
    }

    fun nextIllnessPosition(personId: String): Int =
        (illnesses.filter { it.personId == personId && !it.isArchived }.maxOfOrNull { it.position } ?: -1) + 1

    fun nextMetricPosition(illnessId: String): Int =
        (metrics.filter { it.illnessId == illnessId }.maxOfOrNull { it.position } ?: -1) + 1
}

internal fun MetricDetails.toMetric(id: String, illnessId: String, position: Int) = Metric(
    id = id,
    illnessId = illnessId,
    type = type,
    name = name,
    required = required,
    direction = direction,
    unit = unit,
    position = position,
    retiredAt = null,
    replacesMetricId = null,
)
