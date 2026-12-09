package com.raddware.flaremap.core.data.meals

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/** Every call fails with what [failure] throws. */
internal class FailingMealDao(private val failure: () -> Nothing) : MealDao {
    override fun observeChanges(personId: String): Flow<Int> = flow { failure() }

    override suspend fun rangeOnce(personId: String, fromDay: Long, toDay: Long): List<MealEntity> = failure()

    override suspend fun get(id: String): MealEntity? = failure()

    override suspend fun page(personId: String, atMost: Long, limit: Int, offset: Int): List<MealEntity> = failure()

    override suspend fun knownTagIds(): List<String> = failure()

    override suspend fun personExists(id: String): Boolean = failure()

    override suspend fun usualMeal(id: String): UsualMealEntity? = failure()

    override suspend fun usualMealTagIds(usualMealId: String): List<String> = failure()

    override suspend fun tagsInRange(personId: String, fromDay: Long, toDay: Long): List<MealTagEntity> = failure()

    override suspend fun tagsOfMeal(mealId: String): List<MealTagEntity> = failure()

    override suspend fun tagsOfPage(personId: String, atMost: Long, limit: Int, offset: Int): List<MealTagEntity> =
        failure()

    override suspend fun insert(meal: MealEntity) = failure()

    override suspend fun insertTags(tags: List<MealTagEntity>) = failure()

    override suspend fun update(meal: MealEntity): Int = failure()

    override suspend fun deleteMeal(id: String): Int = failure()

    override suspend fun deleteTags(mealId: String) = failure()
}
