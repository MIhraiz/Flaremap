package com.raddware.flaremap.core.data.checkin

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Update
import com.raddware.flaremap.core.data.illnesses.IllnessEntity
import com.raddware.flaremap.core.data.illnesses.MetricEntity
import kotlinx.coroutines.flow.Flow

/** The single statements on the check-in tables; [CheckInDao] adds the ones that need a transaction. */
internal interface CheckInQueries {
    @Query(
        "SELECT * FROM check_in WHERE person_id = :personId AND local_day BETWEEN :fromDay AND :toDay " +
            "ORDER BY time, id",
    )
    fun observeRange(personId: String, fromDay: Long, toDay: Long): Flow<List<CheckInEntity>>

    @Query(
        "SELECT * FROM check_in WHERE person_id = :personId AND local_day BETWEEN :fromDay AND :toDay " +
            "ORDER BY time, id",
    )
    suspend fun observeRangeOnce(personId: String, fromDay: Long, toDay: Long): List<CheckInEntity>

    @Query("SELECT * FROM check_in WHERE id = :id")
    fun observe(id: String): Flow<CheckInEntity?>

    @Query("SELECT * FROM check_in WHERE id = :id")
    suspend fun get(id: String): CheckInEntity?

    /** The person's latest sheet with an entry for the illness at or before [atMost] (epoch milliseconds). */
    @Query(
        "SELECT check_in.* FROM check_in JOIN illness_entry ON illness_entry.check_in_id = check_in.id " +
            "WHERE check_in.person_id = :personId AND illness_entry.illness_id = :illnessId " +
            "AND check_in.time <= :atMost ORDER BY check_in.time DESC, check_in.id DESC LIMIT 1",
    )
    suspend fun latestFor(personId: String, illnessId: String, atMost: Long): CheckInEntity?

    @Query("SELECT * FROM illness WHERE person_id = :personId ORDER BY position, id")
    suspend fun illnessesOf(personId: String): List<IllnessEntity>

    @Query("SELECT * FROM metric WHERE person_id = :personId ORDER BY position, id")
    suspend fun metricsOf(personId: String): List<MetricEntity>

    @Query("SELECT EXISTS(SELECT 1 FROM person WHERE id = :id)")
    suspend fun personExists(id: String): Boolean
}

/**
 * The rows below sheets. They are read by joining through `check_in`, never by a list of ids: a long history would
 * pass SQLite's limit on bound variables and turn the whole history into a storage failure.
 */
internal interface SheetRowQueries {
    @Query(
        "SELECT illness_entry.* FROM illness_entry JOIN check_in ON check_in.id = illness_entry.check_in_id " +
            "WHERE check_in.person_id = :personId AND check_in.local_day BETWEEN :fromDay AND :toDay " +
            "ORDER BY illness_entry.rowid",
    )
    suspend fun entriesInRange(personId: String, fromDay: Long, toDay: Long): List<IllnessEntryEntity>

    @Query(
        "SELECT metric_value.* FROM metric_value " +
            "JOIN illness_entry ON illness_entry.id = metric_value.illness_entry_id " +
            "JOIN check_in ON check_in.id = illness_entry.check_in_id " +
            "WHERE check_in.person_id = :personId AND check_in.local_day BETWEEN :fromDay AND :toDay " +
            "ORDER BY metric_value.rowid",
    )
    suspend fun valuesInRange(personId: String, fromDay: Long, toDay: Long): List<MetricValueEntity>

    @Query(
        "SELECT region_value.* FROM region_value " +
            "JOIN metric_value ON metric_value.id = region_value.metric_value_id " +
            "JOIN illness_entry ON illness_entry.id = metric_value.illness_entry_id " +
            "JOIN check_in ON check_in.id = illness_entry.check_in_id " +
            "WHERE check_in.person_id = :personId AND check_in.local_day BETWEEN :fromDay AND :toDay " +
            "ORDER BY region_value.rowid",
    )
    suspend fun regionsInRange(personId: String, fromDay: Long, toDay: Long): List<RegionValueEntity>

