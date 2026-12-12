package com.raddware.flaremap.core.data.meals

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey
import com.raddware.flaremap.core.localization.AppLanguage

/**
 * A row of `food_tag`. It belongs to no person: the list is shared by everyone on the device (owner, 2026-12-09, Q10),
 * so this is the one entity besides `setting` and `person` on the DATA-04 allowlist. [name] is the name someone typed:
 * a custom tag always has one, and a starter tag has none until it is renamed, so it shows its starter name in the app
 * language (owner, 2026-12-10). [nameKey] is [TagRules.key] of [name], `null` with it, and is unique, so two typed
 * names cannot differ only in case; SQLite lets many rows hold `null`. That a typed name is none of an unrenamed
 * starter tag's names in any language is checked in [FoodTagDao] (owner, 2026-12-11). [starterKey] is the key in the
 * starter file, `null` for a custom tag, and is unique.
 */
@Entity(
    tableName = "food_tag",
    indices = [Index("name_key", unique = true), Index("starter_key", unique = true)],
)
internal data class FoodTagEntity(
    @PrimaryKey val id: String,
    val name: String?,
    @ColumnInfo(name = "name_key") val nameKey: String?,
    @ColumnInfo(name = "starter_key") val starterKey: String?,
)

/** A tag with the number of meals that carry it, as one query returns it. */
internal data class FoodTagRow(
    val id: String,
    val name: String?,
    @ColumnInfo(name = "starter_key") val starterKey: String?,
    @ColumnInfo(name = "meal_count") val mealCount: Int,
)

/** A starter tag to add, with its [key], by which the DAO skips it when a typed name already holds one of its names. */
internal data class StarterSeed(val tag: FoodTagEntity, val key: StarterTagKey)

/** What renaming a row did, before its tag is named in a language. */
internal sealed interface RowRename {
    data object Renamed : RowRename

    data class NameTaken(val existing: FoodTagEntity, val affectedMeals: Int) : RowRename
}

/** The model of this row in [language], or `null` when it has no typed name and a starter key the app does not know. */
internal fun FoodTagEntity.toTagOrNull(language: AppLanguage): FoodTag? = tagOrNull(id, name, starterKey, language)

/** As [toTagOrNull], with the meal count. */
internal fun FoodTagRow.toUseOrNull(language: AppLanguage): FoodTagUse? =
    tagOrNull(id, name, starterKey, language)?.let { FoodTagUse(it, mealCount) }

private fun tagOrNull(id: String, name: String?, starterKey: String?, language: AppLanguage): FoodTag? {
    val shown = name ?: starterKey?.let(::starterTagKeyOrNull)?.let { TagRules.starterName(it, language) }
    return shown?.let { FoodTag(id, it, starter = starterKey != null) }
}
