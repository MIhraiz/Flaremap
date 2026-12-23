package com.raddware.flaremap.core.testing

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.checkin.BodyRegion
import com.raddware.flaremap.core.data.checkin.CheckIn
import com.raddware.flaremap.core.data.checkin.CheckInDetails
import com.raddware.flaremap.core.data.checkin.CheckInRules
import com.raddware.flaremap.core.data.checkin.CheckInSave
import com.raddware.flaremap.core.data.checkin.EntryDetails
import com.raddware.flaremap.core.data.checkin.EntrySource
import com.raddware.flaremap.core.data.checkin.MetricReading
import com.raddware.flaremap.core.data.checkin.ReadingValue
import com.raddware.flaremap.core.data.checkin.RegionSeverity
import com.raddware.flaremap.core.data.illnesses.IllnessDetails
import com.raddware.flaremap.core.data.illnesses.MetricDetails
import com.raddware.flaremap.core.data.illnesses.MetricDirection
import com.raddware.flaremap.core.data.illnesses.MetricType
import com.raddware.flaremap.core.data.people.PersonDetails
import com.raddware.flaremap.core.data.people.Relation
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

class FakeCheckInRepositoryTest {
    private val clock = TestClock(Instant.parse("2026-12-06T12:00:00Z"))
    private val illnesses = FakeIllnessRepository(SequentialIdGenerator("i"), clock)
    private val metrics = FakeMetricRepository(illnesses)
    private val repository = FakeCheckInRepository(illnesses, SequentialIdGenerator("c"), clock)

    @Test
    fun aCreatedSheetHasTheNextIdTheLocalDayAndTheCreationTimeAsItsUpdateTime() = runTest {
        val setup = illnessWithMetrics()

        val sheet = repository.create("p1", details(setup, reading(setup.itch, 6.0), note = " rough ")).saved()

        assertEquals("c1", sheet.id)
        assertEquals("rough", sheet.note)
        assertEquals(CheckInRules.localDay(clock.now(), "UTC"), sheet.localDay)
        assertEquals(sheet.created, sheet.updated)
        assertEquals(listOf(MetricReading(setup.itch, ReadingValue.Number(6.0))), sheet.entries.single().readings)
        assertEquals(Outcome.Success(listOf(sheet)), repository.observeDay("p1", sheet.localDay).first())
        assertEquals(Outcome.Success(emptyList()), repository.observeDay("p2", sheet.localDay).first())
    }

    @Test
    fun aSheetThatBreaksTheRulesIsInvalidAndNothingIsStored() = runTest {
        val setup = illnessWithMetrics()

        val invalid = Outcome.Failure(AppError.Invalid)
        assertEquals(invalid, repository.create("p1", details(setup, reading(setup.itch, 11.0))))
        assertEquals(invalid, repository.create("p1", details(setup, time = clock.now() - 31.days)))
        assertEquals(invalid, repository.create("p2", details(setup)))
        assertEquals(emptyList(), repository.checkIns)
    }

    @Test
    fun anUnknownPersonIsNotFoundWhenThePeopleAreKnown() = runTest {
        val setup = illnessWithMetrics()
        val known = FakeCheckInRepository(illnesses, clock = clock, people = FakePersonRepository())

        assertEquals(Outcome.Failure(AppError.NotFound), known.create("p1", details(setup)))
    }

    /** As the database's cascade does. The sheets are of `p1`, the first person made here. */
    @Test
    fun aDeletedPersonsSheetsGoWhenThePeopleAreKnown() = runTest {
        val setup = illnessWithMetrics()
        val people = FakePersonRepository(SequentialIdGenerator("p"))
        people.create(PersonDetails("Sam", Accent.Rose, IdentityShape.Arch, Relation.Me))
        people.create(PersonDetails("Mia", Accent.Blue, IdentityShape.Pill, Relation.CaredFor))
        val known = FakeCheckInRepository(illnesses, clock = clock, people = people)
        known.create("p1", details(setup)).saved()

        people.delete("p2")
        assertEquals(1, known.checkIns.size)
        people.delete("p1")
        assertEquals(1, known.checkIns.size, "The last person cannot be deleted")
        people.deleteEveryone()
        assertEquals(emptyList(), known.checkIns)
    }

    @Test
    fun sheetsComeEarliestFirstWithinADayAndARangeIsInclusive() = runTest {
        val setup = illnessWithMetrics()
        val late = repository.create("p1", details(setup, time = clock.now() + 1.hours)).saved()
        val other = illnesses.create(
            "p1",
            IllnessDetails("Asthma", Accent.Rose, IdentityShape.Arch),
            listOf(MetricDetails(MetricType.Scale, "Wheeze", false, MetricDirection.Lower, null)),
        ).saved()
        val earlySheet = details(setup, time = clock.now() - 1.hours)
            .copy(entries = listOf(EntryDetails(other.id, EntrySource.Sheet, emptyList())))
        val early = repository.create("p1", earlySheet).saved()
        val yesterday = repository.create("p1", details(setup, time = clock.now() - 1.days)).saved()

        val day = late.localDay
        assertEquals(Outcome.Success(listOf(early, late)), repository.observeDay("p1", day).first())
        val twoDays = repository.observeRange("p1", day - 1, day).first()
        assertEquals(Outcome.Success(listOf(yesterday, early, late)), twoDays)
        assertEquals(Outcome.Success(listOf(yesterday)), repository.observeRange("p1", day - 1, day - 1).first())
    }

