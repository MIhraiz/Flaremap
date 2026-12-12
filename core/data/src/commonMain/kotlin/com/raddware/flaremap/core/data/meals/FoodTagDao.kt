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
    /** Every row with its meal count, in no order: a tag's shown name depends on the language, so the caller sorts. */
    @Query(
        "SELECT food_tag.id AS id, food_tag.name AS name, food_tag.starter_key AS starter_key, " +
            "(SELECT COUNT(*) FROM meal_tag WHERE meal_tag.tag_id = food_tag.id) AS meal_count FROM food_tag",
    )
    fun observeAll(): Flow<List<FoodTagRow>>

    @Query("SELECT * FROM food_tag WHERE id = :id")
    suspend fun get(id: String): FoodTagEntity?

    /**
     * The tag, other than [exceptId], that holds the name of [nameKey]: the one with that typed name, or an unrenamed
     * starter tag whose key is in [starterKeys] (those that own the name in some language, [TagRules.startersNamed]).
     */
    @Query(
        "SELECT * FROM food_tag WHERE id != :exceptId AND (name_key = :nameKey OR " +
            "(name IS NULL AND starter_key IN (:starterKeys))) ORDER BY name IS NULL, id LIMIT 1",
    )
    suspend fun findHolder(nameKey: String, starterKeys: List<String>, exceptId: String): FoodTagEntity?

    /** The keys of every typed name. */
    @Query("SELECT name_key FROM food_tag WHERE name_key IS NOT NULL")
    suspend fun typedNameKeys(): List<String>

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

    /** Adds the tags whose starter key is free; one already added (and perhaps renamed) is skipped. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertStarters(tags: List<FoodTagEntity>)
}

@Dao
internal interface FoodTagDao : FoodTagQueries {
    /**
     * Adds [tag], a custom tag with a typed name, unless the name is taken ([findHolder]). Returns the tag that has
     * the name, or `null` when [tag] was added.
     */
    @Transaction
    suspend fun create(tag: FoodTagEntity, nameKey: String, starterKeys: List<String>): FoodTagEntity? {
        val existing = findHolder(nameKey, starterKeys, exceptId = tag.id)
        if (existing == null) insert(tag)
        return existing
    }

    /**
     * Gives the tag [id] the typed [name], checked as in [create]; a starter tag keeps it in every language from then
     * on. `null` for an unknown id.
     */
    @Transaction
    suspend fun rename(id: String, name: String, nameKey: String, starterKeys: List<String>): RowRename? {
        val clash = findHolder(nameKey, starterKeys, exceptId = id)
        return when {
            get(id) == null -> null

            clash != null -> RowRename.NameTaken(clash, mealCount(id))

            else -> {
                updateName(id, name, nameKey)
                RowRename.Renamed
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

    /**
     * Adds the starter tags of [seeds] with no typed name, skipping one whose name in some language a typed name
     * already holds, and one whose starter key is already there.
     */
    @Transaction
    suspend fun seedStarters(seeds: List<StarterSeed>) {
        val taken = typedNameKeys().toSet()
        insertStarters(seeds.filterNot { TagRules.isStarterNameTaken(it.key, taken) }.map { it.tag })
    }
}
