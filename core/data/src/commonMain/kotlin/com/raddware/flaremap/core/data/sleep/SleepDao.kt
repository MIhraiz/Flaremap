package com.raddware.flaremap.core.data.sleep

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Update
import kotlinx.coroutines.flow.Flow

/** The queries that find what is in the way of a save, for one person (DATA-04). [excludeId] is the entry edited. */
internal interface SleepOverlapQueries {
    @Query(
        "SELECT * FROM night WHERE person_id = :personId AND bed < :end AND wake > :start AND id != :excludeId " +
            "ORDER BY bed LIMIT 1",
    )
    suspend fun overlappingNight(personId: String, start: Long, end: Long, excludeId: String): NightEntity?

    @Query(
        "SELECT * FROM nap WHERE person_id = :personId AND start_time < :end " +
            "AND start_time + minutes * 60000 > :start AND id != :excludeId ORDER BY start_time LIMIT 1",
    )
    suspend fun overlappingNap(personId: String, start: Long, end: Long, excludeId: String): NapEntity?

    @Query("SELECT * FROM night WHERE person_id = :personId AND wake_day = :wakeDay AND id != :excludeId")
    suspend fun nightOfWakeDay(personId: String, wakeDay: Long, excludeId: String): NightEntity?
}

/** What is in the way of a save, or `null`. An overlap comes first (the earliest of a night and a nap). */
internal suspend fun SleepOverlapQueries.conflictFor(
    personId: String,
    start: Long,
    end: Long,
    excludeId: String,
    wakeDay: Long?,
): SleepConflict? {
    val night = overlappingNight(personId, start, end, excludeId)
    val nap = overlappingNap(personId, start, end, excludeId)
    val taken = wakeDay?.let { nightOfWakeDay(personId, it, excludeId) }
    return when {
        night != null && (nap == null || night.bed <= nap.startTime) -> SleepConflict.OverlapsNight(night)
        nap != null -> SleepConflict.OverlapsNap(nap)
        taken != null -> SleepConflict.WakeDayTaken(taken)
        else -> null
    }
}

internal interface NightQueries {
    /** Emits whenever a night or its tags of the person change; its value is only a trigger. */
    @Query(
        "SELECT COUNT(*) FROM night LEFT JOIN night_tag ON night_tag.night_id = night.id " +
            "WHERE night.person_id = :personId",
    )
    fun observeNightChanges(personId: String): Flow<Int>

    @Query(
        "SELECT * FROM night WHERE person_id = :personId AND wake_day BETWEEN :fromDay AND :toDay " +
            "ORDER BY wake, id",
    )
    suspend fun nightsInRange(personId: String, fromDay: Long, toDay: Long): List<NightEntity>

    @Query(
        "SELECT night_tag.* FROM night_tag JOIN night ON night.id = night_tag.night_id " +
            "WHERE night.person_id = :personId AND night.wake_day BETWEEN :fromDay AND :toDay " +
            "ORDER BY night_tag.rowid",
    )
    suspend fun tagsInRange(personId: String, fromDay: Long, toDay: Long): List<NightTagEntity>

    @Query("SELECT * FROM night WHERE id = :id")
    suspend fun nightById(id: String): NightEntity?

    @Query("SELECT * FROM night_tag WHERE night_id = :nightId ORDER BY rowid")
    suspend fun tagsOf(nightId: String): List<NightTagEntity>

    /** The person's latest nights of one kind, newest first; every night when [kind] is `null`. */
    @Query(
        "SELECT * FROM night WHERE person_id = :personId AND (:kind IS NULL OR day_kind = :kind) " +
            "ORDER BY wake_day DESC LIMIT :limit",
    )
    suspend fun latest(personId: String, kind: String?, limit: Int): List<NightEntity>

    @Query("SELECT person_id FROM illness WHERE id = :id")
    suspend fun illnessOwner(id: String): String?

    @Query("SELECT EXISTS(SELECT 1 FROM person WHERE id = :id)")
    suspend fun personExists(id: String): Boolean
}

internal interface NightWrites {
    @Insert
    suspend fun insertNight(night: NightEntity)

    @Insert
    suspend fun insertTags(tags: List<NightTagEntity>)

    @Update
    suspend fun updateNight(night: NightEntity): Int

    @Query("DELETE FROM night WHERE id = :id")
    suspend fun deleteNight(id: String): Int

    @Query("DELETE FROM night_tag WHERE night_id = :nightId")
    suspend fun deleteTags(nightId: String)
}

internal interface NapQueries {
    /** Emits whenever a nap of the person changes; its value is only a trigger. */
    @Query("SELECT COUNT(*) FROM nap WHERE person_id = :personId")
    fun observeNapChanges(personId: String): Flow<Int>

    @Query(
        "SELECT * FROM nap WHERE person_id = :personId AND local_day BETWEEN :fromDay AND :toDay " +
            "ORDER BY start_time, id",
    )
    suspend fun napsInRange(personId: String, fromDay: Long, toDay: Long): List<NapEntity>

    @Query("SELECT * FROM nap WHERE id = :id")
    suspend fun napById(id: String): NapEntity?
}

internal interface NapWrites {
    @Insert
    suspend fun insertNap(nap: NapEntity)

    @Update
    suspend fun updateNap(nap: NapEntity): Int

    @Query("DELETE FROM nap WHERE id = :id")
    suspend fun deleteNap(id: String): Int
}

@Dao
internal interface SleepDao :
    NightQueries,
    NightWrites,
    NapQueries,
    NapWrites,
    SleepOverlapQueries {
    @Transaction
    suspend fun loadRange(personId: String, fromDay: Long, toDay: Long): LoadedNights =
        LoadedNights(nightsInRange(personId, fromDay, toDay), tagsInRange(personId, fromDay, toDay))

    /** Saves the night, unless something is in the way; the check and the write are one transaction. */
    @Transaction
    suspend fun saveNight(night: NightEntity, tags: List<NightTagEntity>): SleepConflict? {
        val conflict = conflictFor(night.personId, night.bed, night.wake, night.id, night.wakeDay)
        if (conflict == null) {
            insertNight(night)
            if (tags.isNotEmpty()) insertTags(tags)
        }
        return conflict
    }

    /** Replaces the night and its tags, unless something is in the way. */
    @Transaction
    suspend fun replaceNight(night: NightEntity, tags: List<NightTagEntity>): SleepConflict? {
        val conflict = conflictFor(night.personId, night.bed, night.wake, night.id, night.wakeDay)
        if (conflict == null) {
            updateNight(night)
            deleteTags(night.id)
            if (tags.isNotEmpty()) insertTags(tags)
        }
        return conflict
    }

    /** Saves the nap, unless something is in the way; the check and the write are one transaction. */
    @Transaction
    suspend fun saveNap(nap: NapEntity): SleepConflict? {
        val conflict = conflictFor(nap.personId, nap.startTime, nap.endTime(), nap.id, wakeDay = null)
        if (conflict == null) insertNap(nap)
        return conflict
    }

    @Transaction
    suspend fun replaceNap(nap: NapEntity): SleepConflict? {
        val conflict = conflictFor(nap.personId, nap.startTime, nap.endTime(), nap.id, wakeDay = null)
        if (conflict == null) updateNap(nap)
        return conflict
    }
}

private fun NapEntity.endTime() = startTime + minutes * MILLIS_PER_MINUTE

private const val MILLIS_PER_MINUTE = 60_000L
