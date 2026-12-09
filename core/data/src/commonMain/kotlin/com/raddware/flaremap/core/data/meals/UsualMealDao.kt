package com.raddware.flaremap.core.data.meals

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Update
import kotlinx.coroutines.flow.Flow

/** The single statements on `usual_meal` and its tags, all scoped to a person (DATA-04). */
internal interface UsualMealQueries {
    /** Emits whenever a usual meal or its tags of the person change; its value is only a trigger. */
    @Query(
        "SELECT COUNT(*) FROM usual_meal LEFT JOIN usual_meal_tag ON usual_meal_tag.usual_meal_id = usual_meal.id " +
            "WHERE usual_meal.person_id = :personId",
    )
    fun observeChanges(personId: String): Flow<Int>

    @Query("SELECT * FROM usual_meal WHERE id = :id")
    suspend fun get(id: String): UsualMealEntity?

    @Query(
        "SELECT * FROM usual_meal WHERE person_id = :personId ORDER BY favourite DESC, name COLLATE NOCASE, id",
    )
    suspend fun allOnce(personId: String): List<UsualMealEntity>

    @Query("SELECT * FROM usual_meal_tag WHERE person_id = :personId ORDER BY rowid")
    suspend fun tagsOf(personId: String): List<UsualMealTagEntity>

    @Query("SELECT * FROM usual_meal_tag WHERE usual_meal_id = :id ORDER BY rowid")
    suspend fun tagsOfOne(id: String): List<UsualMealTagEntity>

    @Query("SELECT id FROM food_tag")
    suspend fun knownTagIds(): List<String>

    @Query("SELECT EXISTS(SELECT 1 FROM person WHERE id = :id)")
    suspend fun personExists(id: String): Boolean
}

@Dao
internal interface UsualMealDao : UsualMealQueries {
    @Insert
    suspend fun insert(meal: UsualMealEntity)

    @Insert
    suspend fun insertTags(tags: List<UsualMealTagEntity>)

    @Update
    suspend fun update(meal: UsualMealEntity): Int

    @Query("DELETE FROM usual_meal WHERE id = :id")
    suspend fun delete(id: String): Int

    @Query("DELETE FROM usual_meal_tag WHERE usual_meal_id = :id")
    suspend fun deleteTags(id: String)

    @Transaction
    suspend fun loadAll(personId: String): LoadedUsualMeals = LoadedUsualMeals(allOnce(personId), tagsOf(personId))

    @Transaction
    suspend fun loadOne(id: String): LoadedUsualMeals = LoadedUsualMeals(listOfNotNull(get(id)), tagsOfOne(id))

    @Transaction
    suspend fun save(meal: UsualMealEntity, tags: List<UsualMealTagEntity>) {
        insert(meal)
        if (tags.isNotEmpty()) insertTags(tags)
    }

    @Transaction
    suspend fun replace(meal: UsualMealEntity, tags: List<UsualMealTagEntity>): Int {
        val changed = update(meal)
        if (changed > 0) {
            deleteTags(meal.id)
            if (tags.isNotEmpty()) insertTags(tags)
        }
        return changed
    }
}
