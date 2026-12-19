package com.raddware.flaremap.core.data.onboarding

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.AppDatabase
import com.raddware.flaremap.core.data.RoomSettingsStore
import com.raddware.flaremap.core.data.SettingDao
import com.raddware.flaremap.core.data.SettingEntity
import com.raddware.flaremap.core.data.SettingKey
import com.raddware.flaremap.core.data.SettingsStore
import com.raddware.flaremap.core.data.people.ALEX
import com.raddware.flaremap.core.data.people.SAM
import com.raddware.flaremap.core.data.people.applicationScope
import com.raddware.flaremap.core.data.people.execute
import com.raddware.flaremap.core.data.people.foreground
import com.raddware.flaremap.core.data.people.sqliteFailure
import com.raddware.flaremap.core.data.people.value
import com.raddware.flaremap.core.data.people.withDatabase
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** ADR 0014, decision 1, on a real database. */
class RoomOnboardingProgressTest {
    private val nobody: Outcome<StartPoint> =
        Outcome.Success(StartPoint.Onboarding(OnboardingStep.Name, nobody = true))
    private val app: Outcome<StartPoint> = Outcome.Success(StartPoint.App)
    private val storage = Outcome.Failure(AppError.Storage)

    private fun at(step: OnboardingStep): Outcome<StartPoint> =
        Outcome.Success(StartPoint.Onboarding(step, nobody = false))

    private suspend fun TestScope.start(database: AppDatabase) = progress(database).observeStart().first()

    @Test
    fun aFirstInstallStartsAtTheNameStepAndAnInstallWithPeopleInTheApp() = withDatabase { database ->
        assertEquals(nobody, start(database))

        people(database).create(SAM).value()

        assertEquals(app, start(database))
    }

    @Test
    fun anUnfinishedOnboardingContinuesAtEachStepUntilItIsFinished() = withDatabase { database ->
        people(database).create(SAM).value()
        val progress = progress(database)
        for (step in OnboardingStep.entries) {
            assertEquals(Outcome.Success(Unit), progress.moveTo(step))

            assertEquals(OnboardingRules.markerOf(step), database.marker())
            assertEquals(at(step), start(database))
        }

        assertEquals(Outcome.Success(Unit), progress.finish())

        assertNull(database.marker())
        assertEquals(app, start(database))
    }

    @Test
    fun theStepCanBeStoredBeforeAnyoneExistsAndWaitsForThePerson() = withDatabase { database ->
        assertEquals(Outcome.Success(Unit), progress(database).moveTo(OnboardingStep.Illnesses))

        assertEquals("illnesses", database.marker())
        assertEquals(nobody, start(database))

        people(database).create(SAM).value()

        assertEquals(at(OnboardingStep.Illnesses), start(database))
    }

    @Test
    fun aHiddenPersonCountsAsSomeone() = withDatabase { database ->
        val alex = people(database).create(ALEX).value()
        people(database).setHidden(alex.id, hidden = true).value()

        assertEquals(app, start(database))
    }

    @Test
    fun withEveryoneDeletedItStartsAtTheNameStepWhateverTheMarkerSays() = withDatabase { database ->
        people(database).create(SAM).value()
        progress(database).moveTo(OnboardingStep.Trackers).value()

        database.execute("DELETE FROM person")

        assertEquals("trackers", database.marker())
        assertEquals(nobody, start(database))
    }

    @Test
    fun withTheSettingsDeletedAndThePeopleKeptItStartsInTheApp() = withDatabase { database ->
        people(database).create(SAM).value()
        settings(database).put(SettingKey.ThemeMode, "dark").value()

        database.execute("DELETE FROM setting")

        assertEquals(app, start(database))
    }

    @Test
    fun aMarkerThisBuildDoesNotKnowStartsAtTheNameStepWithSomeone() = withDatabase { database ->
        people(database).create(SAM).value()
        settings(database).put(SettingKey.OnboardingStep, "allergies").value()

        assertEquals(at(OnboardingStep.Name), start(database))
    }

