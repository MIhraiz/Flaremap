package com.raddware.flaremap.core.data.people

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Transaction
import kotlinx.coroutines.flow.Flow

/** What [PersonDao.deleteUnlessLast] did. */
internal enum class PersonDeletion { Deleted, NotFound, LastPerson }

@Dao
internal interface PersonDao {
    @Query("SELECT * FROM person ORDER BY position, id")
    fun observeAll(): Flow<List<PersonEntity>>

    @Query("SELECT * FROM person WHERE id = :id")
    fun observe(id: String): Flow<PersonEntity?>

    @Query("SELECT EXISTS(SELECT 1 FROM person WHERE id = :id)")
    suspend fun exists(id: String): Boolean

    @Query("SELECT COUNT(*) FROM person")
    suspend fun count(): Int

    @Query("SELECT COALESCE(MAX(position) + 1, 0) FROM person")
    suspend fun nextPosition(): Int

    @Insert
    suspend fun insert(person: PersonEntity)

    /** The number of rows changed: 0 for an unknown id. */
    @Query("UPDATE person SET name = :name, accent = :accent, shape = :shape, relation = :relation WHERE id = :id")
    suspend fun updateDetails(id: String, name: String, accent: String, shape: String, relation: String): Int

    /** The number of rows changed: 0 for an unknown id. */
    @Query("UPDATE person SET hidden = :hidden WHERE id = :id")
    suspend fun setHidden(id: String, hidden: Boolean): Int

    @Query("DELETE FROM person WHERE id = :id")
    suspend fun delete(id: String)

    /** Inserts [person] after everyone else, in one transaction so two creations never share a position. */
    @Transaction
    suspend fun insertLast(person: PersonEntity): PersonEntity {
        val placed = person.copy(position = nextPosition())
        insert(placed)
        return placed
    }

    /** Deletes the person unless they are the last one (07-b9), in one transaction so the count cannot change. */
    @Transaction
    suspend fun deleteUnlessLast(id: String): PersonDeletion = when {
        !exists(id) -> PersonDeletion.NotFound

        !PersonRules.canDelete(count()) -> PersonDeletion.LastPerson

        else -> {
            delete(id)
            PersonDeletion.Deleted
        }
    }
}
