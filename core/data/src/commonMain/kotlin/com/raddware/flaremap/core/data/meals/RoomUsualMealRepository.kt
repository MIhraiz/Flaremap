package com.raddware.flaremap.core.data.meals

import androidx.sqlite.SQLiteException
import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.ApplicationScope
import com.raddware.flaremap.core.common.IdGenerator
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.people.storageFailures
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.koin.core.annotation.Single

/**
 * [UsualMealRepository] over the usual meal tables. A failure of SQLite itself ([SQLiteException]) becomes
 * [AppError.Storage] (ARCH-03); anything else is a programming error and is not caught. Writes run on the
 * [ApplicationScope] (MVI-11).
 */
@Single
internal class RoomUsualMealRepository(
    private val dao: UsualMealDao,
    private val ids: IdGenerator,
    private val applicationScope: ApplicationScope,
) : UsualMealRepository {
    override fun observe(personId: String): Flow<Outcome<List<UsualMeal>>> = dao.observeChanges(personId)
        .map { dao.loadAll(personId).toOutcome() }
        .storageFailures()

    override suspend fun create(personId: String, details: UsualMealDetails): Outcome<UsualMeal> = write {
        val valid = MealRules.validateUsual(details, dao.knownTagIds().toSet())
        when {
            !dao.personExists(personId) -> Outcome.Failure(AppError.NotFound)

            valid == null -> Outcome.Failure(AppError.Invalid)

            else -> {
                val row = valid.toRow(ids.next(), personId)
                val tags = valid.tagIds.map { UsualMealTagEntity(personId, row.id, it) }
                dao.save(row, tags)
                LoadedUsualMeals(listOf(row), tags).toOutcome().single()
            }
        }
    }

    override suspend fun update(usualMealId: String, details: UsualMealDetails): Outcome<UsualMeal> = write {
        val current = dao.get(usualMealId)
        val valid = MealRules.validateUsual(details, dao.knownTagIds().toSet())
        when {
            current == null -> Outcome.Failure(AppError.NotFound)

            valid == null -> Outcome.Failure(AppError.Invalid)

            else -> {
                val row = valid.toRow(current.id, current.personId)
                val tags = valid.tagIds.map { UsualMealTagEntity(current.personId, current.id, it) }
                when (dao.replace(row, tags)) {
                    0 -> Outcome.Failure(AppError.NotFound)
                    else -> LoadedUsualMeals(listOf(row), tags).toOutcome().single()
                }
            }
        }
    }

    override suspend fun delete(usualMealId: String): Outcome<Unit> = write {
        when (dao.delete(usualMealId)) {
            0 -> Outcome.Failure(AppError.NotFound)
            else -> Outcome.Success(Unit)
        }
    }

    private suspend fun <T> write(work: suspend () -> Outcome<T>): Outcome<T> = applicationScope.finish {
        try {
            work()
        } catch (_: SQLiteException) {
            Outcome.Failure(AppError.Storage)
        }
    }
}

private fun LoadedUsualMeals.toOutcome(): Outcome<List<UsualMeal>> =
    toUsualMealsOrNull()?.let { Outcome.Success(it) } ?: Outcome.Failure(AppError.Storage)

private fun Outcome<List<UsualMeal>>.single(): Outcome<UsualMeal> = when (this) {
    is Outcome.Success -> Outcome.Success(value.single())
    is Outcome.Failure -> this
}

private fun UsualMealDetails.toRow(id: String, personId: String) =
    UsualMealEntity(id, personId, name, portion.storedName, favourite)
