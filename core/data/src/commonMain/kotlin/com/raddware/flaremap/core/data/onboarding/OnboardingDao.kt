package com.raddware.flaremap.core.data.onboarding

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Transaction
import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.SettingKey
import com.raddware.flaremap.core.data.people.PersonEntity
import com.raddware.flaremap.core.data.people.PersonRules
import com.raddware.flaremap.core.data.people.toPeopleOutcome
import kotlinx.coroutines.flow.Flow

/** What the start is worked out from, as one read returned it. */
internal data class StoredStart(val anyone: Boolean, val marker: String?)

private const val START = "SELECT EXISTS(SELECT 1 FROM person) AS anyone, " +
    "(SELECT value FROM setting WHERE `key` = :markerKey) AS marker"

/**
 * What onboarding reads and deletes. [observeStart], [start] and [people] see hidden people too, so no other feature
 * reads them (DATA-04).
 */
@Dao
internal interface OnboardingDao {
    /**
     * Whether any person exists, hidden ones included, and the setting [markerKey]. One statement, so a write between
     * the two can never pair a new person with an old marker.
     */
    @Query(START)
    fun observeStart(markerKey: String): Flow<StoredStart>

    /** The first value of [observeStart], for the attempt to open the data (ADR 0015). */
    @Query(START)
    suspend fun start(markerKey: String): StoredStart

    @Query("SELECT value FROM setting WHERE `key` = :key")
    suspend fun setting(key: String): String?

    @Query("SELECT * FROM person ORDER BY position, id")
    suspend fun people(): List<PersonEntity>

    /** The person the illness belongs to, or `null` for an unknown id. */
    @Query("SELECT person_id FROM illness WHERE id = :illnessId")
    suspend fun illnessOwner(illnessId: String): String?

    /**
     * Whether any record names the illness (S982). A new table that points at `illness` belongs here too. Only `metric`
     * is left out: onboarding stores the metrics itself, and they go with the illness. A `metric_value` always has its
     * `illness_entry`.
     */
    @Query(
        """
        SELECT EXISTS(SELECT 1 FROM illness_entry WHERE illness_id = :illnessId)
            OR EXISTS(SELECT 1 FROM flare_setting WHERE illness_id = :illnessId)
            OR EXISTS(SELECT 1 FROM flare_mode WHERE illness_id = :illnessId)
            OR EXISTS(SELECT 1 FROM episode WHERE illness_id = :illnessId)
            OR EXISTS(SELECT 1 FROM episode_exclusion WHERE illness_id = :illnessId)
            OR EXISTS(SELECT 1 FROM treatment_illness WHERE illness_id = :illnessId)
            OR EXISTS(SELECT 1 FROM night WHERE woke_for_illness_id = :illnessId)
        """,
    )
    suspend fun hasRecords(illnessId: String): Boolean

    @Query("DELETE FROM illness WHERE id = :illnessId")
    suspend fun deleteIllness(illnessId: String)

    /**
     * Deletes the illness if [OnboardingRules.canRemove] allows it, else `AppError.Invalid`. One transaction, so
     * nothing it checked can change before the delete. No test fails without [Transaction]: the tests run one write at
     * a time, so keep it when changing this.
     */
    @Transaction
    suspend fun removeIllness(illnessId: String): Outcome<Unit> = when (val people = people().toPeopleOutcome()) {
        is Outcome.Failure -> people

        is Outcome.Success -> {
            val person = PersonRules.activePerson(people.value, setting(SettingKey.ActivePerson.storedName))
            val removable = OnboardingRules.canRemove(
                onboarding = setting(SettingKey.OnboardingStep.storedName) != null,
                ownerId = illnessOwner(illnessId),
                personId = person?.id,
                hasRecords = hasRecords(illnessId),
            )
            if (removable) {
                deleteIllness(illnessId)
                Outcome.Success(Unit)
            } else {
                Outcome.Failure(AppError.Invalid)
            }
        }
    }
}
