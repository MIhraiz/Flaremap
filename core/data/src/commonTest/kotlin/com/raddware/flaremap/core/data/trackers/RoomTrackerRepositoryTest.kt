package com.raddware.flaremap.core.data.trackers

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.AppDatabase
import com.raddware.flaremap.core.data.checkin.CheckInDetails
import com.raddware.flaremap.core.data.checkin.EntryDetails
import com.raddware.flaremap.core.data.checkin.EntrySource
import com.raddware.flaremap.core.data.checkin.NoDetection
import com.raddware.flaremap.core.data.checkin.RoomCheckInRepository
import com.raddware.flaremap.core.data.checkin.RoomTransactionRunner
import com.raddware.flaremap.core.data.checkin.saved
import com.raddware.flaremap.core.data.illnesses.ECZEMA
import com.raddware.flaremap.core.data.illnesses.IllnessFixture
import com.raddware.flaremap.core.data.illnesses.START
import com.raddware.flaremap.core.data.illnesses.count
import com.raddware.flaremap.core.data.illnesses.fixture
import com.raddware.flaremap.core.data.illnesses.persons
import com.raddware.flaremap.core.data.illnesses.saved
import com.raddware.flaremap.core.data.people.applicationScope
import com.raddware.flaremap.core.data.people.sqliteFailure
import com.raddware.flaremap.core.data.people.value
import com.raddware.flaremap.core.data.people.withDatabase
import com.raddware.flaremap.core.testing.SequentialIdGenerator
import com.raddware.flaremap.core.testing.TestClock
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

class RoomTrackerRepositoryTest {
    @Test
    fun switchesStartOffSaveAtOnceAndBelongToOnePerson() = withSetup { f, repository, s ->
        assertEquals(Outcome.Success(emptySet()), repository.observeEnabled(f.sam.id).first())

        assertEquals(Outcome.Success(Unit), repository.setEnabled(f.sam.id, "water", true))
        repository.setEnabled(f.sam.id, "stress", true)
        repository.setEnabled(f.sam.id, "stress", false)
        repository.setEnabled(f.sam.id, "water", true)

        assertEquals(Outcome.Success(setOf("water")), repository.observeEnabled(f.sam.id).first())
        assertEquals(Outcome.Success(emptySet()), repository.observeEnabled(f.alex.id).first())
        assertEquals(Outcome.Failure(AppError.Invalid), repository.setEnabled(f.sam.id, "cycle", true))
        assertEquals(Outcome.Failure(AppError.NotFound), repository.setEnabled("nobody", "water", true))
    }

    @Test
    fun replaceEnabledSwitchesExactlyTheChosenOnesAllOrNothing() = withSetup { f, repository, _ ->
        repository.setEnabled(f.sam.id, "stress", true)
        repository.setEnabled(f.alex.id, "stress", true)

        assertEquals(Outcome.Success(Unit), repository.replaceEnabled(f.sam.id, setOf("water", "exercise")))

        assertEquals(Outcome.Success(setOf("water", "exercise")), repository.observeEnabled(f.sam.id).first())
        assertEquals(Outcome.Success(setOf("stress")), repository.observeEnabled(f.alex.id).first())
        assertEquals(Outcome.Failure(AppError.Invalid), repository.replaceEnabled(f.sam.id, setOf("water", "cycle")))
        assertEquals(Outcome.Success(setOf("water", "exercise")), repository.observeEnabled(f.sam.id).first())
        assertEquals(Outcome.Success(Unit), repository.replaceEnabled(f.sam.id, emptySet()))
        assertEquals(Outcome.Success(emptySet()), repository.observeEnabled(f.sam.id).first())
        assertEquals(Outcome.Failure(AppError.NotFound), repository.replaceEnabled("nobody", setOf("water")))
    }

    @Test
    fun anEntryOfAnOldSheetCanBeEditedButNotMovedOutOfTheWindow() = withSetup { f, repository, s ->
        val entry = repository.add(f.sam.id, details(amount = 2)).value()
        f.clock.advanceBy(40.days)

        val edited = repository.update(entry.id, details(amount = 5)).value()

        assertEquals(entry.id, edited.id)
        assertEquals(entry.localDay, edited.localDay)
        assertEquals(5, edited.amount)
        assertEquals(Outcome.Success(listOf(edited)), repository.observeEntries(f.sam.id, 0, 0).first())
        assertEquals(Outcome.Failure(AppError.Invalid), repository.update(entry.id, details(time = START + 1.days)))
        assertEquals(Outcome.Failure(AppError.Invalid), repository.update(entry.id, details(amount = 0)))
        assertEquals(Outcome.Failure(AppError.Invalid), repository.update(entry.id, details(key = "caffeine")))
        assertEquals(Outcome.Failure(AppError.Invalid), repository.update(entry.id, details(checkInId = "missing")))
        assertEquals(Outcome.Failure(AppError.NotFound), repository.update("missing", details()))
        val today = repository.update(entry.id, details(time = START + 40.days)).value()
        assertEquals(40L, today.localDay)
        assertEquals(1, s.database.count("tracker_entry"))
    }

    @Test
    fun aBrokenDefinitionFileIsUnexpectedNotAnUnknownKey() = runTest {
        val repository = RoomTrackerRepository(
            FailingTrackerDao { error("never reached") },
            JsonTrackerDefinitionRepository("{"),
            SequentialIdGenerator("t"),
            TestClock(START),
            applicationScope(),
        )
        val unexpected = Outcome.Failure(AppError.Unexpected)

        assertEquals(unexpected, repository.setEnabled("p1", "water", true))
        assertEquals(unexpected, repository.replaceEnabled("p1", setOf("water")))
    }

