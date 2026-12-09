package com.raddware.flaremap.core.data.meals

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.illnesses.START
import com.raddware.flaremap.core.data.illnesses.count
import com.raddware.flaremap.core.data.illnesses.persons
import com.raddware.flaremap.core.data.people.execute
import com.raddware.flaremap.core.data.people.value
import com.raddware.flaremap.core.data.trackers.TrackerEntryDetails
import kotlinx.coroutines.flow.first
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours

class RoomMealRepositoryTest {
    private suspend fun MealFixture.day(personId: String, day: Long = 0) =
        (meals.observeDay(personId, day).first() as Outcome.Success).value

    @Test
    fun aSavedMealIsReadBackWithItsTagsInOrder() = withMeals { m ->
        val a = m.tag("A")
        val b = m.tag("B")

        val meal = m.meals.create(m.people.sam.id, mealDetails(listOf(b, a), name = " Eggs ", eatingOut = true)).value()

        assertEquals("Eggs", meal.name)
        assertEquals(listOf(b, a), meal.tagIds)
        assertEquals(true, meal.eatingOut)
        assertEquals(0L, meal.localDay)
        assertEquals(listOf(meal), m.day(m.people.sam.id))
        assertEquals(Outcome.Success(listOf(meal)), m.meals.observeRange(m.people.sam.id, -1, 1).first())
    }

    @Test
    fun aMealThatBreaksTheRulesIsInvalidAndNothingIsWritten() = withMeals { m ->
        val invalid = Outcome.Failure(AppError.Invalid)

        assertEquals(invalid, m.meals.create(m.people.sam.id, mealDetails(listOf("missing"))))
        assertEquals(invalid, m.meals.create(m.people.sam.id, mealDetails(time = START - 31.days)))
        assertEquals(Outcome.Failure(AppError.NotFound), m.meals.create("nobody", mealDetails()))
        assertEquals(0, m.database.count("meal"))
    }

    @Test
    fun nothingLeaksAcrossPeople() = withMeals { m ->
        val sams = m.meals.create(m.people.sam.id, mealDetails()).value()
        val alexs = m.meals.create(m.people.alex.id, mealDetails(name = "Other")).value()

        assertEquals(listOf(sams), m.day(m.people.sam.id))
        assertEquals(listOf(alexs), m.day(m.people.alex.id))
        assertEquals(listOf(m.people.sam.id, m.people.alex.id), m.database.persons("meal"))
        assertEquals(listOf(sams), (m.meals.observeRecent(m.people.sam.id).first() as Outcome.Success).value)
    }

    @Test
    fun oneRecordPerPersonAllOrNothing() = withMeals { m ->
        val tag = m.tag("A")

        val saved = m.meals.createForEach(listOf(m.people.sam.id, m.people.alex.id), mealDetails(listOf(tag))).value()

        assertEquals(listOf(m.people.sam.id, m.people.alex.id), saved.map { it.personId })
        assertEquals(2, saved.map { it.id }.toSet().size)
        assertEquals(2, m.database.count("meal_tag"))
        m.meals.update(saved.first().id, mealDetails(listOf(tag), name = "Changed")).value()
        assertEquals("Porridge", m.day(m.people.alex.id).single().name)
        assertEquals(
            Outcome.Failure(AppError.NotFound),
            m.meals.createForEach(listOf(m.people.sam.id, "nobody"), mealDetails()),
        )
        assertEquals(Outcome.Failure(AppError.Invalid), m.meals.createForEach(emptyList(), mealDetails()))
        assertEquals(
            Outcome.Failure(AppError.Invalid),
            m.meals.createForEach(listOf(m.people.sam.id, m.people.sam.id), mealDetails()),
        )
        assertEquals(
            Outcome.Failure(AppError.Invalid),
            m.meals.createForEach(listOf(m.people.sam.id), mealDetails(time = START - 40.days)),
        )
        assertEquals(2, m.database.count("meal"))
    }

