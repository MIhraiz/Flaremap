package com.raddware.flaremap.core.data.trackers

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Update
import kotlinx.coroutines.flow.Flow

@Dao
internal interface TrackerDao {
    @Query("SELECT tracker_key FROM tracker_switch WHERE person_id = :personId AND enabled = 1 ORDER BY tracker_key")
    fun observeEnabled(personId: String): Flow<List<String>>

    /** Writes all the switches in one transaction (Room runs a list insert as one). */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putSwitches(switches: List<TrackerSwitchEntity>)

    @Query(
        "SELECT * FROM tracker_entry WHERE person_id = :personId AND local_day BETWEEN :fromDay AND :toDay " +
            "ORDER BY time, id",
    )
    fun observeEntries(personId: String, fromDay: Long, toDay: Long): Flow<List<TrackerEntryEntity>>

    @Insert
    suspend fun insert(entry: TrackerEntryEntity)

    @Query("SELECT * FROM tracker_entry WHERE id = :id")
    suspend fun get(id: String): TrackerEntryEntity?

    /** The number of rows changed: 0 for an unknown id. */
    @Update
    suspend fun update(entry: TrackerEntryEntity): Int

    @Query("DELETE FROM tracker_entry WHERE id = :id")
    suspend fun delete(id: String): Int

    @Query("SELECT EXISTS(SELECT 1 FROM person WHERE id = :id)")
    suspend fun personExists(id: String): Boolean

    /** The owner of a meal, or `null` when there is no such meal. */
    @Query("SELECT person_id FROM meal WHERE id = :id")
    suspend fun mealOwner(id: String): String?

    /** The owner of a sheet, or `null` when there is no such sheet. */
    @Query("SELECT person_id FROM check_in WHERE id = :id")
    suspend fun sheetOwner(id: String): String?
}
