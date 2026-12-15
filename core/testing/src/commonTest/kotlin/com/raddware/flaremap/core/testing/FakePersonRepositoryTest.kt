package com.raddware.flaremap.core.testing

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.people.Person
import com.raddware.flaremap.core.data.people.PersonDetails
import com.raddware.flaremap.core.data.people.Relation
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class FakePersonRepositoryTest {
    private val clock = TestClock(Instant.fromEpochMilliseconds(1_000))
    private val repository = FakePersonRepository(SequentialIdGenerator("p"), clock)

    @Test
    fun aCreatedPersonHasTheNextIdTheTrimmedNameTheClockTimeAndComesLast() = runTest {
        val first = repository.create(SAM)
        clock.advanceBy(5.seconds)
        val second = repository.create(ALEX.copy(name = "  Alex "))

        val expectedFirst = person("p1", SAM, position = 0, created = clock.now - 5.seconds)
        val expectedSecond = person("p2", ALEX, position = 1, created = clock.now)
        assertEquals(Outcome.Success(expectedFirst), first)
        assertEquals(Outcome.Success(expectedSecond), second)
        assertEquals(Outcome.Success(listOf(expectedFirst, expectedSecond)), repository.observeVisible().first())
    }

    @Test
    fun aBlankNameIsInvalidAndNothingIsStored() = runTest {
        assertEquals(Outcome.Failure(AppError.Invalid), repository.create(SAM.copy(name = "   ")))
        assertEquals(emptyList(), repository.people)

        val sam = created(SAM)
        assertEquals(Outcome.Failure(AppError.Invalid), repository.update(sam.id, ALEX.copy(name = "")))
        assertEquals(listOf(sam), repository.people)
    }

    @Test
    fun anUpdateReplacesTheDetailsAndKeepsTheRest() = runTest {
        val sam = created(SAM)

        assertEquals(Outcome.Success(Unit), repository.update(sam.id, ALEX.copy(name = " Sam B ")))

        val expected = person(sam.id, ALEX.copy(name = "Sam B"), sam.position, sam.created)
        assertEquals(Outcome.Success(expected), repository.observe(sam.id).first())
    }

    @Test
    fun anUnknownIdIsNotFound() = runTest {
        created(SAM)

        assertEquals(Outcome.Failure(AppError.NotFound), repository.update("nobody", ALEX))
        assertEquals(Outcome.Failure(AppError.NotFound), repository.setHidden("nobody", true))
        assertEquals(Outcome.Failure(AppError.NotFound), repository.delete("nobody"))
        assertEquals(Outcome.Success(null), repository.observe("nobody").first())
    }

    @Test
    fun hiddenIsStoredAndHiddenPeopleStayVisibleUntilTheLockExists() = runTest {
        val sam = created(SAM.copy(relation = Relation.CaredFor))

        assertEquals(Outcome.Success(Unit), repository.setHidden(sam.id, true))

        assertEquals(Outcome.Success(listOf(sam.copy(hidden = true))), repository.observeVisible().first())
    }

    @Test
    fun theLastPersonCannotBeDeletedAndAnyOtherCan() = runTest {
        val sam = created(SAM)
        val alex = created(ALEX)

        assertEquals(Outcome.Success(Unit), repository.delete(sam.id))
        assertEquals(Outcome.Failure(AppError.Invalid), repository.delete(alex.id))

        assertEquals(listOf(alex), repository.people)
    }

    @Test
    fun anObserverSeesEachChange() = runTest {
        val seen = mutableListOf<Outcome<List<Person>>>()
        val observer = launch { repository.observeVisible().collect { seen += it } }
        advanceUntilIdle()

        val sam = created(SAM.copy(relation = Relation.CaredFor))
        advanceUntilIdle()
        repository.setHidden(sam.id, true)
        advanceUntilIdle()
        observer.cancel()

        val expected: List<Outcome<List<Person>>> =
            listOf(listOf(), listOf(sam), listOf(sam.copy(hidden = true))).map { Outcome.Success(it) }
        assertEquals(expected, seen)
    }

    @Test
    fun aSetFailureFailsEveryCallAndAFlowEndsAfterIt() = runTest {
        val sam = created(SAM)
        repository.failure = AppError.Storage
        val storage = Outcome.Failure(AppError.Storage)

        assertEquals(storage, repository.create(ALEX))
        assertEquals(storage, repository.update(sam.id, ALEX))
        assertEquals(storage, repository.saveAsMe(sam.id, ALEX))
        assertEquals(storage, repository.setHidden(sam.id, true))
        assertEquals(storage, repository.delete(sam.id))
        assertEquals(listOf<Outcome<List<Person>>>(storage), repository.observeVisible().toList())
        assertEquals(listOf<Outcome<Person?>>(storage), repository.observe(sam.id).toList())
        assertEquals(listOf(sam), repository.people)

        repository.failure = null
        assertEquals(Outcome.Success(listOf(sam)), repository.observeVisible().first())
    }

    @Test
    fun aSecondMeIsInvalidWhetherCreatedOrUpdatedAndNothingChanges() = runTest {
        val sam = created(SAM)
        val alex = created(ALEX)

        assertEquals(
            Outcome.Failure(AppError.Invalid),
            repository.create(ALEX.copy(name = "Kim", relation = Relation.Me)),
        )
        assertEquals(Outcome.Failure(AppError.Invalid), repository.update(alex.id, ALEX.copy(relation = Relation.Me)))

        assertEquals(listOf(sam, alex), repository.people)
    }

    @Test
    fun savingAsMeMakesTheOldMeSomeoneICareForInOneChange() = runTest {
        val sam = created(SAM)
        val alex = created(ALEX)
        val seen = mutableListOf<List<Relation>>()
        val observer = launch {
            repository.observeVisible().collect { seen += (it as Outcome.Success).value.map { p -> p.relation } }
        }
        advanceUntilIdle()

        assertEquals(Outcome.Success(Unit), repository.saveAsMe(alex.id, ALEX.copy(name = "Alex B")))
        advanceUntilIdle()
        observer.cancel()

        assertEquals(
            listOf(sam.copy(relation = Relation.CaredFor), alex.copy(name = "Alex B", relation = Relation.Me)),
            repository.people,
        )
        assertEquals(listOf(listOf(Relation.Me, Relation.CaredFor), listOf(Relation.CaredFor, Relation.Me)), seen)
    }

    @Test
    fun aNewPersonCanTakeOverMeAndAnInvalidSaveChangesNothing() = runTest {
        val sam = created(SAM)

        assertEquals(Outcome.Failure(AppError.Invalid), repository.saveAsMe(null, ALEX.copy(name = " ")))
        assertEquals(Outcome.Failure(AppError.NotFound), repository.saveAsMe("nobody", ALEX))
        assertEquals(listOf(sam), repository.people)

        assertEquals(Outcome.Success(Unit), repository.saveAsMe(null, ALEX))

        assertEquals(
            listOf("Sam" to Relation.CaredFor, "Alex" to Relation.Me),
            repository.people.map { it.name to it.relation },
        )
    }

    @Test
    fun hidingMeIsInvalidAndChangesNothingWhileAnyoneElseAndUnhidingWork() = runTest {
        val sam = created(SAM)
        val alex = created(ALEX)

        assertEquals(Outcome.Failure(AppError.Invalid), repository.setHidden(sam.id, true))
        assertEquals(Outcome.Success(Unit), repository.setHidden(sam.id, false))
        assertEquals(listOf(sam, alex), repository.people)

        assertEquals(Outcome.Success(Unit), repository.setHidden(alex.id, true))
        assertEquals(listOf(sam, alex.copy(hidden = true)), repository.people)
        assertEquals(Outcome.Success(Unit), repository.setHidden(alex.id, false))
        assertEquals(listOf(sam, alex), repository.people)
    }

    @Test
    fun theOldMeSavedAsMeAwayCanBeHidden() = runTest {
        val sam = created(SAM)
        val alex = created(ALEX)
        repository.saveAsMe(alex.id, ALEX)

        assertEquals(Outcome.Success(Unit), repository.setHidden(sam.id, true))

        val oldMe = sam.copy(relation = Relation.CaredFor, hidden = true)
        assertEquals(listOf(oldMe, alex.copy(relation = Relation.Me)), repository.people)
    }

    @Test
    fun aHiddenPersonCannotBecomeMeAndTheOldMeStays() = runTest {
        val sam = created(SAM)
        val alex = created(ALEX)
        repository.setHidden(alex.id, true)
        val hiddenAlex = alex.copy(hidden = true)

        val asMe = ALEX.copy(name = "B", relation = Relation.Me)
        assertEquals(Outcome.Failure(AppError.Invalid), repository.update(alex.id, asMe))
        assertEquals(Outcome.Failure(AppError.Invalid), repository.saveAsMe(alex.id, asMe))

        assertEquals(listOf(sam, hiddenAlex), repository.people)
    }

    @Test
    fun aHiddenPersonCanBeSavedAsSomeoneICareForAndStaysHidden() = runTest {
        val sam = created(SAM)
        val alex = created(ALEX)
        repository.setHidden(alex.id, true)

        assertEquals(Outcome.Success(Unit), repository.update(alex.id, ALEX.copy(name = "Alex B")))

        assertEquals(listOf(sam, alex.copy(name = "Alex B", hidden = true)), repository.people)
    }

    private suspend fun created(details: PersonDetails): Person = (repository.create(details) as Outcome.Success).value

    private fun person(id: String, details: PersonDetails, position: Int, created: Instant) = Person(
        id = id,
        name = details.name,
        accent = details.accent,
        shape = details.shape,
        relation = details.relation,
        hidden = false,
        position = position,
        created = created,
    )

    private companion object {
        val SAM = PersonDetails("Sam", Accent.Rose, IdentityShape.Arch, Relation.Me)
        val ALEX = PersonDetails("Alex", Accent.Blue, IdentityShape.Pill, Relation.CaredFor)
    }
}