    @Test
    fun aUsualMealIsLoggedWithItsNamePortionAndTagsAndRemembered() = withMeals { m ->
        val tag = m.tag("A")
        val usual = m.usual.create(m.people.sam.id, UsualMealDetails("Oats", Portion.Large, listOf(tag), true)).value()

        val meal = m.meals.createFromUsual(usual.id, START + 1.hours, "UTC").value()

        assertEquals(Triple("Oats", Portion.Large, listOf(tag)), Triple(meal.name, meal.portion, meal.tagIds))
        assertEquals(usual.id, meal.usualMealId)
        assertEquals(m.people.sam.id, meal.personId)
        assertEquals(Outcome.Failure(AppError.NotFound), m.meals.createFromUsual("missing", START, "UTC"))
        assertEquals(Outcome.Failure(AppError.Invalid), m.meals.createFromUsual(usual.id, START - 40.days, "UTC"))
    }

    @Test
    fun anOldMealCanBeEditedButNotMovedOutOfTheWindow() = withMeals { m ->
        val meal = m.meals.create(m.people.sam.id, mealDetails()).value()
        m.people.clock.advanceBy(40.days)

        val edited = m.meals.update(meal.id, mealDetails(name = "Edited")).value()

        assertEquals("Edited", edited.name)
        assertEquals(meal.localDay, edited.localDay)
        assertEquals(Outcome.Failure(AppError.Invalid), m.meals.update(meal.id, mealDetails(time = START + 1.days)))
        assertEquals(Outcome.Failure(AppError.Invalid), m.meals.update(meal.id, mealDetails(listOf("missing"))))
        assertEquals(Outcome.Failure(AppError.NotFound), m.meals.update("missing", mealDetails()))
        assertEquals(40L, m.meals.update(meal.id, mealDetails(time = START + 40.days)).value().localDay)
    }

    @Test
    fun anUpdateReplacesTheTagRowsWithoutOrphans() = withMeals { m ->
        val a = m.tag("A")
        val b = m.tag("B")
        val meal = m.meals.create(m.people.sam.id, mealDetails(listOf(a, b))).value()

        m.meals.update(meal.id, mealDetails(listOf(b))).value()

        assertEquals(listOf(b), m.day(m.people.sam.id).single().tagIds)
        assertEquals(1, m.database.count("meal_tag"))
    }

    @Test
    fun deletingAMealDeletesItsTagsAndTheDrinksLoggedWithIt() = withMeals { m ->
        val tag = m.tag("A")
        val meal = m.meals.create(m.people.sam.id, mealDetails(listOf(tag))).value()
        m.trackers.add(m.people.sam.id, TrackerEntryDetails("water", START, "UTC", 2, mealId = meal.id)).value()

        assertEquals(Outcome.Success(Unit), m.meals.delete(meal.id))

        assertEquals(0, m.database.count("meal_tag"))
        assertEquals(0, m.database.count("tracker_entry"))
        assertEquals(1, m.database.count("food_tag"))
        assertEquals(Outcome.Failure(AppError.NotFound), m.meals.delete(meal.id))
    }

    @Test
    fun aDrinkCanOnlyBeLoggedWithTheLoggersOwnMeal() = withMeals { m ->
        val alexs = m.meals.create(m.people.alex.id, mealDetails()).value()
        val drink = TrackerEntryDetails("water", START, "UTC", 1, mealId = alexs.id)

        assertEquals(Outcome.Failure(AppError.Invalid), m.trackers.add(m.people.sam.id, drink))
        assertEquals(Outcome.Failure(AppError.Invalid), m.trackers.add(m.people.sam.id, drink.copy(mealId = "missing")))
        assertEquals(
            Outcome.Success(drink.mealId),
            m.trackers.add(m.people.alex.id, drink).let { r -> Outcome.Success((r as Outcome.Success).value.mealId) },
        )
    }

