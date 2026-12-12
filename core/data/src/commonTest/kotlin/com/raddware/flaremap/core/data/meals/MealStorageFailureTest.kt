package com.raddware.flaremap.core.data.meals

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.RoomSettingsStore
import com.raddware.flaremap.core.data.illnesses.START
import com.raddware.flaremap.core.data.people.applicationScope
import com.raddware.flaremap.core.data.people.sqliteFailure
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.testing.SequentialIdGenerator
import com.raddware.flaremap.core.testing.TestClock
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class MealStorageFailureTest {
    private val storage = Outcome.Failure(AppError.Storage)

    private fun TestScope.meals(failure: () -> Nothing) =
        RoomMealRepository(FailingMealDao(failure), SequentialIdGenerator("m"), TestClock(START), applicationScope())

    private fun TestScope.usual(failure: () -> Nothing) =
        RoomUsualMealRepository(FailingUsualMealDao(failure), SequentialIdGenerator("u"), applicationScope())

    private fun TestScope.tags(failure: () -> Nothing) = RoomFoodTagRepository(
        FailingFoodTagDao(failure),
        JsonStarterTagRepository(STARTERS),
        RoomSettingsStore(FailingStarterSettingDao(failure), applicationScope()),
        SequentialIdGenerator("t"),
        applicationScope(),
    )

    @Test
    fun aStorageFailureIsAStorageError() = runTest {
        val meals = meals { sqliteFailure() }
        val details = mealDetails()

        assertEquals(storage, meals.create("p1", details))
        assertEquals(storage, meals.createForEach(listOf("p1"), details))
        assertEquals(storage, meals.createFromUsual("u1", START, "UTC"))
        assertEquals(storage, meals.update("m1", details))
        assertEquals(storage, meals.delete("m1"))
        assertEquals(listOf<Outcome<List<Meal>>>(storage), meals.observeDay("p1", 0).toList())
        assertEquals(listOf<Outcome<List<Meal>>>(storage), meals.observeRecent("p1").toList())

        val usual = usual { sqliteFailure() }
        val usualDetails = UsualMealDetails("A", Portion.Small, emptyList())
        assertEquals(storage, usual.create("p1", usualDetails))
        assertEquals(storage, usual.update("u1", usualDetails))
        assertEquals(storage, usual.delete("u1"))
        assertEquals(listOf<Outcome<List<UsualMeal>>>(storage), usual.observe("p1").toList())

        val tags = tags { sqliteFailure() }
        assertEquals(storage, tags.create("A", AppLanguage.English))
        assertEquals(storage, tags.rename("t1", "B", AppLanguage.English))
        assertEquals(storage, tags.merge("t1", "t2"))
        assertEquals(storage, tags.remove("t1"))
        assertEquals(storage, tags.seedStarterTags())
        assertEquals(listOf<Outcome<List<FoodTagUse>>>(storage), tags.observeTags(AppLanguage.English).toList())
    }

    @Test
    fun aFailureOtherThanSqliteIsNotCaught() = runTest {
        val boom = { throw IllegalStateException("not storage") }

        assertFailsWith<IllegalStateException> { meals(boom).delete("m1") }
        assertFailsWith<IllegalStateException> { meals(boom).observeDay("p1", 0).first() }
        assertFailsWith<IllegalStateException> { usual(boom).delete("u1") }
        assertFailsWith<IllegalStateException> { tags(boom).remove("t1") }
    }
}