    @Query("SELECT * FROM illness_entry WHERE person_id = :personId AND illness_id = :illnessId AND local_day = :day")
    suspend fun entriesOn(personId: String, illnessId: String, day: Long): List<IllnessEntryEntity>

    @Query("SELECT * FROM illness_entry WHERE check_in_id = :checkInId ORDER BY rowid")
    suspend fun entriesOfSheet(checkInId: String): List<IllnessEntryEntity>

    @Query(
        "SELECT metric_value.* FROM metric_value " +
            "JOIN illness_entry ON illness_entry.id = metric_value.illness_entry_id " +
            "WHERE illness_entry.check_in_id = :checkInId ORDER BY metric_value.rowid",
    )
    suspend fun valuesOfSheet(checkInId: String): List<MetricValueEntity>

    @Query(
        "SELECT region_value.* FROM region_value " +
            "JOIN metric_value ON metric_value.id = region_value.metric_value_id " +
            "JOIN illness_entry ON illness_entry.id = metric_value.illness_entry_id " +
            "WHERE illness_entry.check_in_id = :checkInId ORDER BY region_value.rowid",
    )
    suspend fun regionsOfSheet(checkInId: String): List<RegionValueEntity>
}

@Dao
internal interface CheckInDao :
    CheckInQueries,
    SheetRowQueries {
    @Insert
    suspend fun insert(checkIn: CheckInEntity)

    @Insert
    suspend fun insertEntries(entries: List<IllnessEntryEntity>)

    @Insert
    suspend fun insertValues(values: List<MetricValueEntity>)

    @Insert
    suspend fun insertRegions(regions: List<RegionValueEntity>)

    /** The number of rows changed: 0 for an unknown id. */
    @Update
    suspend fun update(checkIn: CheckInEntity): Int

    /** Deletes the sheet; its entries, values and regions go with it. The number of rows deleted. */
    @Query("DELETE FROM check_in WHERE id = :id")
    suspend fun deleteSheet(id: String): Int

    @Query("DELETE FROM illness_entry WHERE check_in_id = :checkInId")
    suspend fun deleteEntries(checkInId: String)

    /** The sheets of the range and everything below them, read in one transaction so they agree with each other. */
    @Transaction
    suspend fun loadRange(personId: String, fromDay: Long, toDay: Long): LoadedSheets = LoadedSheets(
        observeRangeOnce(personId, fromDay, toDay),
        SheetRows(
            entriesInRange(personId, fromDay, toDay),
            valuesInRange(personId, fromDay, toDay),
            regionsInRange(personId, fromDay, toDay),
        ),
    )

    /** One sheet and everything below it, read in one transaction. Empty when there is no such sheet. */
    @Transaction
    suspend fun loadSheet(id: String): LoadedSheets = LoadedSheets(
        listOfNotNull(get(id)),
        SheetRows(entriesOfSheet(id), valuesOfSheet(id), regionsOfSheet(id)),
    )

    /** Adds the sheet and everything below it in one transaction, so a failure leaves none of it. */
    @Transaction
    suspend fun save(checkIn: CheckInEntity, rows: SheetRows) {
        insert(checkIn)
        insertRows(rows)
    }

    /** Replaces the sheet's row and everything below it in one transaction. 0 changed for an unknown id. */
    @Transaction
    suspend fun replace(checkIn: CheckInEntity, rows: SheetRows): Int {
        val changed = update(checkIn)
        if (changed > 0) {
            deleteEntries(checkIn.id)
            insertRows(rows)
        }
        return changed
    }
}

private suspend fun CheckInDao.insertRows(rows: SheetRows) {
    if (rows.entries.isNotEmpty()) insertEntries(rows.entries)
    if (rows.values.isNotEmpty()) insertValues(rows.values)
    if (rows.regions.isNotEmpty()) insertRegions(rows.regions)
}
