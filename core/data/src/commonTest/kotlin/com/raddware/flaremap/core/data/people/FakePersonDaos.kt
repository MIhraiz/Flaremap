package com.raddware.flaremap.core.data.people

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlin.time.Duration

/** Every call fails with what [failure] throws; the transaction functions are the DAO's own, run on these. */
internal class FailingPersonDao(private val failure: () -> Nothing) : PersonDao {
    override fun observeAll(): Flow<List<PersonEntity>> = flow { failure() }

    override fun observe(id: String): Flow<PersonEntity?> = flow { failure() }

    override suspend fun exists(id: String): Boolean = failure()

    override suspend fun count(): Int = failure()

    override suspend fun delete(id: String) = failure()
}

/** As [FailingPersonDao], for the writes of details. */
internal class FailingPersonEditDao(private val failure: () -> Nothing) : PersonEditDao {
    override suspend fun flags(id: String): PersonFlags? = failure()

    override suspend fun setHidden(id: String, hidden: Boolean): Int = failure()

    override suspend fun showEveryone() = failure()

    override suspend fun nextPosition(): Int = failure()

    override suspend fun insert(person: PersonEntity) = failure()

    override suspend fun updateDetails(id: String, name: String, accent: String, shape: String, relation: String): Int =
        failure()

    override suspend fun countWithRelationExcept(relation: String, exceptId: String): Int = failure()

    override suspend fun moveRelationExcept(from: String, to: String, exceptId: String) = failure()
}

/** Keeps people in memory and takes [writeTime] for each insert, so a test can cancel its caller meanwhile. */
internal class SlowPersonEditDao(private val writeTime: Duration) : PersonEditDao {
    val inserted = mutableListOf<PersonEntity>()

    override suspend fun flags(id: String): PersonFlags? =
        inserted.firstOrNull { it.id == id }?.let { PersonFlags(it.relation, it.hidden) }

    override suspend fun setHidden(id: String, hidden: Boolean): Int = 0

    override suspend fun showEveryone() = Unit

    override suspend fun nextPosition(): Int = inserted.size

    override suspend fun insert(person: PersonEntity) {
        delay(writeTime)
        inserted += person
    }

    override suspend fun updateDetails(id: String, name: String, accent: String, shape: String, relation: String): Int =
        0

    override suspend fun countWithRelationExcept(relation: String, exceptId: String): Int =
        inserted.count { it.relation == relation && it.id != exceptId }

    override suspend fun moveRelationExcept(from: String, to: String, exceptId: String) {
        for (index in inserted.indices) {
            val person = inserted[index]
            if (person.relation == from && person.id != exceptId) inserted[index] = person.copy(relation = to)
        }
    }
}
