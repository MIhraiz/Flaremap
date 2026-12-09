package com.raddware.flaremap.core.data.meals

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.illnesses.START
import com.raddware.flaremap.core.data.illnesses.count
import com.raddware.flaremap.core.data.people.value
import kotlinx.coroutines.flow.first
import kotlin.test.Test
import kotlin.test.assertEquals

class RoomUsualMealRepositoryTest {
    private suspend fun MealFixture.listed(personId: String) =
        (usual.observe(personId).first() as Outcome.Success).value

    @Test
    fun favouritesComeFirstThenByNameIgnoringCase() = withMeals { m ->
        val tag = m.tag("A")
        m.usual.create(m.people.sam.id, UsualMealDetails("pasta", Portion.Medium, listOf(tag))).value()
        m.usual.create(m.people.sam.id, UsualMealDetails("Bread", Portion.Small, emptyList())).value()
        val zucchini = UsualMealDetails("Zucchini", Portion.Large, emptyList(), favourite = true)
        m.usual.create(m.people.sam.id, zucchini).value()

        assertEquals(listOf("Zucchini", "Bread", "pasta"), m.listed(m.people.sam.id).map { it.name })
        assertEquals(listOf(tag), m.listed(m.people.sam.id).last().tagIds)
    }

    @Test
    fun aBadUsualMealIsInvalidAndAnUnknownPersonIsNotFound() = withMeals { m ->
        assertEquals(
            Outcome.Failure(AppError.Invalid),
            m.usual.create(m.people.sam.id, UsualMealDetails(" ", Portion.Small, emptyList())),
        )
        assertEquals(
            Outcome.Failure(AppError.Invalid),
            m.usual.create(m.people.sam.id, UsualMealDetails("A", Portion.Small, listOf("missing"))),
        )
        assertEquals(
            Outcome.Failure(AppError.NotFound),
            m.usual.create("nobody", UsualMealDetails("A", Portion.Small, emptyList())),
        )
        assertEquals(0, m.database.count("usual_meal"))
    }

    @Test
    fun anUpdateReplacesTheRowsAndMealsAlreadyLoggedKeepWhatTheyHave() = withMeals { m ->
        val tag = m.tag("A")
        val usual = m.usual.create(m.people.sam.id, UsualMealDetails("Oats", Portion.Small, listOf(tag))).value()
        val meal = m.meals.createFromUsual(usual.id, START, "UTC").value()

        val updated = m.usual.update(usual.id, UsualMealDetails("Porridge", Portion.Large, emptyList(), true)).value()

        assertEquals(UsualMeal(usual.id, m.people.sam.id, "Porridge", Portion.Large, true, emptyList()), updated)
        assertEquals(0, m.database.count("usual_meal_tag"))
        assertEquals(
            Triple("Oats", Portion.Small, listOf(tag)),
            (m.meals.observeDay(m.people.sam.id, 0).first().value().single()).let {
                Triple(it.name, it.portion, it.tagIds)
            },
        )
        assertEquals(meal.id, m.meals.observeDay(m.people.sam.id, 0).first().value().single().id)
        assertEquals(
            Outcome.Failure(AppError.NotFound),
            m.usual.update("missing", UsualMealDetails("A", Portion.Small, emptyList())),
        )
        assertEquals(
            Outcome.Failure(AppError.Invalid),
            m.usual.update(usual.id, UsualMealDetails("", Portion.Small, emptyList())),
        )
    }

    @Test
    fun deletingAUsualMealKeepsTheMealsLoggedFromItAndForgetsIt() = withMeals { m ->
        val usual = m.usual.create(m.people.sam.id, UsualMealDetails("Oats", Portion.Small, emptyList())).value()
        m.meals.createFromUsual(usual.id, START, "UTC").value()

        assertEquals(Outcome.Success(Unit), m.usual.delete(usual.id))

        assertEquals(null, m.meals.observeDay(m.people.sam.id, 0).first().value().single().usualMealId)
        assertEquals(Outcome.Failure(AppError.NotFound), m.usual.delete(usual.id))
    }

    @Test
    fun nothingLeaksAcrossPeople() = withMeals { m ->
        m.usual.create(m.people.sam.id, UsualMealDetails("Oats", Portion.Small, emptyList())).value()

        assertEquals(emptyList(), m.listed(m.people.alex.id))
    }
}
