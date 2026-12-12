package com.raddware.flaremap.core.data.meals

import com.raddware.flaremap.core.data.AppDatabase
import com.raddware.flaremap.core.data.RoomSettingsStore
import com.raddware.flaremap.core.data.illnesses.IllnessFixture
import com.raddware.flaremap.core.data.illnesses.START
import com.raddware.flaremap.core.data.illnesses.fixture
import com.raddware.flaremap.core.data.people.applicationScope
import com.raddware.flaremap.core.data.people.value
import com.raddware.flaremap.core.data.people.withDatabase
import com.raddware.flaremap.core.data.trackers.BuiltInTrackers
import com.raddware.flaremap.core.data.trackers.JsonTrackerDefinitionRepository
import com.raddware.flaremap.core.data.trackers.RoomTrackerRepository
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.testing.SequentialIdGenerator
import kotlinx.coroutines.test.TestScope
import kotlin.time.Instant

internal const val STARTERS = """{ "version": 1, "tags": [
  { "key": "dairy" }, { "key": "gluten" }, { "key": "tree_nuts" } ] }"""

/** The real repositories of the meal area over one database, with the people `Sam` and `Alex` made. */
internal class MealFixture(
    val database: AppDatabase,
    val people: IllnessFixture,
    val tags: RoomFoodTagRepository,
    val meals: RoomMealRepository,
    val usual: RoomUsualMealRepository,
    val trackers: RoomTrackerRepository,
) {
    /** Adds a custom tag and returns its id. */
    suspend fun tag(name: String): String =
        ((tags.create(name, AppLanguage.English).value()) as TagCreation.Created).tag.id
}

internal fun TestScope.mealFixture(database: AppDatabase, starters: String = STARTERS, f: IllnessFixture): MealFixture {
    val scope = applicationScope()
    return MealFixture(
        database,
        f,
        RoomFoodTagRepository(
            database.foodTagDao(),
            JsonStarterTagRepository(starters),
            RoomSettingsStore(database.settingDao(), scope),
            SequentialIdGenerator("t"),
            scope,
        ),
        RoomMealRepository(database.mealDao(), SequentialIdGenerator("m"), f.clock, scope),
        RoomUsualMealRepository(database.usualMealDao(), SequentialIdGenerator("u"), scope),
        RoomTrackerRepository(
            database.trackerDao(),
            JsonTrackerDefinitionRepository(BuiltInTrackers.JSON),
            SequentialIdGenerator("k"),
            f.clock,
            scope,
        ),
    )
}

internal fun withMeals(block: suspend TestScope.(MealFixture) -> Unit) = withDatabase { database ->
    block(mealFixture(database, f = fixture(database)))
}

internal fun mealDetails(
    tagIds: List<String> = emptyList(),
    name: String? = "Porridge",
    portion: Portion = Portion.Medium,
    time: Instant = START,
    eatingOut: Boolean = false,
) = MealDetails(name, portion, time, "UTC", eatingOut, tagIds)
