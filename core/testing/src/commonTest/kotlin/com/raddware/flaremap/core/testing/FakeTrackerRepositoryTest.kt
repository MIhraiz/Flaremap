package com.raddware.flaremap.core.testing

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.UnitKey
import com.raddware.flaremap.core.data.trackers.InputStyle
import com.raddware.flaremap.core.data.trackers.TrackerDefinition
import com.raddware.flaremap.core.data.trackers.TrackerEntryDetails
import com.raddware.flaremap.core.data.trackers.TrackerKey
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

class FakeTrackerRepositoryTest {
    private val clock = TestClock(Instant.parse("2026-12-06T12:00:00Z"))
    private val definitions = FakeTrackerDefinitionRepository(
        listOf(
            TrackerDefinition(TrackerKey.Stress, InputStyle.ShapeScale, null),
            TrackerDefinition(TrackerKey.Water, InputStyle.Counter, UnitKey.Glasses),
        ),
    )
    private val repository = FakeTrackerRepository(definitions, SequentialIdGenerator("t"), clock)

    private fun details(key: String = "water", amount: Int = 2, time: Instant = clock.now()) =
        TrackerEntryDetails(key, time, "UTC", amount)

    @Test
    fun trackersStartOffAndASwitchIsPerPerson() = runTest {
        assertEquals(Outcome.Success(emptySet()), repository.observeEnabled("p1").first())

        assertEquals(Outcome.Success(Unit), repository.setEnabled("p1", "water", true))
        repository.setEnabled("p1", "stress", true)
        repository.setEnabled("p1", "stress", false)

        assertEquals(Outcome.Success(setOf("water")), repository.observeEnabled("p1").first())
        assertEquals(Outcome.Success(emptySet()), repository.observeEnabled("p2").first())
        assertEquals(Outcome.Failure(AppError.Invalid), repository.setEnabled("p1", "cycle", true))
    }

    @Test
    fun replaceEnabledSwitchesExactlyTheChosenOnes() = runTest {
        repository.setEnabled("p1", "stress", true)

        assertEquals(Outcome.Success(Unit), repository.replaceEnabled("p1", setOf("water")))
        assertEquals(Outcome.Success(setOf("water")), repository.observeEnabled("p1").first())
        assertEquals(Outcome.Failure(AppError.Invalid), repository.replaceEnabled("p1", setOf("water", "cycle")))
        assertEquals(Outcome.Success(setOf("water")), repository.observeEnabled("p1").first())
    }

    @Test
    fun anOldEntryCanBeEditedButNotMovedOutOfTheWindow() = runTest {
        val entry = (repository.add("p1", details(amount = 2)) as Outcome.Success).value
        clock.advanceBy(40.days)

        val edited = (repository.update(entry.id, details(amount = 5, time = entry.time)) as Outcome.Success).value

        assertEquals(entry.copy(amount = 5), edited)
        assertEquals(
            Outcome.Failure(AppError.Invalid),
            repository.update(entry.id, details(time = entry.time + 1.days)),
        )
        assertEquals(Outcome.Failure(AppError.Invalid), repository.update(entry.id, details("stress", 3, entry.time)))
        assertEquals(Outcome.Failure(AppError.NotFound), repository.update("missing", details()))
    }

    @Test
    fun aTrackerAddedToTheDefinitionsIsAcceptedWithNoOtherChange() = runTest {
        assertEquals(Outcome.Failure(AppError.Invalid), repository.add("p1", details("caffeine", 1)))

        definitions.offered += TrackerDefinition(TrackerKey.Caffeine, InputStyle.Counter, UnitKey.Drinks)

        assertEquals(Outcome.Success(Unit), repository.setEnabled("p1", "caffeine", true))
        assertEquals("caffeine", (repository.add("p1", details("caffeine", 1)) as Outcome.Success).value.trackerKey)
    }

    @Test
    fun anEntryHasTheNextIdAndTheLocalDayAndIsListedInItsRange() = runTest {
        val entry = (repository.add("p1", details()) as Outcome.Success).value
        val yesterday = (repository.add("p1", details(time = clock.now() - 1.days)) as Outcome.Success).value

        assertEquals("t1", entry.id)
        assertEquals(yesterday.localDay + 1, entry.localDay)
        val today = repository.observeEntries("p1", entry.localDay, entry.localDay).first()
        assertEquals(Outcome.Success(listOf(entry)), today)
        assertEquals(
            Outcome.Success(listOf(yesterday, entry)),
            repository.observeEntries("p1", yesterday.localDay, entry.localDay).first(),
        )
        assertEquals(Outcome.Success(emptyList()), repository.observeEntries("p2", 0, 100_000).first())
    }

    @Test
    fun anAmountThatDoesNotFitTheStyleOrADayOutOfRangeIsInvalid() = runTest {
        val invalid = Outcome.Failure(AppError.Invalid)

        assertEquals(invalid, repository.add("p1", details("stress", 6)))
        assertEquals(invalid, repository.add("p1", details("stress", 0)))
        assertEquals(invalid, repository.add("p1", details("water", 0)))
        assertEquals(invalid, repository.add("p1", details(time = clock.now() - 31.days)))
        assertEquals(invalid, repository.add("p1", details().copy(zoneId = "Nowhere/Land")))
    }

    @Test
    fun deleteRemovesAnEntryAndAnUnknownIdIsNotFound() = runTest {
        val entry = (repository.add("p1", details()) as Outcome.Success).value

        assertEquals(Outcome.Success(Unit), repository.delete(entry.id))
        assertEquals(Outcome.Failure(AppError.NotFound), repository.delete(entry.id))
        assertEquals(emptyList(), repository.allEntries)
    }

    @Test
    fun anUnknownPersonIsNotFoundWhenPeopleAreGiven() = runTest {
        val strict = FakeTrackerRepository(definitions, SequentialIdGenerator("t"), clock, FakePersonRepository())

        assertEquals(Outcome.Failure(AppError.NotFound), strict.add("nobody", details()))
        assertEquals(Outcome.Failure(AppError.NotFound), strict.setEnabled("nobody", "water", true))
    }

    @Test
    fun aFailureIsReturnedByEveryCallAndEmittedOnceByFlows() = runTest {
        repository.failure = AppError.Storage
        val storage = Outcome.Failure(AppError.Storage)

        assertEquals(storage, repository.add("p1", details()))
        assertEquals(storage, repository.delete("t1"))
        assertEquals(storage, repository.setEnabled("p1", "water", true))
        assertEquals(listOf<Outcome<Set<String>>>(storage), repository.observeEnabled("p1").toList())
        assertEquals(listOf(storage), repository.observeEntries("p1", 0, 1).toList())
    }
}