    @Test
    fun anUpdateReplacesTheSheetKeepsItsCreationTimeAndMayKeepAnOlderDay() = runTest {
        val setup = illnessWithMetrics()
        val oldTime = clock.now() - 20.days
        val sheet = repository.create("p1", details(setup, reading(setup.itch, 2.0), time = oldTime)).saved()
        clock.advanceBy(15.days)

        val band = reading(setup.itch, 5.0, band = true)
        val edited = details(setup, band, time = oldTime + 1.hours, note = "edited", travel = true)
        val updated = repository.update(sheet.id, edited).saved()

        assertEquals(sheet.id, updated.id)
        assertEquals(sheet.created, updated.created)
        assertEquals(clock.now(), updated.updated)
        assertEquals(ReadingValue.Number(5.0, band = true), updated.entries.single().readings.single().value)
        assertEquals(true, updated.travel)
        assertEquals(Outcome.Success(updated), repository.observe(sheet.id).first())
        val tooOld = details(setup, time = clock.now() - 40.days)
        assertEquals(Outcome.Failure(AppError.Invalid), repository.update(sheet.id, tooOld))
        assertEquals(Outcome.Failure(AppError.NotFound), repository.update("x", edited))
    }

    @Test
    fun aRetiredMetricStaysInTheSheetThatHasItButCannotBeAddedToANewOne() = runTest {
        val setup = illnessWithMetrics()
        val sheet = repository.create("p1", details(setup, reading(setup.itch, 2.0))).saved()
        metrics.remove(setup.itch)

        assertTrue(repository.update(sheet.id, details(setup, reading(setup.itch, 3.0))) is Outcome.Success)
        val again = repository.create("p1", details(setup, reading(setup.itch, 3.0)))
        assertEquals(Outcome.Failure(AppError.Invalid), again)
    }

    @Test
    fun aNewSheetNeedsAnActiveIllnessButAnEditAcceptsAnArchivedOne() = runTest {
        val setup = illnessWithMetrics()
        val sheet = repository.create("p1", details(setup, reading(setup.itch, 2.0))).saved()
        illnesses.archive(setup.illness)

        assertEquals(Outcome.Failure(AppError.Invalid), repository.create("p1", details(setup)))
        assertTrue(repository.update(sheet.id, details(setup, reading(setup.itch, 3.0))) is Outcome.Success)
    }

    @Test
    fun deleteRemovesTheSheetAndAnUnknownIdIsNotFound() = runTest {
        val setup = illnessWithMetrics()
        val sheet = repository.create("p1", details(setup)).saved()

        assertEquals(Outcome.Success(Unit), repository.delete(sheet.id))
        assertEquals(Outcome.Failure(AppError.NotFound), repository.delete(sheet.id))
        assertEquals(Outcome.Success(null), repository.observe(sheet.id).first())
    }

    @Test
    fun theLastEntryIsTheLatestNotInTheFutureWithOnlyActiveMetrics() = runTest {
        val setup = illnessWithMetrics()
        assertEquals(Outcome.Success(null), repository.lastEntry("p1", setup.illness))
        repository.create("p1", details(setup, reading(setup.itch, 1.0), time = clock.now() - 2.days))
        val face = reading(setup.areas, RegionSeverity(BodyRegion.FrontFace, 2))
        val newer = repository.create(
            "p1",
            details(setup, reading(setup.itch, 4.0), face, time = clock.now() - 1.days),
        ).saved()
        repository.create("p1", details(setup, reading(setup.itch, 9.0), time = clock.now() + 1.hours))
        metrics.remove(setup.itch)

        val last = (repository.lastEntry("p1", setup.illness) as Outcome.Success).value

        assertEquals(newer.entries.single().id, last?.id)
        assertEquals(listOf(setup.areas), last?.readings?.map { it.metricId })
        assertNull((repository.lastEntry("p2", setup.illness) as Outcome.Success).value)
    }

    @Test
    fun aFailureSetAfterAFlowIsMadeIsSeenWhenItIsCollected() = runTest {
        val setup = illnessWithMetrics()
        val sheet = repository.create("p1", details(setup)).saved()
        val range = repository.observeRange("p1", sheet.localDay, sheet.localDay)
        val one = repository.observe(sheet.id)

        repository.failure = AppError.Storage

        val storage = Outcome.Failure(AppError.Storage)
        assertEquals(listOf<Outcome<List<CheckIn>>>(storage), range.toList())
        assertEquals(listOf<Outcome<CheckIn?>>(storage), one.toList())
    }

