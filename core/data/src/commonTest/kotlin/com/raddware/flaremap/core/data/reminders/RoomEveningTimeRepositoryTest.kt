package com.raddware.flaremap.core.data.reminders

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.AppDatabase
import com.raddware.flaremap.core.data.illnesses.IllnessFixture
import com.raddware.flaremap.core.data.illnesses.count
import com.raddware.flaremap.core.data.illnesses.fixture
import com.raddware.flaremap.core.data.people.PersonSettingDao
import com.raddware.flaremap.core.data.people.PersonSettingEntity
import com.raddware.flaremap.core.data.people.applicationScope
import com.raddware.flaremap.core.data.people.execute
import com.raddware.flaremap.core.data.people.foreground
import com.raddware.flaremap.core.data.people.sqliteFailure
import com.raddware.flaremap.core.data.people.value
import com.raddware.flaremap.core.data.people.withDatabase
import com.raddware.flaremap.core.data.sleep.FailingPersonSettingDao
import com.raddware.flaremap.core.data.sleep.RoomWorkDaysRepository
import com.raddware.flaremap.core.data.sleep.WEEKDAYS
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** S924 and ADR 0014, decision 6, on a real database. */
class RoomEveningTimeRepositoryTest {
    @Test
    fun thereIsNoTimeUntilThePersonSetsOneAndEachPersonHasTheirOwn() = withEvening { database, f, evening ->
        assertEquals(Outcome.Success(null), evening.observe(f.sam.id).first())

        assertEquals(Outcome.Success(Unit), evening.set(f.sam.id, EIGHT_PM))

        assertEquals(Outcome.Success(EIGHT_PM), evening.observe(f.sam.id).first())
        assertEquals(Outcome.Success(null), evening.observe(f.alex.id).first())
        assertEquals("1200", database.personSettingDao().get(f.sam.id, "evening_minute"))
    }

    @Test
    fun settingNoneRemovesThatPersonsTimeAndNothingElse() = withEvening { database, f, evening ->
        val workDays = RoomWorkDaysRepository(database.personSettingDao(), applicationScope())
        workDays.set(f.sam.id, WEEKDAYS).value()
        evening.set(f.sam.id, EIGHT_PM).value()
        evening.set(f.alex.id, EIGHT_PM).value()

        assertEquals(Outcome.Success(Unit), evening.set(f.sam.id, null))
        assertEquals(Outcome.Success(Unit), evening.set(f.sam.id, null), "none twice")

        assertEquals(Outcome.Success(null), evening.observe(f.sam.id).first())
        assertEquals(Outcome.Success(EIGHT_PM), evening.observe(f.alex.id).first())
        assertEquals(Outcome.Success(WEEKDAYS), workDays.observe(f.sam.id).first())
    }

    @Test
    fun storingAnotherSettingOfThePersonDoesNotEmitTheTimeAgain() = withEvening { database, f, evening ->
        val workDays = RoomWorkDaysRepository(database.personSettingDao(), applicationScope())
        val seen = mutableListOf<Outcome<Int?>>()
        val observer = launch { evening.observe(f.sam.id).collect { seen += it } }
        advanceUntilIdle()

        workDays.set(f.sam.id, WEEKDAYS).value()
        advanceUntilIdle()
        evening.set(f.sam.id, EIGHT_PM).value()
        advanceUntilIdle()
        observer.cancel()

        assertEquals(listOf<Outcome<Int?>>(Outcome.Success(null), Outcome.Success(EIGHT_PM)), seen)
    }

    @Test
    fun onlyAMinuteOfTheDayIsStored() = withEvening { database, f, evening ->
        for (outside in listOf(-1, 1440)) {
            assertEquals(Outcome.Failure(AppError.Invalid), evening.set(f.sam.id, outside), "$outside")
        }
        assertEquals(0, database.count("person_setting"))
        for (inside in listOf(0, 1439)) {
            assertEquals(Outcome.Success(Unit), evening.set(f.sam.id, inside), "$inside")
            assertEquals(Outcome.Success(inside), evening.observe(f.sam.id).first())
        }
    }

    @Test
    fun anUnknownPersonIsNotFoundAndNothingIsStored() = withEvening { database, _, evening ->
        assertEquals(Outcome.Failure(AppError.NotFound), evening.set("nobody", EIGHT_PM))
        assertEquals(Outcome.Failure(AppError.NotFound), evening.set("nobody", null))
        assertEquals(0, database.count("person_setting"))
    }

    @Test
    fun theTimeGoesWithItsPersonAndStaysWhenTheSettingsAreDeleted() = withEvening { database, f, evening ->
        evening.set(f.sam.id, EIGHT_PM).value()
        evening.set(f.alex.id, EIGHT_PM).value()

        database.execute("DELETE FROM setting")
        assertEquals(Outcome.Success(EIGHT_PM), evening.observe(f.sam.id).first())

        f.people.delete(f.sam.id).value()
        assertEquals(Outcome.Success(null), evening.observe(f.sam.id).first())
        assertEquals(Outcome.Success(EIGHT_PM), evening.observe(f.alex.id).first())
    }

    @Test
    fun anUnreadableStoredValueIsAStorageError() = withEvening { database, f, evening ->
        evening.set(f.sam.id, EIGHT_PM).value()
        for (broken in listOf("", "20:00", "1440", "-1")) {
            database.execute("UPDATE person_setting SET value = '$broken'")

            val seen = evening.observe(f.sam.id).toList()

            assertEquals(listOf<Outcome<Int?>>(Outcome.Failure(AppError.Storage)), seen, "'$broken'")
        }
    }

    @Test
    fun aStorageFailureIsAStorageErrorAndAnythingElseIsNotCaught() = runTest {
        val storage = Outcome.Failure(AppError.Storage)
        val failing = RoomEveningTimeRepository(FailingPersonSettingDao { sqliteFailure() }, applicationScope())
        val broken = RoomEveningTimeRepository(FailingPersonSettingDao { error("a bug") }, applicationScope())

        assertEquals(storage, failing.set("p1", EIGHT_PM))
        assertEquals(storage, failing.set("p1", null))
        assertEquals(listOf<Outcome<Int?>>(storage), failing.observe("p1").toList())
        assertFailsWith<IllegalStateException> { broken.set("p1", EIGHT_PM) }
    }

    @Test
    fun aCancelledCallerStillGetsTheTimeStored() = withEvening { database, f, evening ->
        val gate = CompletableDeferred<Unit>()
        val gated = object : PersonSettingDao by database.personSettingDao() {
            override suspend fun put(setting: PersonSettingEntity) {
                gate.await()
                database.personSettingDao().put(setting)
            }
        }
        val caller = foreground().launch {
            RoomEveningTimeRepository(gated, applicationScope()).set(f.sam.id, EIGHT_PM)
        }
        runCurrent()

        caller.cancel()
        gate.complete(Unit)
        advanceUntilIdle()

        assertTrue(caller.isCancelled)
        assertEquals(Outcome.Success(EIGHT_PM), evening.observe(f.sam.id).first())
    }

    private fun withEvening(block: suspend TestScope.(AppDatabase, IllnessFixture, EveningTimeRepository) -> Unit) =
        withDatabase { database ->
            val evening = RoomEveningTimeRepository(database.personSettingDao(), applicationScope())
            block(database, fixture(database), evening)
        }

    private companion object {
        const val EIGHT_PM = 20 * 60
    }
}
