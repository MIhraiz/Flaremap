package com.raddware.flaremap.core.data.illnesses

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Update
import com.raddware.flaremap.core.data.storedName
import kotlinx.coroutines.flow.Flow

/** What [MetricDao.edit] did. */
internal sealed interface MetricEdit {
    data object NotFound : MetricEdit

    data object Retired : MetricEdit

    /** A stored key names no known entry, so the rule cannot be applied. */
    data object Unreadable : MetricEdit

    data class Saved(val metric: MetricEntity) : MetricEdit
}

/** What [MetricDao.saveEdits] did. */
internal enum class IllnessEditSave { Done, NotFound, Invalid, Unreadable }

/** What [MetricDao.reorder] did. */
internal enum class MetricReorder { Done, NotFound, Invalid }

/** The single statements on `metric`; [MetricDao] adds the ones that need a transaction. */
internal interface MetricQueries {
    @Query("SELECT * FROM metric WHERE illness_id = :illnessId AND retired_at IS NULL ORDER BY position, id")
    fun observeActive(illnessId: String): Flow<List<MetricEntity>>

    /** A replacement shares the position of the metric it replaces: active before retired, then by id. */
    @Query("SELECT * FROM metric WHERE illness_id = :illnessId ORDER BY position, retired_at IS NOT NULL, id")
    fun observeAll(illnessId: String): Flow<List<MetricEntity>>

    @Query("SELECT * FROM metric WHERE id = :id")
    suspend fun get(id: String): MetricEntity?

    /** The person the illness belongs to, `null` when there is no such illness. */
    @Query("SELECT person_id FROM illness WHERE id = :id")
    suspend fun illnessOwner(id: String): String?

    /** After every metric of the illness, retired ones too. */
    @Query("SELECT COALESCE(MAX(position) + 1, 0) FROM metric WHERE illness_id = :illnessId")
    suspend fun nextPosition(illnessId: String): Int

    @Query("SELECT id FROM metric WHERE illness_id = :illnessId AND retired_at IS NULL")
    suspend fun activeIds(illnessId: String): List<String>

    @Insert
    suspend fun insert(metric: MetricEntity)

    /** The number of rows changed: 0 for an unknown id. */
    @Update
    suspend fun update(metric: MetricEntity): Int

    /** Keeps the time of an earlier retirement. The number of rows matched: 0 for an unknown id. */
    @Query("UPDATE metric SET retired_at = COALESCE(retired_at, :at) WHERE id = :id")
    suspend fun retire(id: String, at: Long): Int

    /** Whether the illness is archived; `false` for an unknown one too. */
    @Query("SELECT EXISTS(SELECT 1 FROM illness WHERE id = :id AND archived_at IS NOT NULL)")
    suspend fun illnessArchived(id: String): Boolean

    @Query("UPDATE illness SET name = :name, accent = :accent, shape = :shape WHERE id = :id")
    suspend fun updateIllnessDetails(id: String, name: String, accent: String, shape: String): Int
}

@Dao
internal interface MetricDao : MetricQueries {
    /**
     * Adds [metric] after the illness's others, in one transaction, owned by the illness's person whatever its
     * `personId` says. `null` when there is no such illness.
     */
    @Transaction
    suspend fun addLast(metric: MetricEntity): MetricEntity? {
        val owner = illnessOwner(metric.illnessId) ?: return null
        val placed = metric.copy(personId = owner, position = nextPosition(metric.illnessId))
        insert(placed)
        return placed
    }

