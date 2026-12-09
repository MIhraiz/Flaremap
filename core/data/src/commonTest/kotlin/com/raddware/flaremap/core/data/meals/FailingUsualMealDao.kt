package com.raddware.flaremap.core.data.meals

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/** Every call fails with what [failure] throws. */
internal class FailingUsualMealDao(private val failure: () -> Nothing) : UsualMealDao {
    override fun observeChanges(personId: String): Flow<Int> = flow { failure() }

    override suspend fun get(id: String): UsualMealEntity? = failure()

    override suspend fun allOnce(personId: String): List<UsualMealEntity> = failure()

    override suspend fun tagsOf(personId: String): List<UsualMealTagEntity> = failure()

    override suspend fun tagsOfOne(id: String): List<UsualMealTagEntity> = failure()

    override suspend fun knownTagIds(): List<String> = failure()

    override suspend fun personExists(id: String): Boolean = failure()

    override suspend fun insert(meal: UsualMealEntity) = failure()

    override suspend fun insertTags(tags: List<UsualMealTagEntity>) = failure()

    override suspend fun update(meal: UsualMealEntity): Int = failure()

    override suspend fun delete(id: String): Int = failure()

    override suspend fun deleteTags(id: String) = failure()
}
