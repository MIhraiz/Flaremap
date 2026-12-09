package com.raddware.flaremap.core.data.meals

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey
import com.raddware.flaremap.core.data.people.PersonEntity
import kotlin.time.Instant

/**
 * A row of `usual_meal`. It goes with its person; the meals logged from it stay when it is deleted (their
 * `usual_meal_id` is cleared).
 */
@Entity(
    tableName = "usual_meal",
    foreignKeys = [
        ForeignKey(
            entity = PersonEntity::class,
            parentColumns = ["id"],
            childColumns = ["person_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("person_id")],
)
internal data class UsualMealEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "person_id") val personId: String,
    val name: String,
    val portion: String,
    val favourite: Boolean,
)

/** A row of `usual_meal_tag`: one tag of a usual meal. It goes with the usual meal, the tag and the person. */
@Entity(
    tableName = "usual_meal_tag",
    primaryKeys = ["usual_meal_id", "tag_id"],
    foreignKeys = [
        ForeignKey(
            entity = PersonEntity::class,
            parentColumns = ["id"],
            childColumns = ["person_id"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = UsualMealEntity::class,
            parentColumns = ["id"],
            childColumns = ["usual_meal_id"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = FoodTagEntity::class,
            parentColumns = ["id"],
            childColumns = ["tag_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("person_id"), Index("tag_id")],
)
internal data class UsualMealTagEntity(
    @ColumnInfo(name = "person_id") val personId: String,
    @ColumnInfo(name = "usual_meal_id") val usualMealId: String,
    @ColumnInfo(name = "tag_id") val tagId: String,
)

/** A row of `meal`. It goes with its person. [localDay] is the local day worked out when it was saved. */
@Entity(
    tableName = "meal",
    foreignKeys = [
        ForeignKey(
            entity = PersonEntity::class,
            parentColumns = ["id"],
            childColumns = ["person_id"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = UsualMealEntity::class,
            parentColumns = ["id"],
            childColumns = ["usual_meal_id"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index("person_id", "local_day"), Index("person_id", "time"), Index("usual_meal_id")],
)
internal data class MealEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "person_id") val personId: String,
    val name: String?,
    val portion: String,
    val time: Long,
    @ColumnInfo(name = "zone_id") val zoneId: String,
    @ColumnInfo(name = "local_day") val localDay: Long,
    @ColumnInfo(name = "eating_out") val eatingOut: Boolean,
    @ColumnInfo(name = "usual_meal_id") val usualMealId: String?,
)

/** A row of `meal_tag`: one tag of a meal. It goes with the meal, the tag and the person. */
@Entity(
    tableName = "meal_tag",
    primaryKeys = ["meal_id", "tag_id"],
    foreignKeys = [
        ForeignKey(
            entity = PersonEntity::class,
            parentColumns = ["id"],
            childColumns = ["person_id"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = MealEntity::class,
            parentColumns = ["id"],
            childColumns = ["meal_id"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = FoodTagEntity::class,
            parentColumns = ["id"],
            childColumns = ["tag_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("person_id"), Index("tag_id")],
)
internal data class MealTagEntity(
    @ColumnInfo(name = "person_id") val personId: String,
    @ColumnInfo(name = "meal_id") val mealId: String,
    @ColumnInfo(name = "tag_id") val tagId: String,
)

/** Meals with the tag rows of all of them, as one read returned them. */
internal data class LoadedMeals(val meals: List<MealEntity>, val tags: List<MealTagEntity>)

/** Usual meals with the tag rows of all of them, as one read returned them. */
internal data class LoadedUsualMeals(val meals: List<UsualMealEntity>, val tags: List<UsualMealTagEntity>)

private fun portionOrNull(stored: String) = Portion.entries.firstOrNull { it.storedName == stored }

/** The models of these rows, or `null` when a stored key names no known portion (a newer or broken build). */
internal fun LoadedMeals.toMealsOrNull(): List<Meal>? {
    val tagsByMeal = tags.groupBy { it.mealId }
    val models = meals.map { row ->
        portionOrNull(row.portion)?.let { portion ->
            Meal(
                id = row.id,
                personId = row.personId,
                name = row.name,
                portion = portion,
                time = Instant.fromEpochMilliseconds(row.time),
                zoneId = row.zoneId,
                localDay = row.localDay,
                eatingOut = row.eatingOut,
                usualMealId = row.usualMealId,
                tagIds = tagsByMeal[row.id].orEmpty().map { it.tagId },
            )
        }
    }
    return if (models.any { it == null }) null else models.filterNotNull()
}

internal fun LoadedUsualMeals.toUsualMealsOrNull(): List<UsualMeal>? {
    val tagsByMeal = tags.groupBy { it.usualMealId }
    val models = meals.map { row ->
        portionOrNull(row.portion)?.let { portion ->
            UsualMeal(
                row.id,
                row.personId,
                row.name,
                portion,
                row.favourite,
                tagsByMeal[row.id].orEmpty().map { it.tagId },
            )
        }
    }
    return if (models.any { it == null }) null else models.filterNotNull()
}
