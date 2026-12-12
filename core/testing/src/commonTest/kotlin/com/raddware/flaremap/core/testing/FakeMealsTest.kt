package com.raddware.flaremap.core.testing

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.meals.FoodTag
import com.raddware.flaremap.core.data.meals.MealDetails
import com.raddware.flaremap.core.data.meals.MealRules
import com.raddware.flaremap.core.data.meals.Portion
import com.raddware.flaremap.core.data.meals.StarterTagKey
import com.raddware.flaremap.core.data.meals.TagCreation
import com.raddware.flaremap.core.data.meals.TagRename
import com.raddware.flaremap.core.data.meals.TagRules
import com.raddware.flaremap.core.data.meals.UsualMealDetails
import com.raddware.flaremap.core.localization.AppLanguage
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

class FakeMealsTest {
    private val clock = TestClock(Instant.parse("2026-12-06T12:00:00Z"))
    private val data = FakeMealData()
    private val starters = FakeStarterTagRepository(listOf(StarterTagKey.Dairy, StarterTagKey.TreeNuts))
    private val tags = FakeFoodTagRepository(data, starters, SequentialIdGenerator("t"))
    private val meals = FakeMealRepository(data, SequentialIdGenerator("m"), clock)
    private val usual = FakeUsualMealRepository(data, SequentialIdGenerator("u"))

    private suspend fun tag(name: String) =
        ((tags.create(name, AppLanguage.English) as Outcome.Success).value as TagCreation.Created).tag.id

    private fun details(vararg tagIds: String, name: String? = "Oats", time: Instant = clock.now()) =
        MealDetails(name, Portion.Small, time, "UTC", false, tagIds.toList())

    private suspend fun uses(language: AppLanguage = AppLanguage.English) =
        (tags.observeTags(language).first() as Outcome.Success).value

    private fun name(key: StarterTagKey, language: AppLanguage) = TagRules.starterName(key, language)

    @Test
    fun aTagIsAddedOnceWhateverTheCaseAndTheListIsSharedByEveryone() = runTest {
        val a = tag("Dairy")

        assertEquals(
            TagCreation.Existing(FoodTag(a, "Dairy", false)),
            (tags.create("DAIRY", AppLanguage.English) as Outcome.Success).value,
        )
        assertEquals(Outcome.Failure(AppError.Invalid), tags.create(" ", AppLanguage.English))
        assertEquals(listOf("Dairy"), uses().map { it.tag.name })
    }

    @Test
    fun renamingToATakenNameIsRefusedWithTheAffectedMealsAndMergeMovesThem() = runTest {
        val dairy = tag("Dairy")
        val milk = tag("Milk")
        meals.create("p1", details(milk)).let { it as Outcome.Success }
        meals.create("p2", details(milk, dairy, name = "B")).let { it as Outcome.Success }

        val refused = (tags.rename(milk, "dairy", AppLanguage.English) as Outcome.Success).value
        assertEquals(TagRename.NameTaken(FoodTag(dairy, "Dairy", false), 2), refused)
        assertEquals(Outcome.Success(2), tags.merge(milk, dairy))

        assertEquals(listOf("Dairy" to 2), uses().map { it.tag.name to it.mealCount })
        assertEquals(listOf(listOf(dairy), listOf(dairy)), data.meals.map { it.tagIds })
    }

    @Test
    fun removingAndRenamingAndSeedingFollowTheRealRules() = runTest {
        val milk = tag("Milk")
        meals.create("p1", details(milk))

        assertEquals(Outcome.Success(TagRename.Renamed), tags.rename(milk, "MILK", AppLanguage.English))
        assertEquals(Outcome.Success(1), tags.remove(milk))
        assertEquals(Outcome.Failure(AppError.NotFound), tags.remove(milk))
        assertEquals(emptyList(), data.meals.single().tagIds)
        assertEquals(Outcome.Success(Unit), tags.seedStarterTags())
        tags.remove(uses().first().tag.id)
        tags.seedStarterTags()
        assertEquals(listOf("Tree nuts"), uses().map { it.tag.name })
    }

