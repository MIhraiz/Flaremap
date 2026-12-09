package com.raddware.flaremap.core.data.meals

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.illnesses.count
import com.raddware.flaremap.core.data.illnesses.fixture
import com.raddware.flaremap.core.data.people.value
import com.raddware.flaremap.core.data.people.withDatabase
import kotlinx.coroutines.flow.first
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RoomFoodTagRepositoryTest {
    private suspend fun MealFixture.uses() = (tags.observeTags().first() as Outcome.Success).value

    @Test
    fun aCustomTagIsAddedOnceWhateverTheCase() = withMeals { m ->
        val created = m.tags.create("  Mustard ").value() as TagCreation.Created

        assertEquals(FoodTag(created.tag.id, "Mustard", starter = false), created.tag)
        assertEquals(TagCreation.Existing(created.tag), m.tags.create("MUSTARD").value())
        assertEquals(Outcome.Failure(AppError.Invalid), m.tags.create("   "))
        assertEquals(1, m.database.count("food_tag"))
    }

    @Test
    fun theListIsSharedSoNoCallTakesAPersonAndNoRowHasOne() = withMeals { m ->
        m.tag("Mustard")
        m.people.people.delete(m.people.sam.id)

        assertEquals(listOf("Mustard"), m.uses().map { it.tag.name })
    }

    @Test
    fun renamingToATakenNameIsRefusedWithTheMealsAMergeWouldMove() = withMeals { m ->
        val dairy = m.tag("Dairy")
        val milk = m.tag("Milk")
        m.meals.create(m.people.sam.id, mealDetails(listOf(milk))).value()
        m.meals.create(m.people.alex.id, mealDetails(listOf(milk, dairy))).value()

        val refused = m.tags.rename(milk, "dairy").value()

        assertEquals(TagRename.NameTaken(FoodTag(dairy, "Dairy", false), affectedMeals = 2), refused)
        assertEquals(listOf("Dairy", "Milk"), m.uses().map { it.tag.name })
    }

    @Test
    fun renamingChangesTheNameEverywhereAndAllowsAnotherCaseOfItsOwnName() = withMeals { m ->
        val milk = m.tag("Milk")
        val meal = m.meals.create(m.people.sam.id, mealDetails(listOf(milk))).value()

        assertEquals(TagRename.Renamed, m.tags.rename(milk, "MILK").value())
        assertEquals(TagRename.Renamed, m.tags.rename(milk, "Cow milk").value())

        assertEquals(listOf("Cow milk" to 1), m.uses().map { it.tag.name to it.mealCount })
        assertEquals(listOf(milk), (m.meals.observeDay(m.people.sam.id, 0).first().value()).single().tagIds)
        assertEquals(meal.id, m.meals.observeDay(m.people.sam.id, 0).first().value().single().id)
        assertEquals(Outcome.Failure(AppError.NotFound), m.tags.rename("missing", "X"))
        assertEquals(Outcome.Failure(AppError.Invalid), m.tags.rename(milk, " "))
    }

    @Test
    fun mergingMovesEveryMealAndUsualMealAndReturnsTheCount() = withMeals { m ->
        val dairy = m.tag("Dairy")
        val milk = m.tag("Milk")
        val oat = m.tag("Oat")
        val onlyMilk = m.meals.create(m.people.sam.id, mealDetails(listOf(milk, oat))).value()
        val both = m.meals.create(m.people.alex.id, mealDetails(listOf(milk, dairy), name = "B")).value()
        m.meals.create(m.people.sam.id, mealDetails(listOf(oat), name = "C")).value()
        m.usual.create(m.people.sam.id, UsualMealDetails("Latte", Portion.Small, listOf(milk, dairy))).value()

        assertEquals(2, m.tags.merge(milk, dairy).value())

        assertEquals(listOf("Dairy" to 2, "Oat" to 2), m.uses().map { it.tag.name to it.mealCount })
        val sams = m.meals.observeDay(m.people.sam.id, 0).first().value().associateBy { it.id }
        assertEquals(listOf(oat, dairy), sams.getValue(onlyMilk.id).tagIds.sortedBy { it == dairy })
        assertEquals(
            listOf(dairy),
            m.meals.observeDay(m.people.alex.id, 0).first().value().single { it.id == both.id }.tagIds,
        )
        assertEquals(listOf(dairy), m.usual.observe(m.people.sam.id).first().value().single().tagIds)
        assertEquals(Outcome.Failure(AppError.Invalid), m.tags.merge(dairy, dairy))
        assertEquals(Outcome.Failure(AppError.NotFound), m.tags.merge("missing", dairy))
        assertEquals(Outcome.Failure(AppError.NotFound), m.tags.merge(dairy, "missing"))
    }

    @Test
    fun removingTakesTheTagOffEveryMealAndReturnsTheCount() = withMeals { m ->
        val milk = m.tag("Milk")
        val oat = m.tag("Oat")
        m.meals.create(m.people.sam.id, mealDetails(listOf(milk, oat))).value()
        m.meals.create(m.people.alex.id, mealDetails(listOf(milk), name = "B")).value()

        assertEquals(2, m.tags.remove(milk).value())

        assertEquals(listOf("Oat" to 1), m.uses().map { it.tag.name to it.mealCount })
        assertEquals(listOf(oat), m.meals.observeDay(m.people.sam.id, 0).first().value().single().tagIds)
        assertEquals(Outcome.Failure(AppError.NotFound), m.tags.remove(milk))
    }

    @Test
    fun theStarterTagsAreAddedOnceAndARemovedOneDoesNotComeBack() = withMeals { m ->
        assertEquals(Outcome.Success(Unit), m.tags.seedStarterTags())
        assertEquals(Outcome.Success(Unit), m.tags.seedStarterTags())

        assertEquals(listOf("Dairy", "Gluten", "Nuts"), m.uses().map { it.tag.name })
        assertTrue(m.uses().all { it.tag.starter })
        m.tags.remove(m.uses().first().tag.id)
        m.tags.seedStarterTags()
        assertEquals(listOf("Gluten", "Nuts"), m.uses().map { it.tag.name })
    }

    @Test
    fun aStarterNameAUserAlreadyHasIsSkipped() = withMeals { m ->
        m.tag("dairy")

        assertEquals(Outcome.Success(Unit), m.tags.seedStarterTags())

        assertEquals(listOf("dairy", "Gluten", "Nuts"), m.uses().map { it.tag.name })
        assertEquals(listOf(false, true, true), m.uses().map { it.tag.starter })
    }

    @Test
    fun aBrokenStarterFileIsUnexpectedAndSeedsNothing() = withDatabase { database ->
        val m = mealFixture(database, starters = "{", f = fixture(database))

        assertEquals(Outcome.Failure(AppError.Unexpected), m.tags.seedStarterTags())
        assertEquals(0, database.count("food_tag"))
    }
}
