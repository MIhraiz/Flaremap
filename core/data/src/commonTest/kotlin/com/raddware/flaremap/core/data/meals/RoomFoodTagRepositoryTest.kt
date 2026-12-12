package com.raddware.flaremap.core.data.meals

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.ArabicDataStrings
import com.raddware.flaremap.core.data.EnglishDataStrings
import com.raddware.flaremap.core.data.illnesses.count
import com.raddware.flaremap.core.data.illnesses.fixture
import com.raddware.flaremap.core.data.people.value
import com.raddware.flaremap.core.data.people.withDatabase
import com.raddware.flaremap.core.localization.AppLanguage
import kotlinx.coroutines.flow.first
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RoomFoodTagRepositoryTest {
    private suspend fun MealFixture.uses(language: AppLanguage = AppLanguage.English) =
        (tags.observeTags(language).first() as Outcome.Success).value

    private suspend fun MealFixture.names(language: AppLanguage = AppLanguage.English) =
        uses(language).map { it.tag.name }

    /** Seeds the fixture's three starter tags and returns their ids. */
    private suspend fun MealFixture.seeded(): Map<StarterTagKey, String> {
        tags.seedStarterTags().value()
        val ids = uses().associate { it.tag.name to it.tag.id }
        return listOf(StarterTagKey.Dairy, StarterTagKey.Gluten, StarterTagKey.TreeNuts)
            .associateWith { ids.getValue(english(it)) }
    }

    private fun english(key: StarterTagKey) = EnglishDataStrings.tags.tag(key)

    private fun arabic(key: StarterTagKey) = ArabicDataStrings.tags.tag(key)

    @Test
    fun aCustomTagIsAddedOnceWhateverTheCase() = withMeals { m ->
        val created = m.tags.create("  Mustard ", AppLanguage.English).value() as TagCreation.Created

        assertEquals(FoodTag(created.tag.id, "Mustard", starter = false), created.tag)
        assertEquals(TagCreation.Existing(created.tag), m.tags.create("MUSTARD", AppLanguage.English).value())
        assertEquals(Outcome.Failure(AppError.Invalid), m.tags.create("   ", AppLanguage.English))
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

        val refused = m.tags.rename(milk, "dairy", AppLanguage.English).value()

        assertEquals(TagRename.NameTaken(FoodTag(dairy, "Dairy", false), affectedMeals = 2), refused)
        assertEquals(listOf("Dairy", "Milk"), m.uses().map { it.tag.name })
    }

    @Test
    fun renamingChangesTheNameEverywhereAndAllowsAnotherCaseOfItsOwnName() = withMeals { m ->
        val milk = m.tag("Milk")
        val meal = m.meals.create(m.people.sam.id, mealDetails(listOf(milk))).value()

        assertEquals(TagRename.Renamed, m.tags.rename(milk, "MILK", AppLanguage.English).value())
        assertEquals(TagRename.Renamed, m.tags.rename(milk, "Cow milk", AppLanguage.English).value())

        assertEquals(listOf("Cow milk" to 1), m.uses().map { it.tag.name to it.mealCount })
        assertEquals(listOf(milk), (m.meals.observeDay(m.people.sam.id, 0).first().value()).single().tagIds)
        assertEquals(meal.id, m.meals.observeDay(m.people.sam.id, 0).first().value().single().id)
        assertEquals(Outcome.Failure(AppError.NotFound), m.tags.rename("missing", "X", AppLanguage.English))
        assertEquals(Outcome.Failure(AppError.Invalid), m.tags.rename(milk, " ", AppLanguage.English))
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

        assertEquals(listOf("Dairy", "Gluten", "Tree nuts"), m.names())
        assertTrue(m.uses().all { it.tag.starter })
        m.tags.remove(m.uses().first().tag.id)
        m.tags.seedStarterTags()
        assertEquals(listOf("Gluten", "Tree nuts"), m.names())
    }

    @Test
    fun aStarterNameAUserAlreadyHasIsSkipped() = withMeals { m ->
        m.tag("dairy")

        assertEquals(Outcome.Success(Unit), m.tags.seedStarterTags())

        assertEquals(listOf("dairy", "Gluten", "Tree nuts"), m.names())
        assertEquals(listOf(false, true, true), m.uses().map { it.tag.starter })
    }

    @Test
    fun anUnrenamedStarterTagFollowsTheLanguageAskedFor() = withMeals { m ->
        val ids = m.seeded()

        val inEnglish = m.uses(AppLanguage.English).associate { it.tag.id to it.tag.name }
        val inArabic = m.uses(AppLanguage.Arabic).associate { it.tag.id to it.tag.name }
        assertEquals(ids.entries.associate { (key, id) -> id to english(key) }, inEnglish)
        assertEquals(ids.entries.associate { (key, id) -> id to arabic(key) }, inArabic)
        assertEquals(m.names(AppLanguage.Arabic).sortedBy(TagRules::key), m.names(AppLanguage.Arabic))
        assertEquals(listOf(true, true, true), m.uses(AppLanguage.Arabic).map { it.tag.starter })
        assertEquals(3, m.database.count("food_tag"))
    }

    @Test
    fun aRenamedStarterTagKeepsTheTypedNameInEveryLanguage() = withMeals { m ->
        val ids = m.seeded()
        val dairy = ids.getValue(StarterTagKey.Dairy)

        assertEquals(TagRename.Renamed, m.tags.rename(dairy, "Milk", AppLanguage.Arabic).value())

        AppLanguage.entries.forEach { language ->
            val tag = m.uses(language).single { it.tag.id == dairy }.tag
            assertEquals(FoodTag(dairy, "Milk", starter = true), tag, "$language")
        }
        val gluten = ids.getValue(StarterTagKey.Gluten)
        assertEquals(arabic(StarterTagKey.Gluten), m.uses(AppLanguage.Arabic).single { it.tag.id == gluten }.tag.name)
    }

    @Test
    fun aStarterTagRenamedToOneOfItsOwnNamesKeepsThatNameInEveryLanguage() = withMeals { m ->
        val dairy = m.seeded().getValue(StarterTagKey.Dairy)

        assertEquals(TagRename.Renamed, m.tags.rename(dairy, arabic(StarterTagKey.Dairy), AppLanguage.English).value())

        assertEquals(arabic(StarterTagKey.Dairy), m.uses().single { it.tag.id == dairy }.tag.name)
        assertEquals(arabic(StarterTagKey.Dairy), m.uses(AppLanguage.Arabic).single { it.tag.id == dairy }.tag.name)
    }

    @Test
    fun anUnrenamedStarterTagOwnsItsNameInEveryLanguage() = withMeals { m ->
        val ids = m.seeded()
        val dairy = ids.getValue(StarterTagKey.Dairy)
        val milk = m.tag("Milk")

        val sameLanguage = m.tags.create(english(StarterTagKey.Dairy).uppercase(), AppLanguage.English).value()
        assertEquals(TagCreation.Existing(FoodTag(dairy, english(StarterTagKey.Dairy), true)), sameLanguage)
        val otherLanguage = m.tags.create(arabic(StarterTagKey.Dairy), AppLanguage.English).value()
        assertEquals(TagCreation.Existing(FoodTag(dairy, english(StarterTagKey.Dairy), true)), otherLanguage)
        val refused = m.tags.rename(milk, english(StarterTagKey.Gluten), AppLanguage.Arabic).value()
        val gluten = FoodTag(ids.getValue(StarterTagKey.Gluten), arabic(StarterTagKey.Gluten), true)
        assertEquals(TagRename.NameTaken(gluten, affectedMeals = 0), refused)
        val starterToStarter = m.tags.rename(dairy, arabic(StarterTagKey.TreeNuts), AppLanguage.English).value()
        assertTrue(starterToStarter is TagRename.NameTaken)

        AppLanguage.entries.forEach { language ->
            val names = m.names(language).map(TagRules::key)
            assertEquals(names.size, names.toSet().size, "$language shows a name twice: $names")
        }
    }

    @Test
    fun theNamesOfARenamedStarterTagAreFreeAgain() = withMeals { m ->
        val dairy = m.seeded().getValue(StarterTagKey.Dairy)
        m.tags.rename(dairy, "Milk", AppLanguage.English).value()

        val created = m.tags.create(arabic(StarterTagKey.Dairy), AppLanguage.English).value()

        assertTrue(created is TagCreation.Created)
        assertTrue(m.tags.create(english(StarterTagKey.Dairy), AppLanguage.Arabic).value() is TagCreation.Created)
        assertEquals(5, m.names(AppLanguage.Arabic).size)
    }

    @Test
    fun aStarterWhoseNameInAnotherLanguageAUserAlreadyHasIsSkipped() = withMeals { m ->
        m.tag(arabic(StarterTagKey.Gluten))

        m.tags.seedStarterTags().value()

        assertEquals(listOf(false, true, true), m.uses().sortedBy { it.tag.starter }.map { it.tag.starter })
        assertTrue(m.names().none { it == english(StarterTagKey.Gluten) })
        assertEquals(3, m.database.count("food_tag"))
    }

    @Test
    fun aBrokenStarterFileIsUnexpectedAndSeedsNothing() = withDatabase { database ->
        val m = mealFixture(database, starters = "{", f = fixture(database))

        assertEquals(Outcome.Failure(AppError.Unexpected), m.tags.seedStarterTags())
        assertEquals(0, database.count("food_tag"))
    }
}
