package com.raddware.flaremap.core.data.meals

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Update
import kotlinx.coroutines.flow.Flow

/** The single statements on `meal`, all scoped to a person (DATA-04) except the lookup by a meal's own id. */
internal interface MealQueries {
    /** Emits whenever a meal or a meal's tags of the person change; its value is only a trigger. */
    @Query(
        "SELECT COUNT(*) FROM meal LEFT JOIN meal_tag ON meal_tag.meal_id = meal.id WHERE meal.person_id = :personId",
    )
    fun observeChanges(personId: String): Flow<Int>

    @Query(
        "SELECT * FROM meal WHERE person_id = :personId AND local_day BETWEEN :fromDay AND :toDay ORDER BY time, id",
    )
    suspend fun rangeOnce(personId: String, fromDay: Long, toDay: Long): List<MealEntity>

    @Query("SELECT * FROM meal WHERE id = :id")
    suspend fun get(id: String): MealEntity?

    /** A page of the person's meals, newest first, not after [atMost] (epoch milliseconds). */
    @Query(
        "SELECT * FROM meal WHERE person_id = :personId AND time <= :atMost ORDER BY time DESC, id DESC " +
            "LIMIT :limit OFFSET :offset",
    )
    suspend fun page(personId: String, atMost: Long, limit: Int, offset: Int): List<MealEntity>

    @Query("SELECT id FROM food_tag")
    suspend fun knownTagIds(): List<String>

    @Query("SELECT EXISTS(SELECT 1 FROM person WHERE id = :id)")
    suspend fun personExists(id: String): Boolean

    @Query("SELECT * FROM usual_meal WHERE id = :id")
    suspend fun usualMeal(id: String): UsualMealEntity?

    @Query("SELECT tag_id FROM usual_meal_tag WHERE usual_meal_id = :usualMealId ORDER BY rowid")
    suspend fun usualMealTagIds(usualMealId: String): List<String>
}

/** The tag rows of meals, read by joining through `meal`, never by a list of ids (SQLite's variable limit). */
internal interface MealTagQueries {
    @Query(
        "SELECT meal_tag.* FROM meal_tag JOIN meal ON meal.id = meal_tag.meal_id " +
            "WHERE meal.person_id = :personId AND meal.local_day BETWEEN :fromDay AND :toDay " +
            "ORDER BY meal_tag.rowid",
    )
    suspend fun tagsInRange(personId: String, fromDay: Long, toDay: Long): List<MealTagEntity>

    @Query("SELECT * FROM meal_tag WHERE meal_id = :mealId ORDER BY rowid")
    suspend fun tagsOfMeal(mealId: String): List<MealTagEntity>

    @Query(
        "SELECT * FROM meal_tag WHERE meal_id IN (SELECT id FROM meal " +
            "WHERE person_id = :personId AND time <= :atMost ORDER BY time DESC, id DESC " +
            "LIMIT :limit OFFSET :offset) " +
            "ORDER BY rowid",
    )
    suspend fun tagsOfPage(personId: String, atMost: Long, limit: Int, offset: Int): List<MealTagEntity>
}

@Dao
internal interface MealDao :
    MealQueries,
    MealTagQueries {
    @Insert
    suspend fun insert(meal: MealEntity)

    @Insert
    suspend fun insertTags(tags: List<MealTagEntity>)

    @Update
    suspend fun update(meal: MealEntity): Int

    @Query("DELETE FROM meal WHERE id = :id")
    suspend fun deleteMeal(id: String): Int

    @Query("DELETE FROM meal_tag WHERE meal_id = :mealId")
    suspend fun deleteTags(mealId: String)

    @Transaction
    suspend fun loadRange(personId: String, fromDay: Long, toDay: Long): LoadedMeals =
        LoadedMeals(rangeOnce(personId, fromDay, toDay), tagsInRange(personId, fromDay, toDay))

    /** One meal with its tags, read in one transaction. Empty when there is no such meal. */
    @Transaction
    suspend fun loadMeal(id: String): LoadedMeals = LoadedMeals(listOfNotNull(get(id)), tagsOfMeal(id))

    /**
     * The person's most recent distinct meals ([MealRules.recent]), read page by page in one transaction, or `null`
     * when a stored key cannot be read.
     */
    @Transaction
    suspend fun loadRecent(personId: String, atMost: Long): List<Meal>? {
        var found = emptyList<Meal>()
        var offset = 0
        var exhausted = false
        while (found.size < MealRules.RECENT_COUNT && !exhausted) {
            val loaded = LoadedMeals(
                page(personId, atMost, RECENT_PAGE, offset),
                tagsOfPage(personId, atMost, RECENT_PAGE, offset),
            )
            val models = loaded.toMealsOrNull() ?: return null
            found = MealRules.recent(found + models)
            exhausted = loaded.meals.size < RECENT_PAGE
            offset += RECENT_PAGE
        }
        return found
    }

    @Transaction
    suspend fun save(meal: MealEntity, tags: List<MealTagEntity>) {
        insert(meal)
        if (tags.isNotEmpty()) insertTags(tags)
    }

    @Transaction
    suspend fun saveAll(meals: List<Pair<MealEntity, List<MealTagEntity>>>) {
        meals.forEach { (meal, tags) -> save(meal, tags) }
    }

    /** Replaces the meal's row and its tags in one transaction. 0 changed for an unknown id. */
    @Transaction
    suspend fun replace(meal: MealEntity, tags: List<MealTagEntity>): Int {
        val changed = update(meal)
        if (changed > 0) {
            deleteTags(meal.id)
            if (tags.isNotEmpty()) insertTags(tags)
        }
        return changed
    }

    private companion object {
        const val RECENT_PAGE = 100
    }
}
