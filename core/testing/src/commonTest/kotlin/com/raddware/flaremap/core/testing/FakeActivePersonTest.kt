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

class FakeActivePersonTest {
    private val people = FakePersonRepository()
    private val active = FakeActivePerson(people)

    @Test
    fun nobodyIsActiveWhileThereIsNobody() = runTest {
        assertEquals(Outcome.Success(null), active.observe().first())
    }

    @Test
    fun theFirstPersonIsActiveAndALaterOneDoesNotTakeOver() = runTest {
        val sam = created("Sam")
        created("Alex")

        assertEquals(Outcome.Success(sam), active.observe().first())
    }

    @Test
    fun aSelectedPersonIsActive() = runTest {
        created("Sam")
        val alex = created("Alex")

        assertEquals(Outcome.Success(Unit), active.select(alex.id))

        assertEquals(Outcome.Success(alex), active.observe().first())
    }

    @Test
    fun selectingAnUnknownIdIsNotFoundAndChangesNothing() = runTest {
        val sam = created("Sam")

        assertEquals(Outcome.Failure(AppError.NotFound), active.select("nobody"))

        assertEquals(Outcome.Success(sam), active.observe().first())
    }

    @Test
    fun deletingTheActivePersonMakesTheFirstRemainingOneActive() = runTest {
        created("Sam")
        val alex = created("Alex")
        val kim = created("Kim")
        active.select(kim.id)
        val seen = mutableListOf<Outcome<Person?>>()
        val observer = launch { active.observe().collect { seen += it } }
        advanceUntilIdle()

        people.delete(people.people.first().id)
        advanceUntilIdle()
        people.delete(kim.id)
        advanceUntilIdle()
        observer.cancel()

        assertEquals(listOf<Outcome<Person?>>(Outcome.Success(kim), Outcome.Success(alex)), seen)
    }

    @Test
    fun aSetFailureFailsEveryCall() = runTest {
        val sam = created("Sam")
        active.failure = AppError.Storage

        assertEquals(Outcome.Failure(AppError.Storage), active.select(sam.id))
        assertEquals(listOf<Outcome<Person?>>(Outcome.Failure(AppError.Storage)), active.observe().toList())
    }

    private suspend fun created(name: String): Person {
        val details = PersonDetails(name, Accent.Olive, IdentityShape.Square, Relation.CaredFor)
        return (people.create(details) as Outcome.Success).value
    }
}
