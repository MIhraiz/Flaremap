package com.raddware.flaremap.core.data.people

import androidx.room3.useReaderConnection
import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.AppDatabase
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import com.raddware.flaremap.core.testing.SequentialIdGenerator
import com.raddware.flaremap.core.testing.TestClock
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
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class RoomPersonRepositoryTest {
    private val clock = TestClock(START)

    @Test
    fun aCreatedPersonIsStoredTrimmedWithTheNextIdTheClockTimeAndComesLast() = withRepository { repository, _ ->
        val sam = repository.create(SAM.copy(name = " Sam ")).value()
        clock.advanceBy(5.seconds)
        val alex = repository.create(ALEX).value()

        val expectedSam = Person("p1", "Sam", Accent.Rose, IdentityShape.Arch, Relation.Me, false, 0, START)
        val expectedAlex =
            Person("p2", "Alex", Accent.Blue, IdentityShape.Pill, Relation.CaredFor, false, 1, START + 5.seconds)
        assertEquals(expectedSam, sam)
        assertEquals(expectedAlex, alex)
        assertEquals(Outcome.Success(listOf(expectedSam, expectedAlex)), repository.observeVisible().first())
    }

    @Test
    fun aDiamondPersonIsStoredAsTheTextDiamondAndReadBackWithNoSchemaChange() = withRepository { repository, database ->
        val sam = repository.create(SAM.copy(shape = IdentityShape.Diamond)).value()

        assertEquals(IdentityShape.Diamond, sam.shape)
        assertEquals(Outcome.Success(sam), repository.observe(sam.id).first())
        assertEquals(listOf("diamond"), database.storedShapes())
    }

    @Test
    fun aBlankNameIsInvalidAndNothingIsStored() = withRepository { repository, _ ->
        assertEquals(Outcome.Failure(AppError.Invalid), repository.create(SAM.copy(name = " \t")))
        assertEquals(Outcome.Success(emptyList()), repository.observeVisible().first())

        val sam = repository.create(SAM).value()
        assertEquals(Outcome.Failure(AppError.Invalid), repository.update(sam.id, ALEX.copy(name = "")))
        assertEquals(Outcome.Success(sam), repository.observe(sam.id).first())
    }

    @Test
    fun anUpdateReplacesTheDetailsAndKeepsTheRest() = withRepository { repository, _ ->
        val sam = repository.create(SAM).value()

        assertEquals(Outcome.Success(Unit), repository.update(sam.id, ALEX.copy(name = " Sam B ")))

        val expected =
            sam.copy(name = "Sam B", accent = Accent.Blue, shape = IdentityShape.Pill, relation = Relation.CaredFor)
        assertEquals(Outcome.Success(expected), repository.observe(sam.id).first())
    }

    @Test
    fun hiddenIsStoredAndHiddenPeopleStayVisibleUntilTheLockExists() = withRepository { repository, _ ->
        val sam = repository.create(SAM.copy(relation = Relation.CaredFor)).value()

        assertEquals(Outcome.Success(Unit), repository.setHidden(sam.id, true))

        assertEquals(Outcome.Success(listOf(sam.copy(hidden = true))), repository.observeVisible().first())
    }

    @Test
    fun anUnknownIdIsNotFound() = withRepository { repository, _ ->
        repository.create(SAM)

        assertEquals(Outcome.Failure(AppError.NotFound), repository.update("nobody", ALEX))
        assertEquals(Outcome.Failure(AppError.NotFound), repository.setHidden("nobody", true))
        assertEquals(Outcome.Failure(AppError.NotFound), repository.delete("nobody"))
        assertEquals(Outcome.Success(null), repository.observe("nobody").first())
    }

    @Test
    fun anotherPersonsRowIsNeverReturned() = withRepository { repository, _ ->
        val sam = repository.create(SAM.copy(relation = Relation.CaredFor)).value()
        val alex = repository.create(ALEX).value()
        val seen = mutableListOf<Outcome<Person?>>()
        val observer = launch { repository.observe(alex.id).collect { seen += it } }
        advanceUntilIdle()

        repository.update(sam.id, SAM.copy(name = "Sam B"))
        advanceUntilIdle()
        repository.setHidden(sam.id, true)
        advanceUntilIdle()
        observer.cancel()

        assertTrue(seen.isNotEmpty())
        assertTrue(seen.all { it == Outcome.Success(alex) }, "another person's row reached the observer: $seen")
    }

    @Test
    fun theLastPersonCannotBeDeletedAndAnyOtherCan() = withRepository { repository, _ ->
        val sam = repository.create(SAM).value()
        val alex = repository.create(ALEX).value()

        assertEquals(Outcome.Success(Unit), repository.delete(sam.id))
        assertEquals(Outcome.Failure(AppError.Invalid), repository.delete(alex.id))

        assertEquals(Outcome.Success(listOf(alex)), repository.observeVisible().first())
    }

    @Test
    fun deletingAPersonDeletesTheRowsThatPointAtThem() = withRepository { repository, database ->
        val sam = repository.create(SAM).value()
        val alex = repository.create(ALEX).value()
        // A stand-in for the person tables to come: a child row that cascades, as each of them will (DATA-04). Room
        // turns foreign keys on when it opens a database whose entities declare one; this test turns them on itself and
        // so does not depend on that. The real cascade, with no pragma, is tested in `RoomIllnessRepositoryTest`.
        database.execute("PRAGMA foreign_keys = ON")
        database.execute(
            "CREATE TABLE child (id TEXT PRIMARY KEY NOT NULL, person_id TEXT NOT NULL " +
                "REFERENCES person(id) ON DELETE CASCADE)",
        )
        database.execute("INSERT INTO child VALUES ('c1', '${sam.id}'), ('c2', '${alex.id}')")

        repository.delete(sam.id)

        assertEquals(listOf(alex.id), database.childOwners())
    }

    @Test
    fun anObserverSeesEachChangeInPositionOrder() = withRepository { repository, _ ->
        val seen = mutableListOf<Outcome<List<Person>>>()
        val observer = launch { repository.observeVisible().collect { seen += it } }
        advanceUntilIdle()

        val sam = repository.create(SAM).value()
        advanceUntilIdle()
        val alex = repository.create(ALEX).value()
        advanceUntilIdle()
        repository.delete(sam.id)
        advanceUntilIdle()
        observer.cancel()

        val expected: List<Outcome<List<Person>>> =
            listOf(listOf(), listOf(sam), listOf(sam, alex), listOf(alex)).map { Outcome.Success(it) }
        assertEquals(expected, seen)
    }

    @Test
    fun aRowWithAnUnknownKeyIsAStorageFailure() = withRepository { repository, database ->
        val sam = repository.create(SAM).value()

        database.execute("UPDATE person SET accent = 'gold' WHERE id = '${sam.id}'")

        assertEquals(listOf<Outcome<List<Person>>>(STORAGE), repository.observeVisible().toList())
        assertEquals(listOf<Outcome<Person?>>(STORAGE), repository.observe(sam.id).toList())
    }

    @Test
    fun aStorageFailureIsAStorageError() = runTest {
        val repository = repository(FailingPersonDao { sqliteFailure() }, FailingPersonEditDao { sqliteFailure() })

        assertEquals(STORAGE, repository.create(SAM))
        assertEquals(STORAGE, repository.update("p1", SAM))
        assertEquals(STORAGE, repository.setHidden("p1", true))
        assertEquals(STORAGE, repository.delete("p1"))
        assertEquals(listOf<Outcome<List<Person>>>(STORAGE), repository.observeVisible().toList())
        assertEquals(listOf<Outcome<Person?>>(STORAGE), repository.observe("p1").toList())
    }

    @Test
    fun aFailureOtherThanSqliteIsNotCaught() = runTest {
        val repository = repository(
            FailingPersonDao { throw IllegalStateException("not storage") },
            FailingPersonEditDao { throw IllegalStateException("not storage") },
        )

        assertFailsWith<IllegalStateException> { repository.create(SAM) }
        assertFailsWith<IllegalStateException> { repository.delete("p1") }
        assertFailsWith<IllegalStateException> { repository.observeVisible().first() }
    }

    @Test
    fun aCreationFinishesWhenItsCallerIsCancelled() = runTest {
        val dao = SlowPersonEditDao(100.milliseconds)
        val repository = repository(FailingPersonDao { sqliteFailure() }, dao)
        val caller = foreground().launch { repository.create(SAM) }
        runCurrent()

        caller.cancel()
        advanceUntilIdle()

        assertTrue(caller.isCancelled)
        assertEquals(listOf("Sam"), dao.inserted.map { it.name })
    }

    @Test
    fun aSecondMeIsInvalidWhetherCreatedOrUpdatedAndNothingChanges() = withRepository { repository, _ ->
        val sam = repository.create(SAM).value()
        val alex = repository.create(ALEX).value()

        val secondMe = ALEX.copy(name = "Kim", relation = Relation.Me)
        assertEquals(Outcome.Failure(AppError.Invalid), repository.create(secondMe))
        assertEquals(Outcome.Failure(AppError.Invalid), repository.update(alex.id, ALEX.copy(relation = Relation.Me)))

        assertEquals(Outcome.Success(listOf(sam, alex)), repository.observeVisible().first())
    }

    @Test
    fun theOnlyMeCanBeSavedAgainAsMe() = withRepository { repository, _ ->
        val sam = repository.create(SAM).value()

        assertEquals(Outcome.Success(Unit), repository.update(sam.id, SAM.copy(name = "Sam B")))

        assertEquals(Outcome.Success(sam.copy(name = "Sam B")), repository.observe(sam.id).first())
    }

    @Test
    fun savingAsMeMakesTheOldMeSomeoneICareForInTheSameStep() = withRepository { repository, _ ->
        val sam = repository.create(SAM).value()
        val alex = repository.create(ALEX).value()
        val seen = mutableListOf<List<Relation>>()
        val observer = launch {
            repository.observeVisible().collect { seen += (it as Outcome.Success).value.map { p -> p.relation } }
        }
        advanceUntilIdle()

        assertEquals(Outcome.Success(Unit), repository.saveAsMe(alex.id, ALEX.copy(name = "Alex B")))
        advanceUntilIdle()
        observer.cancel()

        val expected = listOf(
            sam.copy(relation = Relation.CaredFor),
            alex.copy(name = "Alex B", relation = Relation.Me),
        )
        assertEquals(Outcome.Success(expected), repository.observeVisible().first())
        assertTrue(seen.all { relations -> relations.count { it == Relation.Me } <= 1 }, "two Me seen: $seen")
        assertEquals(listOf(Relation.Me, Relation.CaredFor), seen.first())
        assertEquals(listOf(Relation.CaredFor, Relation.Me), seen.last())
    }

    @Test
    fun aNewPersonCanTakeOverMe() = withRepository { repository, _ ->
        val sam = repository.create(SAM).value()

        assertEquals(Outcome.Success(Unit), repository.saveAsMe(null, ALEX))

        val people = (repository.observeVisible().first() as Outcome.Success).value
        assertEquals(listOf("Sam" to Relation.CaredFor, "Alex" to Relation.Me), people.map { it.name to it.relation })
        assertEquals(listOf(sam.id, "p2"), people.map { it.id })
    }

    @Test
    fun savingAsMeFailsWithoutChangingAnyoneForABlankNameOrAnUnknownId() = withRepository { repository, _ ->
        val sam = repository.create(SAM).value()
        val alex = repository.create(ALEX).value()

        assertEquals(Outcome.Failure(AppError.Invalid), repository.saveAsMe(alex.id, ALEX.copy(name = " ")))
        assertEquals(Outcome.Failure(AppError.Invalid), repository.saveAsMe(null, ALEX.copy(name = " ")))
        assertEquals(Outcome.Failure(AppError.NotFound), repository.saveAsMe("nobody", ALEX))

        assertEquals(Outcome.Success(listOf(sam, alex)), repository.observeVisible().first())
    }

    @Test
    fun concurrentWritesNeverLeaveTwoMe() = withRepository { repository, database ->
        val people = List(6) { repository.create(ALEX.copy(name = "P$it")).value() }
        val writers = foreground()

        val jobs = people.flatMap { person ->
            listOf(
                writers.launch { repository.saveAsMe(person.id, ALEX.copy(name = person.name)) },
                writers.launch { repository.update(person.id, ALEX.copy(name = person.name, relation = Relation.Me)) },
                writers.launch { repository.saveAsMe(null, ALEX.copy(name = "New ${person.name}")) },
            )
        }
        jobs.forEach { it.join() }
        advanceUntilIdle()

        assertEquals(1, database.storedRelations().count { it == "me" })
    }

    @Test
    fun hidingMeIsInvalidAndChangesNothingWhileAnyoneElseAndUnhidingWork() = withRepository { repository, _ ->
        val sam = repository.create(SAM).value()
        val alex = repository.create(ALEX).value()

        assertEquals(Outcome.Failure(AppError.Invalid), repository.setHidden(sam.id, true))
        assertEquals(Outcome.Success(Unit), repository.setHidden(sam.id, false))
        assertEquals(Outcome.Success(listOf(sam, alex)), repository.observeVisible().first())

        assertEquals(Outcome.Success(Unit), repository.setHidden(alex.id, true))
        assertEquals(Outcome.Success(listOf(sam, alex.copy(hidden = true))), repository.observeVisible().first())
        assertEquals(Outcome.Success(Unit), repository.setHidden(alex.id, false))
        assertEquals(Outcome.Success(listOf(sam, alex)), repository.observeVisible().first())
    }

    @Test
    fun theOldMeSavedAsMeAwayCanBeHidden() = withRepository { repository, _ ->
        val sam = repository.create(SAM).value()
        val alex = repository.create(ALEX).value()
        repository.saveAsMe(alex.id, ALEX)

        assertEquals(Outcome.Success(Unit), repository.setHidden(sam.id, true))

        val oldMe = sam.copy(relation = Relation.CaredFor, hidden = true)
        val expected = listOf(oldMe, alex.copy(relation = Relation.Me))
        assertEquals(Outcome.Success(expected), repository.observeVisible().first())
    }

    @Test
    fun aHiddenPersonCannotBecomeMeAndTheOldMeStays() = withRepository { repository, _ ->
        val sam = repository.create(SAM).value()
        val alex = repository.create(ALEX).value()
        repository.setHidden(alex.id, true)
        val hiddenAlex = alex.copy(hidden = true)

        val asMe = ALEX.copy(name = "B", relation = Relation.Me)
        assertEquals(Outcome.Failure(AppError.Invalid), repository.update(alex.id, asMe))
        assertEquals(Outcome.Failure(AppError.Invalid), repository.saveAsMe(alex.id, asMe))

        assertEquals(Outcome.Success(listOf(sam, hiddenAlex)), repository.observeVisible().first())
    }

    @Test
    fun aHiddenPersonCanBeSavedAsSomeoneICareForAndStaysHidden() = withRepository { repository, _ ->
        val sam = repository.create(SAM).value()
        val alex = repository.create(ALEX).value()
        repository.setHidden(alex.id, true)

        assertEquals(Outcome.Success(Unit), repository.update(alex.id, ALEX.copy(name = "Alex B")))

        val expected = listOf(sam, alex.copy(name = "Alex B", hidden = true))
        assertEquals(Outcome.Success(expected), repository.observeVisible().first())
    }

    @Test
    fun aHideAndASaveAsMeOfTheSamePersonNeverLeaveAHiddenMe() = withRepository { repository, database ->
        repeat(2) { round ->
            val people = List(4) { repository.create(ALEX.copy(name = "P$round$it")).value() }
            val writers = foreground()

            val jobs = people.flatMap { person ->
                val hide = { writers.launch { repository.setHidden(person.id, true) } }
                val save = { writers.launch { repository.saveAsMe(person.id, ALEX.copy(name = person.name)) } }
                if (round == 0) listOf(hide(), save()) else listOf(save(), hide())
            }
            jobs.forEach { it.join() }
            advanceUntilIdle()

            assertEquals(0, database.hiddenMeCount())
            assertTrue(database.storedRelations().count { it == "me" } <= 1)
        }
    }

    @Test
    fun aFailedWriteOfTheNewDetailsRollsBackTheDemotionOfTheOldMe() = withRepository { repository, database ->
        val sam = repository.create(SAM).value()
        val alex = repository.create(ALEX).value()
        database.execute(
            "CREATE TRIGGER boom_update BEFORE UPDATE OF name ON person WHEN NEW.name = 'Boom' " +
                "BEGIN SELECT RAISE(ABORT, 'boom'); END",
        )
        database.execute(
            "CREATE TRIGGER boom_insert BEFORE INSERT ON person WHEN NEW.name = 'Boom' " +
                "BEGIN SELECT RAISE(ABORT, 'boom'); END",
        )

        assertEquals(STORAGE, repository.saveAsMe(alex.id, ALEX.copy(name = "Boom")))
        assertEquals(STORAGE, repository.saveAsMe(null, ALEX.copy(name = "Boom")))

        assertEquals(Outcome.Success(listOf(sam, alex)), repository.observeVisible().first())
        // The demotion alone does not fire the triggers, so it was the write of the new details that failed.
        assertEquals(Outcome.Success(Unit), repository.saveAsMe(alex.id, ALEX.copy(name = "Alex B")))
        val people = (repository.observeVisible().first() as Outcome.Success).value
        assertEquals(listOf("Sam" to Relation.CaredFor, "Alex B" to Relation.Me), people.map { it.name to it.relation })
    }

    private fun TestScope.repository(dao: PersonDao, edits: PersonEditDao) =
        RoomPersonRepository(dao, edits, SequentialIdGenerator("p"), clock, applicationScope())

    private fun withRepository(block: suspend TestScope.(PersonRepository, AppDatabase) -> Unit) =
        withDatabase { database -> block(repository(database.personDao(), database.personEditDao()), database) }

    private companion object {
        val START: Instant = Instant.fromEpochMilliseconds(1_000)
        val STORAGE = Outcome.Failure(AppError.Storage)
    }
}

private suspend fun AppDatabase.childOwners(): List<String> = useReaderConnection { connection ->
    connection.usePrepared("SELECT person_id FROM child ORDER BY id") { statement ->
        buildList { while (statement.step()) add(statement.getText(0)) }
    }
}

private suspend fun AppDatabase.storedRelations(): List<String> = useReaderConnection { connection ->
    connection.usePrepared("SELECT relation FROM person ORDER BY position") { statement ->
        buildList { while (statement.step()) add(statement.getText(0)) }
    }
}

private suspend fun AppDatabase.storedShapes(): List<String> = useReaderConnection { connection ->
    connection.usePrepared("SELECT shape FROM person ORDER BY position") { statement ->
        buildList { while (statement.step()) add(statement.getText(0)) }
    }
}

private suspend fun AppDatabase.hiddenMeCount(): Int = useReaderConnection { connection ->
    connection.usePrepared("SELECT COUNT(*) FROM person WHERE relation = 'me' AND hidden") { statement ->
        statement.step()
        statement.getInt(0)
    }
}