    /**
     * Saves [details] (through [IllnessRules.validMetric]) over the metric: in place, or by retiring it at [now] and
     * adding one with the id [newId] in its place ([IllnessRules.needsReplacement]).
     */
    @Transaction
    suspend fun edit(metricId: String, details: MetricDetails, newId: String, now: Long): MetricEdit {
        val current = get(metricId)
        val model = current?.toMetricOrNull()
        return when {
            current == null -> MetricEdit.NotFound

            model == null -> MetricEdit.Unreadable

            model.isRetired -> MetricEdit.Retired

            IllnessRules.needsReplacement(model, details) -> {
                retire(metricId, now)
                val replacement = details.toEntity(
                    id = newId,
                    personId = current.personId,
                    illnessId = current.illnessId,
                    position = current.position,
                    replacesMetricId = metricId,
                )
                insert(replacement)
                MetricEdit.Saved(replacement)
            }

            else -> {
                val changed = current.copy(
                    name = details.name,
                    required = details.required,
                    direction = details.direction.storedName,
                )
                update(changed)
                MetricEdit.Saved(changed)
            }
        }
    }

    /**
     * Saves an edit of the illness in one transaction ([IllnessRepository.saveEdits]): the details, then [metrics]
     * (each already through [IllnessRules.validMetric]) in their order, each listed one saved over its metric as
     * [edit] does, each new one added with its id from [newIds] (one per metric, by index), and every active metric
     * not listed retired at [now]. Everything is checked before the first write, so a refusal writes nothing.
     */
    @Transaction
    suspend fun saveEdits(
        illnessId: String,
        details: IllnessDetails,
        metrics: List<EditedMetric>,
        newIds: List<String>,
        now: Long,
    ): IllnessEditSave {
        val owner = illnessOwner(illnessId)
        val listed = metrics.mapNotNull { it.metricId }
        val current = listed.associateWith { id -> get(id) }
        val result = when {
            owner == null -> IllnessEditSave.NotFound

            illnessArchived(illnessId) || !IllnessRules.isValidEdit(activeIds(illnessId), listed) ->
                IllnessEditSave.Invalid

            current.values.any { it?.toMetricOrNull() == null } -> IllnessEditSave.Unreadable

            else -> IllnessEditSave.Done
        }
        if (result == IllnessEditSave.Done && owner != null) {
            updateIllnessDetails(illnessId, details.name, details.accent.storedName, details.shape.storedName)
            activeIds(illnessId).filterNot { it in listed }.forEach { retire(it, now) }
            metrics.forEachIndexed { index, edited ->
                val row = edited.metricId?.let { current[it] }
                writeEdited(row, edited.details, MetricPlace(newIds[index], owner, illnessId, index), now)
            }
        }
        return result
    }

    /** Puts the illness's active metrics in the order of [metricIds] ([IllnessRules.isCompleteOrder]). */
    @Transaction
    suspend fun reorder(illnessId: String, metricIds: List<String>): MetricReorder = when {
        illnessOwner(illnessId) == null -> MetricReorder.NotFound

        !IllnessRules.isCompleteOrder(activeIds(illnessId), metricIds) -> MetricReorder.Invalid

        else -> {
            metricIds.forEachIndexed { index, id -> get(id)?.let { update(it.copy(position = index)) } }
            MetricReorder.Done
        }
    }
}

/** Where a saved metric goes: the id it gets if it is new or replaced, its person, its illness and its position. */
private class MetricPlace(val newId: String, val personId: String, val illnessId: String, val position: Int)

/** Adds [details] at [place] when [row] is `null`; otherwise saves them over [row] as [MetricDao.edit] does. */
private suspend fun MetricDao.writeEdited(row: MetricEntity?, details: MetricDetails, place: MetricPlace, now: Long) {
    val model = row?.toMetricOrNull()
    when {
        row == null || model == null ->
            insert(details.toEntity(place.newId, place.personId, place.illnessId, place.position))

        IllnessRules.needsReplacement(model, details) -> {
            retire(row.id, now)
            val replacement = details.toEntity(place.newId, place.personId, place.illnessId, place.position, row.id)
            insert(replacement)
        }

        else -> update(
            row.copy(
                name = details.name,
                required = details.required,
                direction = details.direction.storedName,
                position = place.position,
            ),
        )
    }
}
