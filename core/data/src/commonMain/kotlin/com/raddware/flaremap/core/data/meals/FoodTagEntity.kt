package com.raddware.flaremap.core.data.meals

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey

/**
 * A row of `food_tag`. It belongs to no person: the list is shared by everyone on the device (owner, 2026-12-09, Q10),
 * so this is the one entity besides `setting` and `person` on the DATA-04 allowlist. [nameKey] is [TagRules.key] of
 * the name and is unique, so two tags cannot differ only in case. [starterKey] is the key in the starter file, `null`
 * for a custom tag, and is unique.
 */
@Entity(
    tableName = "food_tag",
    indices = [Index("name_key", unique = true), Index("starter_key", unique = true)],
)
internal data class FoodTagEntity(
    @PrimaryKey val id: String,
    val name: String,
    @ColumnInfo(name = "name_key") val nameKey: String,
    @ColumnInfo(name = "starter_key") val starterKey: String?,
)

/** A tag with the number of meals that carry it, as one query returns it. */
internal data class FoodTagRow(
    val id: String,
    val name: String,
    @ColumnInfo(name = "starter_key") val starterKey: String?,
    @ColumnInfo(name = "meal_count") val mealCount: Int,
)

internal fun FoodTagEntity.toTag() = FoodTag(id, name, starter = starterKey != null)

internal fun FoodTagRow.toUse() = FoodTagUse(FoodTag(id, name, starter = starterKey != null), mealCount)