    /** An unrelated write to the same tables gives no new value. */
    @Test
    fun eachChangeOfTheStartIsSeenOnce() = withDatabase { database ->
        val progress = progress(database)
        val seen = mutableListOf<Outcome<StartPoint>>()
        val observer = launch { progress.observeStart().collect { seen += it } }
        advanceUntilIdle()

        progress.moveTo(OnboardingStep.Illnesses).value()
        people(database).create(SAM).value()
        advanceUntilIdle()
        settings(database).put(SettingKey.ThemeMode, "dark").value()
        advanceUntilIdle()
        progress.moveTo(OnboardingStep.Trackers).value()
        advanceUntilIdle()
        progress.finish().value()
        advanceUntilIdle()
        database.execute("DELETE FROM person")
        advanceUntilIdle()
        observer.cancel()

        assertEquals(listOf(nobody, at(OnboardingStep.Illnesses), at(OnboardingStep.Trackers), app, nobody), seen)
    }

    /**
     * The person and the marker come from one [StoredStart] and nothing else (S980): the settings refuse to be read,
     * and this empty database would answer "nobody" to any other read.
     */
    @Test
    fun theStartIsWorkedOutFromTheOneReadOfBoth() = withDatabase { database ->
        val stored = listOf(StoredStart(anyone = true, marker = "trackers"), StoredStart(anyone = true, marker = null))
        val dao = object : OnboardingDao by database.onboardingDao() {
            override fun observeStart(markerKey: String): Flow<StoredStart> = stored.asFlow()
        }
        val unreadable = object : SettingsStore by settings(database) {
            override fun observe(key: SettingKey): Flow<Outcome<String?>> = error("the marker is read by itself")
        }

        val seen = RoomOnboardingProgress(dao, unreadable).observeStart().toList()

        assertEquals(listOf(at(OnboardingStep.Trackers), app), seen)
    }

    @Test
    fun aFailedReadOfEitherTableIsOneStorageErrorAndNeverNobody() {
        for (table in listOf("person", "setting")) {
            withDatabase { database ->
                people(database).create(SAM).value()
                database.execute("ALTER TABLE $table RENAME TO gone")

                assertEquals(listOf<Outcome<StartPoint>>(storage), progress(database).observeStart().toList(), table)
            }
        }
    }

    @Test
    fun aFailedWriteIsAStorageErrorAndTheStepStaysAsItWas() = withDatabase { database ->
        people(database).create(SAM).value()
        progress(database).moveTo(OnboardingStep.Metrics).value()
        val failing = object : SettingDao by database.settingDao() {
            override suspend fun upsert(setting: SettingEntity) = sqliteFailure()

            override suspend fun delete(key: String) = sqliteFailure()
        }
        val progress =
            RoomOnboardingProgress(database.onboardingDao(), RoomSettingsStore(failing, applicationScope()))

        assertEquals(storage, progress.moveTo(OnboardingStep.Trackers))
        assertEquals(storage, progress.finish())

        assertEquals(at(OnboardingStep.Metrics), start(database))
    }

    @Test
    fun aCancelledCallerStillGetsItsStepStoredAndItsOnboardingFinished() = withDatabase { database ->
        val gates = List(2) { CompletableDeferred<Unit>() }
        val gated = object : SettingDao by database.settingDao() {
            override suspend fun upsert(setting: SettingEntity) {
                gates[0].await()
                database.settingDao().upsert(setting)
            }

            override suspend fun delete(key: String) {
                gates[1].await()
                database.settingDao().delete(key)
            }
        }
        val progress = RoomOnboardingProgress(database.onboardingDao(), RoomSettingsStore(gated, applicationScope()))

        val move = foreground().launch { progress.moveTo(OnboardingStep.WorkDays) }
        runCurrent()
        move.cancel()
        gates[0].complete(Unit)
        advanceUntilIdle()
        assertTrue(move.isCancelled)
        assertEquals("work_days", database.marker())

        val finish = foreground().launch { progress.finish() }
        runCurrent()
        finish.cancel()
        gates[1].complete(Unit)
        advanceUntilIdle()
        assertTrue(finish.isCancelled)
        assertNull(database.marker())
    }
}
