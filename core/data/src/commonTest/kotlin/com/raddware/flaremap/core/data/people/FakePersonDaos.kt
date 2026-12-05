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

    override suspend fun nextPosition(): Int = failure()

    override suspend fun insert(person: PersonEntity) = failure()

    override suspend fun updateDetails(id: String, name: String, accent: String, shape: String, relation: String): Int =
        failure()

    override suspend fun setHidden(id: String, hidden: Boolean): Int = failure()

    override suspend fun delete(id: String) = failure()
}

/** Keeps people in memory and takes [writeTime] for each insert, so a test can cancel its caller meanwhile. */
internal class SlowPersonDao(private val writeTime: Duration) : PersonDao {
    val inserted = mutableListOf<PersonEntity>()

    override fun observeAll(): Flow<List<PersonEntity>> = flow { emit(inserted.toList()) }

    override fun observe(id: String): Flow<PersonEntity?> = flow { emit(inserted.firstOrNull { it.id == id }) }

    override suspend fun exists(id: String): Boolean = inserted.any { it.id == id }

    override suspend fun count(): Int = inserted.size

    override suspend fun nextPosition(): Int = inserted.size

    override suspend fun insert(person: PersonEntity) {
        delay(writeTime)
        inserted += person
    }

    override suspend fun updateDetails(id: String, name: String, accent: String, shape: String, relation: String): Int =
        0

    override suspend fun setHidden(id: String, hidden: Boolean): Int = 0

    override suspend fun delete(id: String) {
        inserted.removeAll { it.id == id }
    }
}
