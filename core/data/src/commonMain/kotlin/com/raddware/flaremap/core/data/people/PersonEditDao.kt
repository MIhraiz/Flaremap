package com.raddware.flaremap.core.data.people

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Transaction

/** What [PersonEditDao.updateDetailsChecked] did. */
internal enum class PersonUpdate { Updated, NotFound, AnotherMe, HiddenPerson }

/** What [PersonEditDao.setHiddenChecked] did. */
internal enum class PersonHide { Done, NotFound, Me }

/** The relation and the hidden flag a person is stored with. */
internal data class PersonFlags(val relation: String, val hidden: Boolean)

/**
 * The writes that add or change a person's details or hide them, which share two rules: at most one person is "Me"
 * (S580), and "Me" is never hidden. Each runs in one transaction, so concurrent writes cannot break either.
 */
@Dao
internal interface PersonEditDao {
    /** The flags of the person [id]; `null` for an unknown id. */
    @Query("SELECT relation, hidden FROM person WHERE id = :id")
    suspend fun flags(id: String): PersonFlags?

    /** The number of rows changed: 0 for an unknown id. */
    @Query("UPDATE person SET hidden = :hidden WHERE id = :id")
    suspend fun setHidden(id: String, hidden: Boolean): Int

    /** Shows every hidden person, in one statement, so none is left hidden by a failure part-way (S767). */
    @Query("UPDATE person SET hidden = 0 WHERE hidden = 1")
    suspend fun showEveryone()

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

    /**
     * Replaces the details of the person [row] has the id of, with the same single "Me" rule as [insertLast]. A hidden
     * person cannot become "Me": that is refused before anyone else is changed.
     */
    @Transaction
    suspend fun updateDetailsChecked(row: PersonEntity, takeMe: Boolean = false): PersonUpdate {
        val flags = flags(row.id) ?: return PersonUpdate.NotFound
        val asMe = row.relation == Relation.Me.storedName
        return when {
            asMe && flags.hidden -> PersonUpdate.HiddenPerson

            asMe && !takeOverMe(row.id, takeMe) -> PersonUpdate.AnotherMe

            else -> {
                updateDetails(row.id, row.name, row.accent, row.shape, row.relation)
                PersonUpdate.Updated
            }
        }
    }

    /** Hides or shows the person [id]; "Me" cannot be hidden, and is checked in the same transaction as the write. */
    @Transaction
    suspend fun setHiddenChecked(id: String, hidden: Boolean): PersonHide {
        val flags = flags(id)
        return when {
            flags == null -> PersonHide.NotFound

            hidden && flags.relation == Relation.Me.storedName -> PersonHide.Me

            else -> {
                setHidden(id, hidden)
                PersonHide.Done
            }
        }
    }
}

/**
 * Whether [id] may now be "Me": nobody else is, or [takeMe] and they were just made "Someone I care for". Outside the
 * interface, so the DAO keeps to detekt's function limit; it runs inside the caller's transaction.
 */
private suspend fun PersonEditDao.takeOverMe(id: String, takeMe: Boolean): Boolean {
    val me = Relation.Me.storedName
    val taken = countWithRelationExcept(me, id) > 0
    if (taken && takeMe) moveRelationExcept(me, Relation.CaredFor.storedName, id)
    return !taken || takeMe
}
