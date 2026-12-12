package com.raddware.flaremap.core.data.meals

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/** Every call fails with what [failure] throws. */
internal class FailingFoodTagDao(private val failure: () -> Nothing) : FoodTagDao {
    override fun observeAll(): Flow<List<FoodTagRow>> = flow { failure() }

    override suspend fun get(id: String): FoodTagEntity? = failure()

    override suspend fun findHolder(nameKey: String, starterKeys: List<String>, exceptId: String): FoodTagEntity? =
        failure()

    override suspend fun typedNameKeys(): List<String> = failure()

    override suspend fun mealCount(tagId: String): Int = failure()

    override suspend fun updateName(id: String, name: String, nameKey: String) = failure()

    override suspend fun deleteTag(id: String) = failure()

    override suspend fun copyMealTags(sourceId: String, targetId: String) = failure()

    override suspend fun copyUsualMealTags(sourceId: String, targetId: String) = failure()

    override suspend fun insert(tag: FoodTagEntity) = failure()

    override suspend fun insertStarters(tags: List<FoodTagEntity>) = failure()
}
