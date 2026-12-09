package com.raddware.flaremap.core.data.meals

import com.raddware.flaremap.core.common.Outcome
import kotlinx.coroutines.flow.Flow

/**
 * The meals of each person (SPEC B2). Every call is scoped to one person (DATA-04). Every write runs to the end even
 * if its caller is cancelled (MVI-11). A storage failure is `AppError.Storage`; a flow emits it once and completes
 * (ARCH-03). What can be saved is decided by [MealRules]; anything else is `AppError.Invalid` and nothing changes.
 */
public interface MealRepository {
    /** The person's meals on the local day [epochDay], earliest first, then each change. */
    public fun observeDay(personId: String, epochDay: Long): Flow<Outcome<List<Meal>>>

    /** The person's meals from local day [fromDay] to [toDay], both included, earliest first, then each change. */
    public fun observeRange(personId: String, fromDay: Long, toDay: Long): Flow<Outcome<List<Meal>>>

    /** The person's [MealRules.RECENT_COUNT] most recent distinct meals, newest first, then each change. */
    public fun observeRecent(personId: String): Flow<Outcome<List<Meal>>>

    /** Saves a meal for the person. `AppError.NotFound` for an unknown person. */
    public suspend fun create(personId: String, details: MealDetails): Outcome<Meal>

    /**
     * Saves the same meal once for each person: one record per person, each editable alone (08-b3). All or nothing.
     * Returns them in the order of [personIds]. `AppError.Invalid` for no person or a repeated one,
     * `AppError.NotFound` when any is unknown.
     */
    public suspend fun createForEach(personIds: List<String>, details: MealDetails): Outcome<List<Meal>>

    /**
     * Logs a usual meal at [time] with its name, portion and tags, for its person, and remembers it as the meal's
     * usual meal. `AppError.NotFound` for an unknown usual meal; `AppError.Invalid` for a time [MealRules] refuses.
     */
    public suspend fun createFromUsual(usualMealId: String, time: kotlin.time.Instant, zoneId: String): Outcome<Meal>

    /**
     * Replaces what the meal holds, keeping its id and person. A meal older than 30 days can be edited, but not moved
     * to another day beyond that window. `AppError.NotFound` for an unknown id.
     */
    public suspend fun update(mealId: String, details: MealDetails): Outcome<Meal>

    /** Deletes the meal, its tag rows and the tracker entries logged with it. `AppError.NotFound` if unknown. */
    public suspend fun delete(mealId: String): Outcome<Unit>
}
