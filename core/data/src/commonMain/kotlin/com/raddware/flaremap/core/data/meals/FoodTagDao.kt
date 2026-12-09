package com.raddware.flaremap.core.data.meals

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Transaction
import kotlinx.coroutines.flow.Flow

/**
 * The single statements on the tag tables. Nothing here is scoped to a person: the tag list is shared (Q10). The
 * meals that carry a tag are counted across everyone, because renaming or removing a tag changes all of them.
 */
internal interface FoodTagQueries {
    @Query(
        "SELECT food_tag.id AS id, food_tag.name AS name, food_tag.starter_key AS starter_key, " +
            "(SELECT COUNT(*) FROM meal_tag WHERE meal_tag.tag_id = food_tag.id) AS meal_count " +
            "FROM food_tag ORDER BY food_tag.name_key, food_tag.id",
    )
    fun observeAll(): Flow<List<FoodTagRow>>

    @Query("SELECT * FROM food_tag WHERE id = :id")
    suspend fun get(id: String): FoodTagEntity?

    @Query("SELECT * FROM food_tag WHERE name_key = :nameKey")
    suspend fun findByKey(nameKey: String): FoodTagEntity?

    @Query("SELECT COUNT(*) FROM meal_tag WHERE tag_id = :tagId")
    suspend fun mealCount(tagId: String): Int

    @Query("UPDATE food_tag SET name = :name, name_key = :nameKey WHERE id = :id")
    suspend fun updateName(id: String, name: String, nameKey: String)

    @Query("DELETE FROM food_tag WHERE id = :id")
    suspend fun deleteTag(id: String)

    /** Gives every meal that has [sourceId] the tag [targetId] too; a meal that has both keeps one row. */
    @Query(
        "INSERT OR IGNORE INTO meal_tag (person_id, meal_id, tag_id) " +
            "SELECT person_id, meal_id, :targetId FROM meal_tag WHERE tag_id = :sourceId",
    )
    suspend fun copyMealTags(sourceId: String, targetId: String)

    @Query(
        "INSERT OR IGNORE INTO usual_meal_tag (person_id, usual_meal_id, tag_id) " +
            "SELECT person_id, usual_meal_id, :targetId FROM usual_meal_tag WHERE tag_id = :sourceId",
    )
    suspend fun copyUsualMealTags(sourceId: String, targetId: String)

    @Insert
    suspend fun insert(tag: FoodTagEntity)

    /** Adds the tags whose key and name are free; one that clashes is skipped. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertStarters(tags: List<FoodTagEntity>)
}

@Dao
internal interface FoodTagDao : FoodTagQueries {
    @Transaction
    suspend fun create(tag: FoodTagEntity): TagCreation {
        val existing = findByKey(tag.nameKey)
        return if (existing != null) {
            TagCreation.Existing(existing.toTag())
        } else {
            insert(tag)
            TagCreation.Created(tag.toTag())
        }
    }

    /** `null` for an unknown id. */
    @Transaction
    suspend fun rename(id: String, name: String, nameKey: String): TagRename? {
        val clash = findByKey(nameKey)?.takeIf { it.id != id }
        return when {
            get(id) == null -> null

            clash != null -> TagRename.NameTaken(clash.toTag(), mealCount(id))

            else -> {
                updateName(id, name, nameKey)
                TagRename.Renamed
            }
        }
    }

    /** The number of meals that carried [sourceId], or `null` when either tag is unknown. All or nothing. */
    @Transaction
    suspend fun merge(sourceId: String, targetId: String): Int? {
        if (get(sourceId) == null || get(targetId) == null) return null
        val count = mealCount(sourceId)
        copyMealTags(sourceId, targetId)
        copyUsualMealTags(sourceId, targetId)
        deleteTag(sourceId)
        return count
    }

    /** The number of meals the tag was removed from, or `null` for an unknown id. */
    @Transaction
    suspend fun remove(id: String): Int? {
        if (get(id) == null) return null
        val count = mealCount(id)
        deleteTag(id)
        return count
    }
}