    @Test
    fun deletingAPersonDeletesTheirMealsAndNobodyElses() = withMeals { m ->
        // No pragma is set here: Room turns foreign keys on itself because the entities declare them.
        val tag = m.tag("A")
        m.meals.create(m.people.sam.id, mealDetails(listOf(tag))).value()
        m.meals.create(m.people.alex.id, mealDetails(listOf(tag))).value()
        m.usual.create(m.people.sam.id, UsualMealDetails("Oats", Portion.Small, listOf(tag))).value()

        assertEquals(Outcome.Success(Unit), m.people.people.delete(m.people.sam.id))

        assertEquals(1, m.database.count("meal"))
        assertEquals(1, m.database.count("meal_tag"))
        assertEquals(0, m.database.count("usual_meal"))
        assertEquals(0, m.database.count("usual_meal_tag"))
        assertEquals(1, m.database.count("food_tag"))
    }

    @Test
    fun recentIsTheLastTenDistinctMealsNewestFirstAndNotInTheFuture() = withMeals { m ->
        (1..12).forEach { i ->
            m.meals.create(m.people.sam.id, mealDetails(name = "Meal $i", time = START + i.minutes())).value()
        }
        m.meals.create(m.people.sam.id, mealDetails(name = "Meal 3", time = START + 20.minutes())).value()
        m.meals.create(m.people.sam.id, mealDetails(name = "Later", time = START + 5.hours)).value()
        m.people.clock.advanceBy(2.hours)

        val recent = (m.meals.observeRecent(m.people.sam.id).first() as Outcome.Success).value

        assertEquals(MealRules.RECENT_COUNT, recent.size)
        assertEquals(listOf("Meal 3", "Meal 12", "Meal 11", "Meal 10", "Meal 9"), recent.take(5).map { it.name })
        assertEquals("Meal 4", recent.last().name)
    }

    @Test
    fun recentReadsBeyondTheFirstPageToFindTenDistinctMeals() = withMeals { m ->
        // 150 copies of one meal after nine others: ten distinct meals lie behind more than one page.
        m.database.execute(
            "WITH RECURSIVE n(i) AS (SELECT 1 UNION ALL SELECT i + 1 FROM n WHERE i < 160) " +
                "INSERT INTO meal (id, person_id, name, portion, time, zone_id, local_day, eating_out) " +
                "SELECT 'x' || i, '${m.people.sam.id}', CASE WHEN i <= 9 THEN 'Rare ' || i ELSE 'Same' END, 'm', " +
                "1000 - i, 'UTC', 0, 0 FROM n",
        )
        m.database.execute("UPDATE meal SET time = time + 1000000 WHERE name = 'Same'")
        m.people.clock.advanceBy(100.days)

        val recent = (m.meals.observeRecent(m.people.sam.id).first() as Outcome.Success).value

        assertEquals(10, recent.size)
        assertEquals("Same", recent.first().name)
        assertEquals(9, recent.count { it.name?.startsWith("Rare") == true })
    }

    @Test
    fun anUnknownStoredPortionIsAStorageFailure() = withMeals { m ->
        m.meals.create(m.people.sam.id, mealDetails()).value()
        m.database.execute("UPDATE meal SET portion = 'xl'")

        val storage = Outcome.Failure(AppError.Storage)
        assertEquals(storage, m.meals.observeDay(m.people.sam.id, 0).first())
        assertEquals(storage, m.meals.observeRecent(m.people.sam.id).first())
    }

    @Test
    fun aLongRangeOfMealsIsReadWhateverItsSize() = withMeals { m ->
        m.database.execute(
            "WITH RECURSIVE n(i) AS (SELECT 1 UNION ALL SELECT i + 1 FROM n WHERE i < 40000) " +
                "INSERT INTO meal (id, person_id, name, portion, time, zone_id, local_day, eating_out) " +
                "SELECT 'x' || i, '${m.people.sam.id}', 'Meal', 'm', i, 'UTC', 0, 0 FROM n",
        )
        val tag = m.tag("A")
        m.database.execute("INSERT INTO meal_tag (person_id, meal_id, tag_id) SELECT person_id, id, '$tag' FROM meal")

        val meals = m.day(m.people.sam.id)

        assertEquals(40_000, meals.size)
        assertTrue(meals.all { it.tagIds == listOf(tag) })
    }

    private fun Int.minutes() = kotlin.time.Duration.parse("${this}m")
}