    @Test
    fun aStarterTagFollowsTheLanguageUntilRenamedAndOwnsItsNamesInEveryLanguage() = runTest {
        tags.seedStarterTags()
        val dairy = uses().single { it.tag.name == name(StarterTagKey.Dairy, AppLanguage.English) }.tag.id
        val nuts = uses().single { it.tag.id != dairy }.tag.id

        assertEquals(
            listOf(StarterTagKey.Dairy, StarterTagKey.TreeNuts).map { name(it, AppLanguage.Arabic) }.sorted(),
            uses(AppLanguage.Arabic).map { it.tag.name }.sorted(),
        )
        val dairyInEnglish = FoodTag(dairy, name(StarterTagKey.Dairy, AppLanguage.English), starter = true)
        val nutsInArabic = FoodTag(nuts, name(StarterTagKey.TreeNuts, AppLanguage.Arabic), starter = true)
        assertEquals(
            Outcome.Success(TagCreation.Existing(dairyInEnglish)),
            tags.create(name(StarterTagKey.Dairy, AppLanguage.Arabic), AppLanguage.English),
        )
        assertEquals(
            Outcome.Success(TagRename.NameTaken(nutsInArabic, 0)),
            tags.rename(dairy, name(StarterTagKey.TreeNuts, AppLanguage.English), AppLanguage.Arabic),
        )

        assertEquals(Outcome.Success(TagRename.Renamed), tags.rename(dairy, "Milk", AppLanguage.English))
        AppLanguage.entries.forEach { language ->
            assertEquals("Milk", uses(language).single { it.tag.id == dairy }.tag.name)
        }
        assertEquals(name(StarterTagKey.TreeNuts, AppLanguage.Arabic), data.tags(AppLanguage.Arabic).last().name)
    }

    @Test
    fun mealsFollowTheMealRules() = runTest {
        val a = tag("A")
        val invalid = Outcome.Failure(AppError.Invalid)

        assertEquals(invalid, meals.create("p1", details("missing")))
        assertEquals(invalid, meals.create("p1", details(a, time = clock.now() - 31.days)))
        assertEquals(
            listOf("p1", "p2"),
            (meals.createForEach(listOf("p1", "p2"), details(a)) as Outcome.Success).value.map { it.personId },
        )
        assertEquals(invalid, meals.createForEach(listOf("p1", "p1"), details(a)))
        assertEquals(2, data.meals.size)
    }

    @Test
    fun anOldMealCanBeEditedButNotMovedOutOfTheWindow() = runTest {
        val meal = (meals.create("p1", details()) as Outcome.Success).value
        clock.advanceBy(40.days)

        assertEquals(
            "Edited",
            (meals.update(meal.id, details(name = "Edited", time = meal.time)) as Outcome.Success).value.name,
        )
        assertEquals(Outcome.Failure(AppError.Invalid), meals.update(meal.id, details(time = meal.time + 1.days)))
        assertEquals(Outcome.Failure(AppError.NotFound), meals.update("missing", details()))
    }

    @Test
    fun recentIsTheLastTenDistinctMealsAndUsualMealsAreLoggedFromTheirSaving() = runTest {
        (1..12).forEach { meals.create("p1", details(name = "Meal $it", time = clock.now() - (20 - it).days.div(100))) }
        val u =
            (usual.create("p1", UsualMealDetails("Oats", Portion.Large, emptyList(), true)) as Outcome.Success).value

        assertEquals(MealRules.RECENT_COUNT, (meals.observeRecent("p1").first() as Outcome.Success).value.size)
        val logged = (meals.createFromUsual(u.id, clock.now(), "UTC") as Outcome.Success).value
        assertEquals(Triple("Oats", Portion.Large, u.id), Triple(logged.name, logged.portion, logged.usualMealId))
        assertEquals(Outcome.Success(Unit), usual.delete(u.id))
        assertEquals(null, data.meals.last().usualMealId)
    }

    @Test
    fun aFailureIsReturnedByEveryCallAndEmittedOnceByFlows() = runTest {
        data.failure = AppError.Storage
        val storage = Outcome.Failure(AppError.Storage)

        assertEquals(storage, meals.create("p1", details()))
        assertEquals(storage, tags.create("A", AppLanguage.English))
        assertEquals(storage, usual.delete("u1"))
        assertEquals(listOf(storage), meals.observeDay("p1", 0).toList())
        assertEquals(listOf(storage), tags.observeTags(AppLanguage.English).toList())
        assertEquals(listOf(storage), usual.observe("p1").toList())
    }
}