    @Test
    fun anEntryIsStoredWithItsDayAndReadBackInRange() = withSetup { f, repository, s ->
        val entry = repository.add(f.sam.id, details(amount = 3)).value()
        val old = repository.add(f.sam.id, details(time = START - 2.days, amount = 1)).value()

        assertEquals(0L, entry.localDay)
        assertEquals(listOf(old, entry), (repository.observeEntries(f.sam.id, -10, 0).first() as Outcome.Success).value)
        assertEquals(Outcome.Success(listOf(entry)), repository.observeEntries(f.sam.id, 0, 0).first())
    }

    @Test
    fun anEntryThatBreaksTheRulesIsInvalidAndNothingIsWritten() = withSetup { f, repository, s ->
        val invalid = Outcome.Failure(AppError.Invalid)

        assertEquals(invalid, repository.add(f.sam.id, details(key = "stress", amount = 6)))
        assertEquals(invalid, repository.add(f.sam.id, details(key = "nope")))
        assertEquals(invalid, repository.add(f.sam.id, details(time = START - 31.days)))
        assertEquals(invalid, repository.add(f.sam.id, details(checkInId = "missing")))
        assertEquals(invalid, repository.add(f.alex.id, details(checkInId = s.sheet)))
        assertEquals(Outcome.Failure(AppError.NotFound), repository.add("nobody", details()))
        assertEquals(0, s.database.count("tracker_entry"))
    }

    @Test
    fun nothingLeaksAcrossPeople() = withSetup { f, repository, s ->
        val sams = repository.add(f.sam.id, details()).value()
        val alexs = repository.add(f.alex.id, details(amount = 5)).value()

        assertEquals(Outcome.Success(listOf(sams)), repository.observeEntries(f.sam.id, -10, 10).first())
        assertEquals(Outcome.Success(listOf(alexs)), repository.observeEntries(f.alex.id, -10, 10).first())
        assertEquals(listOf(f.sam.id, f.alex.id), s.database.persons("tracker_entry"))
    }

    @Test
    fun deleteRemovesAnEntryAndAnUnknownIdIsNotFound() = withSetup { f, repository, s ->
        val entry = repository.add(f.sam.id, details()).value()

        assertEquals(Outcome.Success(Unit), repository.delete(entry.id))
        assertEquals(Outcome.Failure(AppError.NotFound), repository.delete(entry.id))
    }

    @Test
    fun deletingASheetOrAPersonDeletesTheirEntriesAndNobodyElses() = withSetup { f, repository, s ->
        // No pragma is set here: Room turns foreign keys on itself because the entities declare them.
        repository.add(f.sam.id, details(checkInId = s.sheet)).value()
        repository.add(f.sam.id, details()).value()
        repository.add(f.alex.id, details()).value()
        repository.setEnabled(f.sam.id, "water", true)
        repository.setEnabled(f.alex.id, "water", true)

        assertEquals(Outcome.Success(Unit), s.checkIns.delete(s.sheet))
        assertEquals(2, s.database.count("tracker_entry"))

        assertEquals(Outcome.Success(Unit), f.people.delete(f.sam.id))
        assertEquals(1, s.database.count("tracker_entry"))
        assertEquals(1, s.database.count("tracker_switch"))
    }

    @Test
    fun aStorageFailureIsAStorageError() = runTest {
        val repository = repository(FailingTrackerDao { sqliteFailure() })
        val storage = Outcome.Failure(AppError.Storage)

        assertEquals(storage, repository.add("p1", details()))
        assertEquals(storage, repository.delete("t1"))
        assertEquals(storage, repository.setEnabled("p1", "water", true))
        assertEquals(listOf<Outcome<Set<String>>>(storage), repository.observeEnabled("p1").toList())
        assertEquals(listOf<Outcome<List<TrackerEntry>>>(storage), repository.observeEntries("p1", 0, 1).toList())
    }

    @Test
    fun aFailureOtherThanSqliteIsNotCaught() = runTest {
        val repository = repository(FailingTrackerDao { throw IllegalStateException("not storage") })

        assertFailsWith<IllegalStateException> { repository.delete("t1") }
        assertFailsWith<IllegalStateException> { repository.observeEnabled("p1").first() }
    }

    private class Setup(val database: AppDatabase, val checkIns: RoomCheckInRepository, val sheet: String)

    private val definitions = JsonTrackerDefinitionRepository(BuiltInTrackers.JSON)

    private fun TestScope.repository(dao: TrackerDao) =
        RoomTrackerRepository(dao, definitions, SequentialIdGenerator("t"), TestClock(START), applicationScope())

    private fun withSetup(block: suspend TestScope.(IllnessFixture, RoomTrackerRepository, Setup) -> Unit) =
        withDatabase { database ->
            val f = fixture(database)
            val illness = f.illnesses.create(f.sam.id, ECZEMA, emptyList()).saved()
            val checkIns =
                RoomCheckInRepository(
                    database.checkInDao(),
                    SequentialIdGenerator("c"),
                    f.clock,
                    applicationScope(),
                    NoDetection,
                    RoomTransactionRunner(database),
                )
            val sheet = checkIns.create(
                f.sam.id,
                CheckInDetails(
                    START,
                    "UTC",
                    null,
                    travel = false,
                    stress = false,
                    entries = listOf(EntryDetails(illness.id, EntrySource.Sheet, emptyList())),
                ),
            ).saved()
            val repository = RoomTrackerRepository(
                database.trackerDao(),
                definitions,
                SequentialIdGenerator("t"),
                f.clock,
                applicationScope(),
            )
            block(f, repository, Setup(database, checkIns, sheet.id))
        }

    private fun details(key: String = "water", amount: Int = 1, time: Instant = START, checkInId: String? = null) =
        TrackerEntryDetails(key, time, "UTC", amount, checkInId)
}
