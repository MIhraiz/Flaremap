package com.raddware.flaremap.core.testing

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.data.meals.FoodTag
import com.raddware.flaremap.core.data.meals.Meal
import com.raddware.flaremap.core.data.meals.StarterTagKey
import com.raddware.flaremap.core.data.meals.TagRules
import com.raddware.flaremap.core.data.meals.UsualMeal
import com.raddware.flaremap.core.localization.AppLanguage
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * The tags, meals and usual meals that [FakeFoodTagRepository], [FakeMealRepository] and [FakeUsualMealRepository]
 * share, so a tag merged or removed in one shows in the others as it does in the real database. Set [failure] to make
 * every call of the three fail with it; a flow collected while it is set emits it once and completes.
 */
public class FakeMealData {
    internal val tagState = MutableStateFlow<List<FakeTag>>(emptyList())
    internal val mealState = MutableStateFlow<List<Meal>>(emptyList())
    internal val usualState = MutableStateFlow<List<UsualMeal>>(emptyList())
    internal var starterTagsSeeded: Boolean = false

    /** Makes every later call fail with this error, until set back to `null`. */
    public var failure: AppError? = null

    /** The tags stored now, in the order they were added, named in [language]. */
    public fun tags(language: AppLanguage = AppLanguage.English): List<FoodTag> =
        tagState.value.mapNotNull { it.toTag(language) }

    internal val tagIds: Set<String> get() = tagState.value.map { it.id }.toSet()

    /** The meals stored now, in the order they were made. */
    public val meals: List<Meal> get() = mealState.value

    /** The usual meals stored now, in the order they were made. */
    public val usualMeals: List<UsualMeal> get() = usualState.value
}

/**
 * A stored tag as the real table holds it: [typedName] is `null` for a starter tag nobody has renamed, which then shows
 * its [starter] name in the language asked for.
 */
internal data class FakeTag(val id: String, val typedName: String?, val starter: StarterTagKey?) {
    fun toTag(language: AppLanguage): FoodTag? =
        (typedName ?: starter?.let { TagRules.starterName(it, language) })?.let { FoodTag(id, it, starter != null) }
}