    @Test
    fun aSetFailureFailsEveryCallAndAFlowEndsAfterIt() = runTest {
        val setup = illnessWithMetrics()
        val sheet = repository.create("p1", details(setup)).saved()
        repository.failure = AppError.Storage
        val storage = Outcome.Failure(AppError.Storage)

        assertEquals(storage, repository.create("p1", details(setup)))
        assertEquals(storage, repository.update(sheet.id, details(setup)))
        assertEquals(storage, repository.delete(sheet.id))
        assertEquals(storage, repository.lastEntry("p1", setup.illness))
        assertEquals(storage, repository.entryOn("p1", setup.illness, 0))
        assertEquals(listOf<Outcome<List<CheckIn>>>(storage), repository.observeDay("p1", sheet.localDay).toList())
        assertEquals(listOf<Outcome<List<CheckIn>>>(storage), repository.observeRange("p1", 0, 1).toList())
        assertEquals(listOf<Outcome<CheckIn?>>(storage), repository.observe(sheet.id).toList())
        assertEquals(listOf(sheet), repository.checkIns)

        repository.failure = null
        assertEquals(Outcome.Success<CheckIn?>(sheet), repository.observe(sheet.id).first())
    }

    @Test
    fun anIllnessHasOneEntryADay() = runTest {
        val setup = illnessWithMetrics()
        val first = repository.create("p1", details(setup)).saved()

        val again = repository.create("p1", details(setup, time = clock.now() + 1.hours))

        assertEquals(Outcome.Success(CheckInSave.EntryTaken(setup.illness, first.localDay, first.id)), again)
        assertEquals(listOf(first), repository.checkIns)
    }

    @Test
    fun aSheetCannotMoveOntoATakenDayButCanBeEditedOnItsOwn() = runTest {
        val setup = illnessWithMetrics()
        val today = repository.create("p1", details(setup)).saved()
        val yesterday = repository.create("p1", details(setup, time = clock.now() - 1.days)).saved()

        val moved = repository.update(yesterday.id, details(setup, time = clock.now()))
        val edited = repository.update(yesterday.id, details(setup, time = clock.now() - 1.days, note = "same day"))

        assertEquals(Outcome.Success(CheckInSave.EntryTaken(setup.illness, today.localDay, today.id)), moved)
        assertEquals("same day", edited.saved().note)
        assertEquals(yesterday.localDay, repository.checkIns.single { it.id == yesterday.id }.localDay)
    }

    @Test
    fun entryOnFindsTheSheetOfThatPersonAndDay() = runTest {
        val setup = illnessWithMetrics()
        val sheet = repository.create("p1", details(setup)).saved()

        assertEquals(Outcome.Success(sheet), repository.entryOn("p1", setup.illness, sheet.localDay))
        assertEquals(Outcome.Success(null), repository.entryOn("p2", setup.illness, sheet.localDay))
        assertEquals(Outcome.Success(null), repository.entryOn("p1", setup.illness, sheet.localDay - 1))
    }

    private class Setup(val illness: String, val itch: String, val areas: String)

    private suspend fun illnessWithMetrics(): Setup {
        val illness = illnesses.create(
            "p1",
            IllnessDetails("Eczema", Accent.Rose, IdentityShape.Arch),
            listOf(
                MetricDetails(MetricType.Scale, "Itch", true, MetricDirection.Lower, null),
                MetricDetails(MetricType.BodyArea, "Areas", false, MetricDirection.None, null),
            ),
        ).saved()
        val (itch, areas) = metrics.observeActive(illness.id).first().value()
        return Setup(illness.id, itch.id, areas.id)
    }

    private fun reading(metricId: String, value: Double, band: Boolean = false) =
        MetricReading(metricId, ReadingValue.Number(value, band))

    private fun reading(metricId: String, vararg regions: RegionSeverity) =
        MetricReading(metricId, ReadingValue.BodyAreas(regions.toList()))

    private fun details(
        setup: Setup,
        vararg readings: MetricReading,
        time: Instant = clock.now(),
        note: String? = null,
        travel: Boolean = false,
    ) = CheckInDetails(
        time,
        "UTC",
        note,
        travel,
        stress = false,
        entries = listOf(EntryDetails(setup.illness, EntrySource.Sheet, readings.toList())),
    )
}

/** The sheet of a save that is expected to have been saved; the test fails on anything else. */
private fun Outcome<CheckInSave>.saved(): CheckIn {
    val result = (this as? Outcome.Success)?.value as? CheckInSave.Saved
    return checkNotNull(result) { "not saved: $this" }.checkIn
}
