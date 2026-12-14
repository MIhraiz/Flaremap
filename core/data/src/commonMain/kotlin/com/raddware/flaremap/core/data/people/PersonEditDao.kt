package com.raddware.flaremap.core.data.people

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Transaction

/** What [PersonEditDao.updateDetailsChecked] did. */
internal enum class PersonUpdate { Updated, NotFound, AnotherMe }

/**
 * The writes that add or change a person's details, which share one rule: at most one person is "Me" (SPEC A1). Each
 * runs in one transaction, so concurrent writes cannot leave two.
 */
@Dao
internal interface PersonEditDao {
    @Query("SELECT EXISTS(SELECT 1 FROM person WHERE id = :id)")
    suspend fun exists(id: String): Boolean

    @Query("SELECT COALESCE(MAX(position) + 1, 0) FROM person")
    suspend fun nextPosition(): Int

    @Insert
    suspend fun insert(person: PersonEntity)

    /** The number of rows changed: 0 for an unknown id. */
    @Query("UPDATE person SET name = :name, accent = :accent, shape = :shape, relation = :relation WHERE id = :id")
    suspend fun updateDetails(id: String, name: String, accent: String, shape: String, relation: String): Int

    @Query("SELECT COUNT(*) FROM person WHERE relation = :relation AND id <> :exceptId")
    suspend fun countWithRelationExcept(relation: String, exceptId: String): Int

    /** Moves everyone but [exceptId] from the relation [from] to [to]. */
    @Query("UPDATE person SET relation = :to WHERE relation = :from AND id <> :exceptId")
    suspend fun moveRelationExcept(from: String, to: String, exceptId: String)

    /**
     * Inserts [person] after everyone else, in one transaction so two creations never share a position and two
     * people are never "Me". A "Me" [person] while someone else is "Me" is not stored (`null`) unless [takeMe]: then
     * the other "Me" becomes "Someone I care for" in the same transaction.
     */
    @Transaction
    suspend fun insertLast(person: PersonEntity, takeMe: Boolean = false): PersonEntity? {
        if (person.relation == Relation.Me.storedName && !takeOverMe(person.id, takeMe)) return null
        val placed = person.copy(position = nextPosition())
        insert(placed)
        return placed
    }

    /** Replaces the details of the person [row] has the id of, with the same single "Me" rule as [insertLast]. */
    @Transaction
    suspend fun updateDetailsChecked(row: PersonEntity, takeMe: Boolean = false): PersonUpdate = when {
        !exists(row.id) -> PersonUpdate.NotFound

        row.relation == Relation.Me.storedName && !takeOverMe(row.id, takeMe) -> PersonUpdate.AnotherMe

        else -> {
            updateDetails(row.id, row.name, row.accent, row.shape, row.relation)
            PersonUpdate.Updated
        }
    }

    /** Whether [id] may now be "Me": nobody else is, or [takeMe] and they were just made "Someone I care for". */
    private suspend fun takeOverMe(id: String, takeMe: Boolean): Boolean {
        val me = Relation.Me.storedName
        val taken = countWithRelationExcept(me, id) > 0
        if (taken && takeMe) moveRelationExcept(me, Relation.CaredFor.storedName, id)
        return !taken || takeMe
    }
}
