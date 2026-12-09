package com.raddware.flaremap.core.testing

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.data.meals.FoodTag
import com.raddware.flaremap.core.data.meals.Meal
import com.raddware.flaremap.core.data.meals.UsualMeal
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * The tags, meals and usual meals that [FakeFoodTagRepository], [FakeMealRepository] and [FakeUsualMealRepository]
 * share, so a tag merged or removed in one shows in the others as it does in the real database. Set [failure] to make
 * every call of the three fail with it; a flow collected while it is set emits it once and completes.
 */
public class FakeMealData {
    internal val tagState = MutableStateFlow<List<FoodTag>>(emptyList())
    internal val mealState = MutableStateFlow<List<Meal>>(emptyList())
    internal val usualState = MutableStateFlow<List<UsualMeal>>(emptyList())
    internal var starterTagsSeeded: Boolean = false

    /** Makes every later call fail with this error, until set back to `null`. */
    public var failure: AppError? = null

    /** The tags stored now, in the order they were added. */
    public val tags: List<FoodTag> get() = tagState.value

    /** The meals stored now, in the order they were made. */
    public val meals: List<Meal> get() = mealState.value

    /** The usual meals stored now, in the order they were made. */
    public val usualMeals: List<UsualMeal> get() = usualState.value
}
