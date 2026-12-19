package com.raddware.flaremap.core.data.onboarding

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.AppDatabase
import com.raddware.flaremap.core.data.illnesses.ECZEMA
import com.raddware.flaremap.core.data.illnesses.FLARE_TODAY
import com.raddware.flaremap.core.data.illnesses.ITCH
import com.raddware.flaremap.core.data.illnesses.IllnessFixture
import com.raddware.flaremap.core.data.illnesses.count
import com.raddware.flaremap.core.data.illnesses.fixture
import com.raddware.flaremap.core.data.illnesses.ids
import com.raddware.flaremap.core.data.people.RoomActivePerson
import com.raddware.flaremap.core.data.people.applicationScope
import com.raddware.flaremap.core.data.people.execute
import com.raddware.flaremap.core.data.people.foreground
import com.raddware.flaremap.core.data.people.value
import com.raddware.flaremap.core.data.people.withDatabase
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** S926, S982 and ADR 0014, decision 2: what onboarding may delete, on a real database. Sam is being set up. */
class RoomOnboardingIllnessesTest {
    private val invalid = Outcome.Failure(AppError.Invalid)

    @Test
    fun anIllnessOfThisOnboardingIsGoneWithItsMetricsAndNotArchived() = withOnboarding { database, f ->
        val kept = f.add(f.sam.id, "Kept")
        val unticked = f.add(f.sam.id, "Unticked")

        assertEquals(Outcome.Success(Unit), illnesses(database).remove(unticked))

        assertEquals(listOf(kept), database.ids("illness"))
        assertEquals(METRICS, f.metrics.observeActive(kept).first().value().size)
        assertEquals(METRICS, database.count("metric"), "the metrics left are the kept illness's")
    }

    @Test
    fun anIllnessWithChangedFlareSettingsIsRefused() = refusedBy("flare_setting") { person, illness ->
        execute("INSERT INTO flare_setting VALUES ('$illness', '$person', 6.5, 4)")
    }

    @Test
    fun anIllnessWithAnEntryIsRefused() = refusedBy("illness_entry") { person, illness ->
        execute("INSERT INTO check_in VALUES ('c1', '$person', 0, 'UTC', 0, NULL, 0, 0, 0, 0)")
        execute("INSERT INTO illness_entry VALUES ('e1', '$person', 'c1', '$illness', 0, 'sheet')")
    }

    @Test
    fun anIllnessInFlareModeIsRefused() = refusedBy("flare_mode") { person, illness ->
        execute("INSERT INTO flare_mode VALUES ('$illness', '$person', 0, 'manual')")
    }

    @Test
    fun anIllnessWithAnEpisodeIsRefused() = refusedBy("episode") { person, illness ->
        execute("INSERT INTO episode VALUES ('s1', '$person', '$illness', 0, 1, NULL, 'manual', 0, 0)")
    }

    @Test
    fun anIllnessWithNotAFlareDaysIsRefused() = refusedBy("episode_exclusion") { person, illness ->
        execute("INSERT INTO episode_exclusion VALUES ('x1', '$person', '$illness', 0, 1)")
    }

    @Test
    fun anIllnessLinkedToATreatmentIsRefused() = refusedBy("treatment_illness") { person, illness ->
        execute("INSERT INTO treatment VALUES ('r1', '$person', 'Cream', 'cream', NULL, 1, '', 0, NULL, 0)")
        execute("INSERT INTO treatment_illness VALUES ('$person', 'r1', '$illness')")
    }

    @Test
    fun anIllnessThatWokeThePersonIsRefused() = refusedBy("night") { person, illness ->
        execute("INSERT INTO night VALUES ('n1', '$person', 0, 1, 'UTC', 0, NULL, 1, '$illness', NULL)")
    }

    @Test
    fun onlyAnIllnessOfThePersonBeingSetUpIsRemoved() = withOnboarding { database, f ->
        val sams = f.add(f.sam.id, "Sam's")
        val alexs = f.add(f.alex.id, "Alex's")

        assertEquals(invalid, illnesses(database).remove(alexs), "the first person is active")
        assertEquals(2, database.count("illness"))

        RoomActivePerson(database.personDao(), database.settingDao(), applicationScope()).select(f.alex.id).value()

        assertEquals(invalid, illnesses(database).remove(sams), "the selected person is active")
        assertEquals(Outcome.Success(Unit), illnesses(database).remove(alexs))
        assertEquals(listOf(sams), database.ids("illness"))
    }

