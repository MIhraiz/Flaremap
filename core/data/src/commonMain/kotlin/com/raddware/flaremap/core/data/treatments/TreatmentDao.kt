package com.raddware.flaremap.core.data.treatments

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Update
import kotlinx.coroutines.flow.Flow

internal interface TreatmentQueries {
    /** Emits whenever a treatment, its times or its links change; its value is only a trigger. */
    @Query(
        "SELECT COUNT(*) FROM treatment LEFT JOIN treatment_time ON treatment_time.treatment_id = treatment.id " +
            "LEFT JOIN treatment_illness ON treatment_illness.treatment_id = treatment.id " +
            "WHERE treatment.person_id = :personId",
    )
    fun observeTreatmentChanges(personId: String): Flow<Int>

    @Query("SELECT * FROM treatment WHERE person_id = :personId ORDER BY name COLLATE NOCASE, id")
    suspend fun treatmentsOf(personId: String): List<TreatmentEntity>

    @Query("SELECT * FROM treatment_time WHERE person_id = :personId")
    suspend fun timesOfPerson(personId: String): List<TreatmentTimeEntity>

    @Query("SELECT * FROM treatment_illness WHERE person_id = :personId ORDER BY rowid")
    suspend fun linksOfPerson(personId: String): List<TreatmentIllnessEntity>

    @Query("SELECT * FROM treatment WHERE id = :id")
    suspend fun treatmentById(id: String): TreatmentEntity?

    @Query("SELECT * FROM treatment_time WHERE treatment_id = :treatmentId")
    suspend fun timesOf(treatmentId: String): List<TreatmentTimeEntity>

    @Query("SELECT * FROM treatment_illness WHERE treatment_id = :treatmentId ORDER BY rowid")
    suspend fun linksOf(treatmentId: String): List<TreatmentIllnessEntity>

    @Query("SELECT person_id FROM illness WHERE id = :id")
    suspend fun illnessOwner(id: String): String?

    @Query("SELECT EXISTS(SELECT 1 FROM person WHERE id = :id)")
    suspend fun personExists(id: String): Boolean
}

internal interface TreatmentWrites {
    @Insert
    suspend fun insertTreatment(treatment: TreatmentEntity)

    @Update
    suspend fun updateTreatment(treatment: TreatmentEntity): Int

    @Query("DELETE FROM treatment WHERE id = :id")
    suspend fun deleteTreatment(id: String): Int

    @Insert
    suspend fun insertTimes(times: List<TreatmentTimeEntity>)

    @Insert
    suspend fun insertLinks(links: List<TreatmentIllnessEntity>)

    @Query("DELETE FROM treatment_time WHERE treatment_id = :treatmentId")
    suspend fun deleteTimes(treatmentId: String)

    @Query("DELETE FROM treatment_illness WHERE treatment_id = :treatmentId")
    suspend fun deleteLinks(treatmentId: String)
}

internal interface DoseQueries {
    /** Emits whenever a dose of the person changes; its value is only a trigger. */
    @Query("SELECT COUNT(*) FROM dose WHERE person_id = :personId")
    fun observeDoseChanges(personId: String): Flow<Int>

    @Query(
        "SELECT * FROM dose WHERE person_id = :personId AND local_day BETWEEN :fromDay AND :toDay " +
            "ORDER BY local_day, scheduled_minute, marked_at, id",
    )
    suspend fun dosesInRange(personId: String, fromDay: Long, toDay: Long): List<DoseEntity>

    @Query("SELECT * FROM dose WHERE id = :id")
    suspend fun doseById(id: String): DoseEntity?

    @Query(
        "SELECT * FROM dose WHERE treatment_id = :treatmentId AND local_day = :day AND scheduled_minute = :minute",
    )
    suspend fun scheduledDose(treatmentId: String, day: Long, minute: Int): DoseEntity?

    @Query("SELECT COUNT(*) FROM dose WHERE treatment_id = :treatmentId")
    suspend fun doseCount(treatmentId: String): Int
}

internal interface DoseWrites {
    @Insert
    suspend fun insertDose(dose: DoseEntity)

    @Update
    suspend fun updateDose(dose: DoseEntity): Int

    @Query("DELETE FROM dose WHERE id = :id")
    suspend fun deleteDose(id: String): Int
}

@Dao
internal interface TreatmentDao :
    TreatmentQueries,
    TreatmentWrites,
    DoseQueries,
    DoseWrites {
    @Transaction
    suspend fun load(personId: String): LoadedTreatments =
        LoadedTreatments(treatmentsOf(personId), timesOfPerson(personId), linksOfPerson(personId))

    @Transaction
    suspend fun loadWithDoses(personId: String, day: Long): LoadedWithDoses =
        LoadedWithDoses(load(personId), dosesInRange(personId, day, day))

    @Transaction
    suspend fun loadOne(id: String): LoadedTreatments =
        LoadedTreatments(listOfNotNull(treatmentById(id)), timesOf(id), linksOf(id))

    @Transaction
    suspend fun save(
        treatment: TreatmentEntity,
        times: List<TreatmentTimeEntity>,
        links: List<TreatmentIllnessEntity>,
    ) {
        insertTreatment(treatment)
        if (times.isNotEmpty()) insertTimes(times)
        if (links.isNotEmpty()) insertLinks(links)
    }

    @Transaction
    suspend fun replace(
        treatment: TreatmentEntity,
        times: List<TreatmentTimeEntity>,
        links: List<TreatmentIllnessEntity>,
    ) {
        updateTreatment(treatment)
        deleteTimes(treatment.id)
        deleteLinks(treatment.id)
        if (times.isNotEmpty()) insertTimes(times)
        if (links.isNotEmpty()) insertLinks(links)
    }

    /** Marks a scheduled dose: a new row, or the mark of the same dose changed (its id is kept). */
    @Transaction
    suspend fun mark(dose: DoseEntity): DoseEntity {
        val minute = requireNotNull(dose.scheduledMinute)
        val existing = scheduledDose(dose.treatmentId, dose.localDay, minute)
        val row = if (existing == null) dose else dose.copy(id = existing.id)
        if (existing == null) insertDose(row) else updateDose(row)
        return row
    }
}
