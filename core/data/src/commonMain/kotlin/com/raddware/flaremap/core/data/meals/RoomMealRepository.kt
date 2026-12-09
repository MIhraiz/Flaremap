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
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * [MealRepository] over the meal tables. A failure of SQLite itself ([SQLiteException]) becomes [AppError.Storage]
 * (ARCH-03); anything else is a programming error and is not caught. Writes run on the [ApplicationScope] (MVI-11). A
 * meal is checked by [MealRules] against the tags that exist just before it is written.
 */
@Single
internal class RoomMealRepository(
    private val dao: MealDao,
    private val ids: IdGenerator,
    private val clock: Clock,
    private val applicationScope: ApplicationScope,
) : MealRepository {
    override fun observeDay(personId: String, epochDay: Long): Flow<Outcome<List<Meal>>> =
        observeRange(personId, epochDay, epochDay)

    override fun observeRange(personId: String, fromDay: Long, toDay: Long): Flow<Outcome<List<Meal>>> =
        dao.observeChanges(personId)
            .map { dao.loadRange(personId, fromDay, toDay).toOutcome() }
            .storageFailures()

    override fun observeRecent(personId: String): Flow<Outcome<List<Meal>>> = dao.observeChanges(personId)
        .map {
            dao.loadRecent(personId, clock.now().toEpochMilliseconds())?.let { recent -> Outcome.Success(recent) }
                ?: Outcome.Failure(AppError.Storage)
        }
        .storageFailures()

    override suspend fun create(personId: String, details: MealDetails): Outcome<Meal> = write {
        when (val saved = saveFor(listOf(personId), details, usualMealId = null)) {
            is Outcome.Success -> Outcome.Success(saved.value.single())
            is Outcome.Failure -> saved
        }
    }

    override suspend fun createForEach(personIds: List<String>, details: MealDetails): Outcome<List<Meal>> = write {
        if (personIds.isEmpty() || personIds.toSet().size != personIds.size) {
            Outcome.Failure(AppError.Invalid)
        } else {
            saveFor(personIds, details, usualMealId = null)
        }
    }

    override suspend fun createFromUsual(usualMealId: String, time: Instant, zoneId: String): Outcome<Meal> = write {
        val usual = dao.usualMeal(usualMealId)
        val portion = Portion.entries.firstOrNull { it.storedName == usual?.portion }
        when {
            usual == null -> Outcome.Failure(AppError.NotFound)

            portion == null -> Outcome.Failure(AppError.Storage)

            else -> {
                val details = MealDetails(usual.name, portion, time, zoneId, false, dao.usualMealTagIds(usualMealId))
                when (val saved = saveFor(listOf(usual.personId), details, usualMealId)) {
                    is Outcome.Success -> Outcome.Success(saved.value.single())
                    is Outcome.Failure -> saved
                }
            }
        }
    }

    override suspend fun update(mealId: String, details: MealDetails): Outcome<Meal> = write {
        val current = dao.loadMeal(mealId).meals.firstOrNull() ?: return@write Outcome.Failure(AppError.NotFound)
        val valid = MealRules.validate(details, clock.now(), dao.knownTagIds().toSet(), current.localDay)
        if (valid == null) return@write Outcome.Failure(AppError.Invalid)
        val row = valid.toRow(current.id, current.personId, current.usualMealId)
        val tags = valid.details.tagIds.map { MealTagEntity(current.personId, current.id, it) }
        when (dao.replace(row, tags)) {
            0 -> Outcome.Failure(AppError.NotFound)
            else -> LoadedMeals(listOf(row), tags).toOutcome().single()
        }
    }

    override suspend fun delete(mealId: String): Outcome<Unit> = write {
        when (dao.deleteMeal(mealId)) {
            0 -> Outcome.Failure(AppError.NotFound)
            else -> Outcome.Success(Unit)
        }
    }

    /** One record per person for [details], all or nothing; validated once, the people checked first. */
    private suspend fun saveFor(
        personIds: List<String>,
        details: MealDetails,
        usualMealId: String?,
    ): Outcome<List<Meal>> {
        val valid = MealRules.validate(details, clock.now(), dao.knownTagIds().toSet())
        return when {
            personIds.any { !dao.personExists(it) } -> Outcome.Failure(AppError.NotFound)

            valid == null -> Outcome.Failure(AppError.Invalid)

            else -> {
                val rows = personIds.map { personId ->
                    val row = valid.toRow(ids.next(), personId, usualMealId)
                    row to valid.details.tagIds.map { MealTagEntity(personId, row.id, it) }
                }
                dao.saveAll(rows)
                LoadedMeals(rows.map { it.first }, rows.flatMap { it.second }).toOutcome()
            }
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

private fun LoadedMeals.toOutcome(): Outcome<List<Meal>> =
    toMealsOrNull()?.let { Outcome.Success(it) } ?: Outcome.Failure(AppError.Storage)

private fun Outcome<List<Meal>>.single(): Outcome<Meal> = when (this) {
    is Outcome.Success -> Outcome.Success(value.single())
    is Outcome.Failure -> this
}

private fun ValidMeal.toRow(id: String, personId: String, usualMealId: String?) = MealEntity(
    id = id,
    personId = personId,
    name = details.name,
    portion = details.portion.storedName,
    time = details.time.toEpochMilliseconds(),
    zoneId = details.zoneId,
    localDay = localDay,
    eatingOut = details.eatingOut,
    usualMealId = usualMealId,
)