    @Test
    fun onceOnboardingIsFinishedNothingIsRemoved() = withOnboarding { database, f ->
        val illness = f.add(f.sam.id, "Eczema")
        progress(database).finish().value()

        assertEquals(invalid, illnesses(database).remove(illness))

        assertEquals(listOf(illness), database.ids("illness"))
        assertEquals(METRICS, database.count("metric"))
    }

    @Test
    fun anUnknownIllnessIsInvalidAlsoWhenItWasJustRemoved() = withOnboarding { database, f ->
        val illness = f.add(f.sam.id, "Eczema")
        illnesses(database).remove(illness).value()

        assertEquals(invalid, illnesses(database).remove(illness))
        assertEquals(invalid, illnesses(database).remove("nothing"))
    }

    @Test
    fun aFailedCheckIsAStorageErrorAndKeepsTheIllnessAndABugIsNotCaught() = withOnboarding { database, f ->
        val illness = f.add(f.sam.id, "Eczema")
        val broken = object : OnboardingDao by database.onboardingDao() {
            override suspend fun removeIllness(illnessId: String): Outcome<Unit> = error("a bug")
        }
        assertFailsWith<IllegalStateException> { RoomOnboardingIllnesses(broken, applicationScope()).remove(illness) }

        database.execute("ALTER TABLE illness_entry RENAME TO gone")
        assertEquals(Outcome.Failure(AppError.Storage), illnesses(database).remove(illness))

        assertEquals(listOf(illness), database.ids("illness"))
    }

    @Test
    fun aCancelledCallerStillGetsTheIllnessRemoved() = withOnboarding { database, f ->
        val illness = f.add(f.sam.id, "Eczema")
        val gate = CompletableDeferred<Unit>()
        val gated = object : OnboardingDao by database.onboardingDao() {
            override suspend fun removeIllness(illnessId: String): Outcome<Unit> {
                gate.await()
                return database.onboardingDao().removeIllness(illnessId)
            }
        }
        val caller = foreground().launch { RoomOnboardingIllnesses(gated, applicationScope()).remove(illness) }
        runCurrent()

        caller.cancel()
        gate.complete(Unit)
        advanceUntilIdle()

        assertTrue(caller.isCancelled)
        assertEquals(emptyList(), database.ids("illness"))
    }

    private fun TestScope.illnesses(database: AppDatabase) =
        RoomOnboardingIllnesses(database.onboardingDao(), applicationScope())

    /** Sam and Alex, and an onboarding on the illnesses step. */
    private fun withOnboarding(block: suspend TestScope.(AppDatabase, IllnessFixture) -> Unit) =
        withDatabase { database ->
            val f = fixture(database)
            progress(database).moveTo(OnboardingStep.Illnesses).value()
            block(database, f)
        }

    /** Adds an illness named [name] with [METRICS] metrics; returns its id. */
    private suspend fun IllnessFixture.add(personId: String, name: String): String {
        illnesses.create(personId, ECZEMA.copy(name = name), listOf(ITCH, FLARE_TODAY))
        return illnesses.observeActive(personId).first().value().first { it.name == name }.id
    }

    /** An illness that one row of [table], added by [name], names stays as it was; one without such a row can go. */
    private fun refusedBy(table: String, name: suspend AppDatabase.(person: String, illness: String) -> Unit) =
        withOnboarding { database, f ->
            val named = f.add(f.sam.id, "Named")
            val other = f.add(f.sam.id, "Other")
            database.name(f.sam.id, named)

            assertEquals(invalid, illnesses(database).remove(named))

            assertEquals(listOf(named, other).sorted(), database.ids("illness"))
            assertEquals(2 * METRICS, database.count("metric"))
            assertEquals(1, database.count(table))
            assertEquals(Outcome.Success(Unit), illnesses(database).remove(other), "a record of another is no bar")
        }

    private companion object {
        const val METRICS = 2
    }
}
