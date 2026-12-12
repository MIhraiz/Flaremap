package com.raddware.flaremap.core.data.meals

import kotlin.time.Instant

/** How much was eaten: small, medium or large (SPEC B2). [storedName] is the stored key. */
public enum class Portion(internal val storedName: String) {
    Small("s"),
    Medium("m"),
    Large("l"),
}

/**
 * One meal of one person. [time] is the instant and [zoneId] the zone it was logged in; [localDay] is the local day
 * (days since 1970-01-01) worked out from both when it was saved. [tagIds] are ids of the shared food tags, in the
 * order they were saved. [usualMealId] is the usual meal it was logged from, if any and if that meal still exists.
 */
public data class Meal(
    val id: String,
    val personId: String,
    val name: String?,
    val portion: Portion,
    val time: Instant,
    val zoneId: String,
    val localDay: Long,
    val eatingOut: Boolean,
    val usualMealId: String?,
    val tagIds: List<String>,
)

/** What a caller gives to log or change a meal. */
public data class MealDetails(
    val name: String?,
    val portion: Portion,
    val time: Instant,
    val zoneId: String,
    val eatingOut: Boolean,
    val tagIds: List<String>,
)

/** A saved meal that is logged again in one tap (SPEC B2). */
public data class UsualMeal(
    val id: String,
    val personId: String,
    val name: String,
    val portion: Portion,
    val favourite: Boolean,
    val tagIds: List<String>,
)

/** What a caller gives to save or change a usual meal. */
public data class UsualMealDetails(
    val name: String,
    val portion: Portion,
    val tagIds: List<String>,
    val favourite: Boolean = false,
)

/**
 * A food tag. There is one list for the whole device, shared by every person (owner, 2026-12-09, Q10): the app's
 * starter tags and any the users add. [starter] tells the two apart. [name] is in the language the caller asked for: a
 * starter tag nobody has renamed shows its starter name in that language, any other tag the name someone typed.
 */
public data class FoodTag(val id: String, val name: String, val starter: Boolean)

/** A tag with the number of meals, of anyone, that carry it. */
public data class FoodTagUse(val tag: FoodTag, val mealCount: Int)

/** The result of adding a tag. A name is the same as another when it differs only in case (see [TagRules]). */
public sealed interface TagCreation {
    public data class Created(val tag: FoodTag) : TagCreation

    /** A tag with this name exists already, so none was added. */
    public data class Existing(val tag: FoodTag) : TagCreation
}

/** The result of renaming a tag. */
public sealed interface TagRename {
    public data object Renamed : TagRename

    /**
     * Another tag has the name, so nothing changed. The caller may offer to merge into [existing]; [affectedMeals] is
     * the number of meals that carry the tag being renamed, which a merge moves (owner, 2026-12-09, Q11a).
     */
    public data class NameTaken(val existing: FoodTag, val affectedMeals: Int) : TagRename
}
