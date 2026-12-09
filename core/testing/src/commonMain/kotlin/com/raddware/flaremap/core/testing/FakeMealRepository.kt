package com.raddware.flaremap.core.testing

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.IdGenerator
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.meals.Meal
import com.raddware.flaremap.core.data.meals.MealDetails
import com.raddware.flaremap.core.data.meals.MealRepository
import com.raddware.flaremap.core.data.meals.MealRules
import com.raddware.flaremap.core.data.meals.ValidMeal
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * A [MealRepository] in memory for feature tests, applying the same [MealRules] as the real one. Tags and usual meals
 * are those of [data]. Pass [people] to make an unknown person `AppError.NotFound` as the real one does; without it
 * every person id is accepted. Deleting a person does not remove meals here. A meal deleted here does not remove
 * tracker entries logged with it: the fakes of the two repositories are separate.
 */
public class FakeMealRepository(
    private val data: FakeMealData,
    private val ids: IdGenerator = SequentialIdGenerator("meal-"),
    private val clock: Clock = TestClock(),
    private val people: FakePersonRepository? = null,
) : MealRepository {
    override fun observeDay(personId: String, epochDay: Long): Flow<Outcome<List<Meal>>> =
        observeRange(personId, epochDay, epochDay)

    override fun observeRange(personId: String, fromDay: Long, toDay: Long): Flow<Outcome<List<Meal>>> = orFailure(
        data.mealState.map { all ->
            Outcome.Success(
                all.filter { it.personId == personId && it.localDay in fromDay..toDay }.sortedWith(oldestFirst),
            )
        },
    )

    override fun observeRecent(personId: String): Flow<Outcome<List<Meal>>> = orFailure(
        data.mealState.map { all ->
            val now = clock.now()
            val mine = all.filter { it.personId == personId && it.time <= now }
            Outcome.Success(MealRules.recent(mine.sortedWith(oldestFirst.reversed())))
        },
    )

    override suspend fun create(personId: String, details: MealDetails): Outcome<Meal> = unlessFailing {
        when (val saved = saveFor(listOf(personId), details, usualMealId = null)) {
            is Outcome.Success -> Outcome.Success(saved.value.single())
            is Outcome.Failure -> saved
        }
    }

    override suspend fun createForEach(personIds: List<String>, details: MealDetails): Outcome<List<Meal>> =
        unlessFailing {
            if (personIds.isEmpty() || personIds.toSet().size != personIds.size) {
                Outcome.Failure(AppError.Invalid)
            } else {
                saveFor(personIds, details, usualMealId = null)
            }
        }

    override suspend fun createFromUsual(usualMealId: String, time: Instant, zoneId: String): Outcome<Meal> =
        unlessFailing {
            val usual = data.usualMeals.firstOrNull { it.id == usualMealId }
            if (usual == null) {
                Outcome.Failure(AppError.NotFound)
            } else {
                val details = MealDetails(usual.name, usual.portion, time, zoneId, false, usual.tagIds)
                when (val saved = saveFor(listOf(usual.personId), details, usualMealId)) {
                    is Outcome.Success -> Outcome.Success(saved.value.single())
                    is Outcome.Failure -> saved
                }
            }
        }

    override suspend fun update(mealId: String, details: MealDetails): Outcome<Meal> = unlessFailing {
        val current = data.meals.firstOrNull { it.id == mealId }
        if (current == null) return@unlessFailing Outcome.Failure(AppError.NotFound)
        val valid = MealRules.validate(details, clock.now(), data.tags.map { it.id }.toSet(), current.localDay)
        if (valid == null) return@unlessFailing Outcome.Failure(AppError.Invalid)
        val meal = valid.toMeal(current.id, current.personId, current.usualMealId)
        data.mealState.update { all -> all.map { if (it.id == mealId) meal else it } }
        Outcome.Success(meal)
    }

    override suspend fun delete(mealId: String): Outcome<Unit> = unlessFailing {
        if (data.meals.none { it.id == mealId }) return@unlessFailing Outcome.Failure(AppError.NotFound)
        data.mealState.update { all -> all.filterNot { it.id == mealId } }
        Outcome.Success(Unit)
    }

    private fun saveFor(personIds: List<String>, details: MealDetails, usualMealId: String?): Outcome<List<Meal>> {
        val valid = MealRules.validate(details, clock.now(), data.tags.map { it.id }.toSet())
        return when {
            people != null && personIds.any { id -> people.people.none { it.id == id } } ->
                Outcome.Failure(AppError.NotFound)

            valid == null -> Outcome.Failure(AppError.Invalid)

            else -> {
                val meals = personIds.map { valid.toMeal(ids.next(), it, usualMealId) }
                data.mealState.update { it + meals }
                Outcome.Success(meals)
            }
        }
    }

    private inline fun <T> unlessFailing(work: () -> Outcome<T>): Outcome<T> =
        data.failure?.let { Outcome.Failure(it) } ?: work()

    private fun <T> orFailure(values: Flow<Outcome<T>>): Flow<Outcome<T>> = flow {
        val error = data.failure
        if (error != null) emit(Outcome.Failure(error)) else emitAll(values)
    }

    private companion object {
        val oldestFirst: Comparator<Meal> = compareBy({ it.time }, { it.id })
    }
}

private fun ValidMeal.toMeal(id: String, personId: String, usualMealId: String?) = Meal(
    id = id,
    personId = personId,
    name = details.name,
    portion = details.portion,
    time = details.time,
    zoneId = details.zoneId,
    localDay = localDay,
    eatingOut = details.eatingOut,
    usualMealId = usualMealId,
    tagIds = details.tagIds,
)
