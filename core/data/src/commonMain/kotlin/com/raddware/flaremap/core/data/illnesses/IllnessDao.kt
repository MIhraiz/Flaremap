package com.raddware.flaremap.core.data.illnesses

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Transaction
import kotlinx.coroutines.flow.Flow

/** The single statements on `illness`; [IllnessDao] adds the ones that need a transaction. */
internal interface IllnessQueries {
    @Query("SELECT * FROM illness WHERE person_id = :personId AND archived_at IS NULL ORDER BY position, id")
    fun observeActive(personId: String): Flow<List<IllnessEntity>>

    @Query(
        "SELECT * FROM illness WHERE person_id = :personId AND archived_at IS NOT NULL " +
            "ORDER BY archived_at DESC, id",
    )
    fun observeArchived(personId: String): Flow<List<IllnessEntity>>

    @Query("SELECT * FROM illness WHERE id = :id")
    fun observe(id: String): Flow<IllnessEntity?>

    @Query("SELECT EXISTS(SELECT 1 FROM person WHERE id = :id)")
    suspend fun personExists(id: String): Boolean

    @Query("SELECT COALESCE(MAX(position) + 1, 0) FROM illness WHERE person_id = :personId AND archived_at IS NULL")
    suspend fun nextPosition(personId: String): Int

    @Insert
    suspend fun insert(illness: IllnessEntity)

    /** The number of rows changed: 0 for an unknown id. */
    @Query("UPDATE illness SET name = :name, accent = :accent, shape = :shape WHERE id = :id")
    suspend fun updateDetails(id: String, name: String, accent: String, shape: String): Int

    /** Keeps the time of an earlier archiving. The number of rows matched: 0 for an unknown id. */
    @Query("UPDATE illness SET archived_at = COALESCE(archived_at, :at) WHERE id = :id")
    suspend fun archive(id: String, at: Long): Int

    /** Sends an archived illness to the end of its person's active ones; an active one is left. 0 for an unknown id. */
    @Query(
        "UPDATE illness SET archived_at = NULL, position = CASE WHEN archived_at IS NULL THEN position ELSE " +
            "(SELECT COALESCE(MAX(other.position) + 1, 0) FROM illness AS other " +
            "WHERE other.person_id = illness.person_id AND other.archived_at IS NULL) END WHERE id = :id",
    )
    suspend fun restore(id: String): Int

    @Query("SELECT id FROM illness WHERE person_id = :personId AND archived_at IS NULL")
    suspend fun activeIds(personId: String): List<String>

    @Query("UPDATE illness SET position = :position WHERE id = :id")
    suspend fun setPosition(id: String, position: Int)
}

@Dao
internal interface IllnessDao : IllnessQueries {
    @Insert
    suspend fun insertMetrics(metrics: List<MetricEntity>)

    /**
     * Adds [illness] after the person's active ones with its [metrics], in one transaction so a failure leaves
     * neither. `null` when there is no such person.
     */
    @Transaction
    suspend fun createWithMetrics(illness: IllnessEntity, metrics: List<MetricEntity>): IllnessEntity? {
        if (!personExists(illness.personId)) return null
        val placed = illness.copy(position = nextPosition(illness.personId))
        insert(placed)
        if (metrics.isNotEmpty()) insertMetrics(metrics)
        return placed
    }

    /** Puts the person's active illnesses in the order of [illnessIds] ([IllnessRules.isCompleteOrder]). */
    @Transaction
    suspend fun reorder(personId: String, illnessIds: List<String>): IllnessReorder = when {
        !personExists(personId) -> IllnessReorder.NotFound

        !IllnessRules.isCompleteOrder(activeIds(personId), illnessIds) -> IllnessReorder.Invalid

        else -> {
            illnessIds.forEachIndexed { index, id -> setPosition(id, index) }
            IllnessReorder.Done
        }
    }
}

/** What [IllnessDao.reorder] did. */
internal enum class IllnessReorder { Done, NotFound, Invalid }
