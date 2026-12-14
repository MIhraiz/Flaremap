package com.raddware.flaremap.core.data.people

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.AppDatabase
import com.raddware.flaremap.core.data.SettingDao
import com.raddware.flaremap.core.data.SettingEntity
import com.raddware.flaremap.core.testing.SequentialIdGenerator
import com.raddware.flaremap.core.testing.TestClock
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class RoomActivePersonTest {
    @Test
    fun nobodyIsActiveWhileThereIsNobody() = withPeople { _, active, _ ->
        assertEquals(Outcome.Success(null), active.observe().first())
    }

    @Test
    fun theFirstPersonIsActiveAndALaterOneDoesNotTakeOver() = withPeople { people, active, _ ->
        val sam = people.create(SAM).value()
        people.create(ALEX)

        assertEquals(Outcome.Success(sam), active.observe().first())
    }

    @Test
    fun aSelectedPersonIsActiveAndRememberedAcrossStarts() = withPeople { people, active, database ->
        people.create(SAM)
        val alex = people.create(ALEX).value()

        assertEquals(Outcome.Success(Unit), active.select(alex.id))

        assertEquals(Outcome.Success(alex), active.observe().first())
        val restarted = RoomActivePerson(database.personDao(), database.settingDao(), applicationScope())
        assertEquals(Outcome.Success(alex), restarted.observe().first())
    }

    @Test
    fun selectingAnUnknownIdIsNotFoundAndChangesNothing() = withPeople { people, active, _ ->
        val sam = people.create(SAM).value()

        assertEquals(Outcome.Failure(AppError.NotFound), active.select("nobody"))

        assertEquals(Outcome.Success(sam), active.observe().first())
    }

    @Test
    fun deletingTheActivePersonMakesTheFirstRemainingOneActive() = withPeople { people, active, _ ->
        people.create(SAM)
        val alex = people.create(ALEX).value()
        val kim = people.create(ALEX.copy(name = "Kim")).value()
        active.select(kim.id)
        val seen = mutableListOf<Outcome<Person?>>()
        val observer = launch { active.observe().collect { seen += it } }
        advanceUntilIdle()

        people.delete("p1")
        advanceUntilIdle()
        people.delete(kim.id)
        advanceUntilIdle()
        observer.cancel()

        assertEquals(listOf<Outcome<Person?>>(Outcome.Success(kim), Outcome.Success(alex)), seen)
    }

    @Test
    fun aStorageFailureIsAStorageError() = runTest {
        val active = RoomActivePerson(FailingPersonDao { sqliteFailure() }, FailingSettingDao, applicationScope())
        val storage = Outcome.Failure(AppError.Storage)

        assertEquals(storage, active.select("p1"))
        assertEquals(listOf<Outcome<Person?>>(storage), active.observe().toList())
    }

    private fun withPeople(block: suspend TestScope.(PersonRepository, ActivePerson, AppDatabase) -> Unit) =
        withDatabase { database ->
            val scope = applicationScope()
            val people =
                RoomPersonRepository(
                    database.personDao(),
                    database.personEditDao(),
                    SequentialIdGenerator("p"),
                    TestClock(),
                    scope,
                )
            block(people, RoomActivePerson(database.personDao(), database.settingDao(), scope), database)
        }
}

/** Every call fails with a genuine SQLite failure. */
private object FailingSettingDao : SettingDao {
    override fun observe(key: String): Flow<String?> = flow { sqliteFailure() }

    override suspend fun upsert(setting: SettingEntity) = sqliteFailure()

    override suspend fun delete(key: String) = sqliteFailure()
}
