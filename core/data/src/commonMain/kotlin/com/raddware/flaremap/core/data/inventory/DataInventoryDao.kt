package com.raddware.flaremap.core.data.inventory

import androidx.room3.ColumnInfo
import androidx.room3.Dao
import androidx.room3.Query
import kotlinx.coroutines.flow.Flow

/** The counts as one query returns them, so they are all of one moment. */
internal data class DataCountsRow(
    val people: Int,
    val illnesses: Int,
    @ColumnInfo(name = "check_ins") val checkIns: Int,
    val meals: Int,
    val sleep: Int,
    val treatments: Int,
)

@Dao
internal interface DataInventoryDao {
    /** Everyone's records, not one person's: a named exception to DATA-04 (S877, S887). */
    @Query(
        """
        SELECT
            (SELECT COUNT(*) FROM person) AS people,
            (SELECT COUNT(*) FROM illness) AS illnesses,
            (SELECT COUNT(*) FROM check_in) +
                (SELECT COUNT(*) FROM tracker_entry WHERE check_in_id IS NULL AND meal_id IS NULL) AS check_ins,
            (SELECT COUNT(*) FROM meal) AS meals,
            (SELECT COUNT(*) FROM night) + (SELECT COUNT(*) FROM nap) AS sleep,
            (SELECT COUNT(*) FROM treatment) AS treatments
        """,
    )
    fun observeCounts(): Flow<DataCountsRow>
}

internal fun DataCountsRow.toCounts() = DataCounts(people, illnesses, checkIns, meals, sleep, treatments)
