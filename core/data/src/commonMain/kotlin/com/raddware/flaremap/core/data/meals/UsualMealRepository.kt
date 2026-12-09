package com.raddware.flaremap.core.data.meals

import com.raddware.flaremap.core.common.Outcome
import kotlinx.coroutines.flow.Flow

/**
 * The usual meals of each person: favourites first, then by name. Scoped to one person (DATA-04); the other rules are
 * those of [MealRepository].
 */
public interface UsualMealRepository {
    /** The person's usual meals, favourites first and then by name, then each change. */
    public fun observe(personId: String): Flow<Outcome<List<UsualMeal>>>

    /** `AppError.NotFound` for an unknown person, `AppError.Invalid` for details [MealRules.validateUsual] refuses. */
    public suspend fun create(personId: String, details: UsualMealDetails): Outcome<UsualMeal>

    /** Replaces what the usual meal holds. Meals already logged from it keep what they have. */
    public suspend fun update(usualMealId: String, details: UsualMealDetails): Outcome<UsualMeal>

    /** Deletes it. Meals logged from it stay, and forget it. */
    public suspend fun delete(usualMealId: String): Outcome<Unit>
}
