package com.raddware.flaremap.core.testing

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.IdGenerator
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.meals.MealRules
import com.raddware.flaremap.core.data.meals.UsualMeal
import com.raddware.flaremap.core.data.meals.UsualMealDetails
import com.raddware.flaremap.core.data.meals.UsualMealRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/**
 * A [UsualMealRepository] in memory for feature tests, applying the same [MealRules] as the real one. Tags and meals
 * are those of [data]. Pass [people] to make an unknown person `AppError.NotFound`; without it every id is accepted.
 */
public class FakeUsualMealRepository(
    private val data: FakeMealData,
    private val ids: IdGenerator = SequentialIdGenerator("usual-"),
    private val people: FakePersonRepository? = null,
) : UsualMealRepository {
    override fun observe(personId: String): Flow<Outcome<List<UsualMeal>>> = flow {
        val error = data.failure
        if (error != null) {
            emit(Outcome.Failure(error))
        } else {
            emitAll(
                data.usualState.map { all ->
                    Outcome.Success(
                        all.filter { it.personId == personId }
                            .sortedWith(compareBy({ !it.favourite }, { it.name.lowercase() }, { it.id })),
                    )
                },
            )
        }
    }

    override suspend fun create(personId: String, details: UsualMealDetails): Outcome<UsualMeal> = unlessFailing {
        val valid = MealRules.validateUsual(details, data.tags.map { it.id }.toSet())
        when {
            people != null && people.people.none { it.id == personId } -> Outcome.Failure(AppError.NotFound)

            valid == null -> Outcome.Failure(AppError.Invalid)

            else -> {
                val meal = UsualMeal(ids.next(), personId, valid.name, valid.portion, valid.favourite, valid.tagIds)
                data.usualState.update { it + meal }
                Outcome.Success(meal)
            }
        }
    }

    override suspend fun update(usualMealId: String, details: UsualMealDetails): Outcome<UsualMeal> = unlessFailing {
        val current = data.usualMeals.firstOrNull { it.id == usualMealId }
        val valid = MealRules.validateUsual(details, data.tags.map { it.id }.toSet())
        when {
            current == null -> Outcome.Failure(AppError.NotFound)

            valid == null -> Outcome.Failure(AppError.Invalid)

            else -> {
                val meal = current.copy(
                    name = valid.name,
                    portion = valid.portion,
                    favourite = valid.favourite,
                    tagIds = valid.tagIds,
                )
                data.usualState.update { all -> all.map { if (it.id == usualMealId) meal else it } }
                Outcome.Success(meal)
            }
        }
    }

    override suspend fun delete(usualMealId: String): Outcome<Unit> = unlessFailing {
        if (data.usualMeals.none { it.id == usualMealId }) return@unlessFailing Outcome.Failure(AppError.NotFound)
        data.usualState.update { all -> all.filterNot { it.id == usualMealId } }
        data.mealState.update { all ->
            all.map { if (it.usualMealId == usualMealId) it.copy(usualMealId = null) else it }
        }
        Outcome.Success(Unit)
    }

    private inline fun <T> unlessFailing(work: () -> Outcome<T>): Outcome<T> =
        data.failure?.let { Outcome.Failure(it) } ?: work()
}
