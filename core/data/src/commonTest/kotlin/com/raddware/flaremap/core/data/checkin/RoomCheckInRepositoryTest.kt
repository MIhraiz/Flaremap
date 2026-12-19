package com.raddware.flaremap.core.data.checkin

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.AppDatabase
import com.raddware.flaremap.core.data.illnesses.ECZEMA
import com.raddware.flaremap.core.data.illnesses.IllnessDetails
import com.raddware.flaremap.core.data.illnesses.IllnessFixture
import com.raddware.flaremap.core.data.illnesses.MetricDetails
import com.raddware.flaremap.core.data.illnesses.MetricDirection
import com.raddware.flaremap.core.data.illnesses.MetricType
import com.raddware.flaremap.core.data.illnesses.count
import com.raddware.flaremap.core.data.illnesses.fixture
import com.raddware.flaremap.core.data.illnesses.persons
import com.raddware.flaremap.core.data.illnesses.saved
import com.raddware.flaremap.core.data.people.applicationScope
import com.raddware.flaremap.core.data.people.execute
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
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours

class RoomCheckInRepositoryTest {
    @Test
    fun aSavedSheetIsReadBackWithEveryKindOfReadingInOrder() = withSetup { f, repository, s ->
        val details = details(
            s,
            note = " rough ",
            travel = true,
            readings = listOf(
                MetricReading(s.itch, ReadingValue.Number(7.0, band = true)),
                MetricReading(s.puffs, ReadingValue.Number(3.0)),
                MetricReading(s.note, ReadingValue.Text(" slept badly ")),
                MetricReading(s.areas, areas(BodyRegion.FrontFace to 2, BodyRegion.BackLowerBack to 9)),
            ),
        )

        val sheet = repository.create(f.sam.id, details).saved()

        assertEquals("rough", sheet.note)
        assertEquals(true, sheet.travel)
        assertEquals(f.clock.now(), sheet.created)
        assertEquals(sheet.created, sheet.updated)
        assertEquals(0L, sheet.localDay)
        val readings = sheet.entries.single().readings
        assertEquals(
            listOf(
                ReadingValue.Number(7.0, band = true),
                ReadingValue.Number(3.0),
                ReadingValue.Text("slept badly"),
                areas(BodyRegion.FrontFace to 2, BodyRegion.BackLowerBack to 9),
            ),
            readings.map { it.value },
        )
        assertEquals(Outcome.Success(sheet), repository.observe(sheet.id).first().let { it.nonNull() })
        assertEquals(Outcome.Success(listOf(sheet)), repository.observeDay(f.sam.id, sheet.localDay).first())
    }

    @Test
    fun aSheetThatBreaksTheRulesIsInvalidAndNothingIsWritten() = withSetup { f, repository, s ->
        val tooHigh = details(s, readings = listOf(MetricReading(s.itch, ReadingValue.Number(11.0))))
        val tooOld = details(s, time = f.clock.now() - 31.days)

        assertEquals(Outcome.Failure(AppError.Invalid), repository.create(f.sam.id, tooHigh))
        assertEquals(Outcome.Failure(AppError.Invalid), repository.create(f.sam.id, tooOld))
        assertEquals(Outcome.Failure(AppError.Invalid), repository.create(f.alex.id, details(s)))
        assertEquals(Outcome.Failure(AppError.NotFound), repository.create("nobody", details(s)))
        listOf("check_in", "illness_entry", "metric_value", "region_value").forEach {
            assertEquals(0, s.database.count(it), it)
        }
    }

    @Test
    fun anotherPersonsSheetsAreNeverReturned() = withSetup { f, repository, s ->
        val sams = repository.create(f.sam.id, details(s)).saved()
        val alexIllness = f.illnesses.create(f.alex.id, ECZEMA, listOf(ITCH_DETAILS)).saved()
        val alexItch = f.metrics.observeActive(alexIllness.id).first().value().single()
        val alexs = repository.create(
            f.alex.id,
            CheckInDetails(
                f.clock.now(),
                "UTC",
                null,
                travel = false,
                stress = false,
                entries = listOf(
                    EntryDetails(
                        alexIllness.id,
                        EntrySource.Sheet,
                        listOf(MetricReading(alexItch.id, ReadingValue.Number(2.0))),
                    ),
                ),
            ),
        ).saved()

        assertEquals(Outcome.Success(listOf(sams)), repository.observeRange(f.sam.id, -100, 100).first())
        assertEquals(Outcome.Success(listOf(alexs)), repository.observeRange(f.alex.id, -100, 100).first())
        assertNull((repository.lastEntry(f.alex.id, s.illness) as Outcome.Success).value)
        val sheetOwners = s.database.persons("check_in")
        assertEquals(listOf(f.sam.id, f.alex.id), sheetOwners)
        // A sheet of one person cannot use another person's illness.
        val crossed = details(s)
        assertEquals(Outcome.Failure(AppError.Invalid), repository.create(f.alex.id, crossed))
    }

    @Test
    fun rangesAreInclusiveAndEarliestFirst() = withSetup { f, repository, s ->
        val late = repository.create(f.sam.id, details(s, time = f.clock.now() + 1.hours)).saved()
        val other = f.illnesses.create(
            f.sam.id,
            IllnessDetails(
                "Asthma",
                com.raddware.flaremap.core.model.Accent.Rose,
                com.raddware.flaremap.core.model.IdentityShape.Arch,
            ),
            listOf(ITCH_DETAILS),
        ).saved()
        val earlySheet = details(s, time = f.clock.now())
            .copy(entries = listOf(EntryDetails(other.id, EntrySource.Sheet, emptyList())))
        val early = repository.create(f.sam.id, earlySheet).saved()
        val yesterday = repository.create(f.sam.id, details(s, time = f.clock.now() - 1.days)).saved()

        assertEquals(Outcome.Success(listOf(early, late)), repository.observeDay(f.sam.id, 0).first())
        assertEquals(Outcome.Success(listOf(yesterday, early, late)), repository.observeRange(f.sam.id, -1, 0).first())
        assertEquals(Outcome.Success(listOf(yesterday)), repository.observeRange(f.sam.id, -1, -1).first())
    }

    @Test
    fun anUpdateReplacesTheRowsKeepsTheIdAndCreationTimeAndLeavesNoOrphans() = withSetup { f, repository, s ->
        val sheet = repository.create(
            f.sam.id,
            details(
                s,
                readings = listOf(MetricReading(s.areas, areas(BodyRegion.FrontHead to 4, BodyRegion.BackNeck to 1))),
            ),
        ).saved()
        f.clock.advanceBy(2.hours)

        val updated = repository.update(
            sheet.id,
            details(s, note = "edited", readings = listOf(MetricReading(s.itch, ReadingValue.Number(5.0)))),
        ).saved()

        assertEquals(sheet.id, updated.id)
        assertEquals(sheet.created, updated.created)
        assertEquals(f.clock.now(), updated.updated)
        assertEquals("edited", updated.note)
        assertEquals(Outcome.Success(updated), repository.observe(sheet.id).first().nonNull())
        assertEquals(1, s.database.count("check_in"))
        assertEquals(1, s.database.count("illness_entry"))
        assertEquals(1, s.database.count("metric_value"))
        assertEquals(0, s.database.count("region_value"))
        assertEquals(Outcome.Failure(AppError.NotFound), repository.update("x", details(s)))
        assertEquals(
            Outcome.Failure(AppError.Invalid),
            repository.update(sheet.id, details(s).copy(entries = emptyList())),
        )
    }

    @Test
    fun anOlderSheetCanBeEditedButNotMovedBeyondTheWindow() = withSetup { f, repository, s ->
        val sheet = repository.create(f.sam.id, details(s, time = f.clock.now() - 20.days)).saved()
        f.clock.advanceBy(15.days)

        assertTrue(
            repository.update(sheet.id, details(s, time = sheet.time + 1.hours, note = "late edit")) is Outcome.Success,
        )
        assertEquals(
            Outcome.Failure(AppError.Invalid),
            repository.update(sheet.id, details(s, time = f.clock.now() - 40.days)),
        )
    }

    @Test
    fun aRetiredMetricStaysInASheetThatHasItAndAnArchivedIllnessAcceptsEditsOnly() = withSetup { f, repository, s ->
        val sheet = repository.create(
            f.sam.id,
            details(s, readings = listOf(MetricReading(s.itch, ReadingValue.Number(2.0)))),
        ).saved()
        f.metrics.remove(s.itch)
        f.illnesses.archive(s.illness)

        val sameReading = details(s, readings = listOf(MetricReading(s.itch, ReadingValue.Number(3.0))))
        assertTrue(repository.update(sheet.id, sameReading) is Outcome.Success)
        assertEquals(Outcome.Failure(AppError.Invalid), repository.create(f.sam.id, details(s)))
    }

    @Test
    fun aRangeOfMoreSheetsThanSqliteAllowsBoundVariablesIsStillRead() = withSetup { f, repository, s ->
        // 40,000 sheets (one day each) with one entry each are more ids than the 32,766 variables SQLite binds
        // in one statement.
        val count = 40_000
        s.database.execute(
            "WITH RECURSIVE n(i) AS (SELECT 1 UNION ALL SELECT i + 1 FROM n WHERE i < $count) " +
                "INSERT INTO check_in (id, person_id, time, zone_id, local_day, note, travel, stress, " +
                "created_at, updated_at) SELECT 'bulk' || i, '${f.sam.id}', i, 'UTC', i, NULL, 0, 0, i, i FROM n",
        )
        s.database.execute(
            "INSERT INTO illness_entry (id, person_id, check_in_id, illness_id, local_day, source) " +
                "SELECT 'entry' || id, person_id, id, '${s.illness}', local_day, 'sheet' " +
                "FROM check_in WHERE id LIKE 'bulk%'",
        )

        val sheets = (repository.observeRange(f.sam.id, 0, count.toLong()).first() as Outcome.Success).value

        assertEquals(count, sheets.size)
        assertEquals("entrybulk1", sheets.first().entries.single().id)
        assertEquals(listOf("entrybulk$count"), sheets.last().entries.map { it.id })
    }

    @Test
    fun deletingASheetDeletesItsRowsAndAnUnknownIdIsNotFound() = withSetup { f, repository, s ->
        val sheet = repository.create(
            f.sam.id,
            details(s, readings = listOf(MetricReading(s.areas, areas(BodyRegion.FrontHead to 4)))),
        ).saved()

        assertEquals(Outcome.Success(Unit), repository.delete(sheet.id))

        listOf("check_in", "illness_entry", "metric_value", "region_value").forEach {
            assertEquals(0, s.database.count(it), it)
        }
        assertEquals(Outcome.Failure(AppError.NotFound), repository.delete(sheet.id))
        assertEquals(Outcome.Success(null), repository.observe(sheet.id).first())
    }

    @Test
    fun deletingAPersonDeletesTheirSheetsAndRowsAndNobodyElses() = withSetup { f, repository, s ->
        // No pragma is set here: Room turns foreign keys on itself because the entities declare them.
        repository.create(
            f.sam.id,
            details(
                s,
                readings = listOf(
                    MetricReading(s.areas, areas(BodyRegion.FrontHead to 4)),
                    MetricReading(s.itch, ReadingValue.Number(1.0)),
                ),
            ),
        )
        val alexIllness = f.illnesses.create(f.alex.id, ECZEMA, listOf(ITCH_DETAILS)).saved()
        val alexItch = f.metrics.observeActive(alexIllness.id).first().value().single()
        repository.create(
            f.alex.id,
            CheckInDetails(
                f.clock.now(),
                "UTC",
                null,
                travel = false,
                stress = false,
                entries = listOf(
                    EntryDetails(
                        alexIllness.id,
                        EntrySource.Sheet,
                        listOf(MetricReading(alexItch.id, ReadingValue.Number(2.0))),
                    ),
                ),
            ),
        ).saved()

        assertEquals(Outcome.Success(Unit), f.people.delete(f.sam.id))

        assertEquals(1, s.database.count("check_in"))
        assertEquals(1, s.database.count("illness_entry"))
        assertEquals(1, s.database.count("metric_value"))
        assertEquals(0, s.database.count("region_value"))
    }

    @Test
    fun theLastEntryIsTheLatestNotInTheFutureWithOnlyActiveMetrics() = withSetup { f, repository, s ->
        assertEquals(Outcome.Success(null), repository.lastEntry(f.sam.id, s.illness))
        repository.create(
            f.sam.id,
            details(
                s,
                time = f.clock.now() - 2.days,
                readings = listOf(MetricReading(s.itch, ReadingValue.Number(1.0))),
            ),
        )
        val newer = repository.create(
            f.sam.id,
            details(
                s,
                time = f.clock.now() - 1.days,
                readings = listOf(
                    MetricReading(s.itch, ReadingValue.Number(4.0)),
                    MetricReading(s.puffs, ReadingValue.Number(2.0)),
                ),
            ),
        ).saved()
        repository.create(
            f.sam.id,
            details(
                s,
                time = f.clock.now() + 1.hours,
                readings = listOf(MetricReading(s.itch, ReadingValue.Number(9.0))),
            ),
        )
        f.metrics.remove(s.itch)

        val last = (repository.lastEntry(f.sam.id, s.illness) as Outcome.Success).value

        assertEquals(newer.entries.single().id, last?.id)
        assertEquals(listOf(s.puffs), last?.readings?.map { it.metricId })
    }

    @Test
    fun aRowWithAnUnknownKeyIsAStorageFailure() = withSetup { f, repository, s ->
        val sheet =
            repository.create(
                f.sam.id,
                details(s, readings = listOf(MetricReading(s.areas, areas(BodyRegion.FrontHead to 4)))),
            ).saved()

        s.database.execute("UPDATE region_value SET region = 'front_tail'")

        val storage = Outcome.Failure(AppError.Storage)
        assertEquals(listOf<Outcome<List<CheckIn>>>(storage), repository.observeDay(f.sam.id, sheet.localDay).toList())
        assertEquals(listOf<Outcome<CheckIn?>>(storage), repository.observe(sheet.id).toList())
        assertEquals(storage, repository.lastEntry(f.sam.id, s.illness))
        assertEquals(storage, repository.update(sheet.id, details(s)))
    }

    @Test
    fun aStorageFailureIsAStorageError() = runTest {
        val repository = repository(FailingCheckInDao { sqliteFailure() })
        val storage = Outcome.Failure(AppError.Storage)
        val some =
            CheckInDetails(TestClock(START).now(), "UTC", null, travel = false, stress = false, entries = emptyList())

        assertEquals(storage, repository.create("p1", some))
        assertEquals(storage, repository.update("c1", some))
        assertEquals(storage, repository.delete("c1"))
        assertEquals(storage, repository.lastEntry("p1", "i1"))
        assertEquals(storage, repository.entryOn("p1", "i1", 0))
        assertEquals(listOf<Outcome<List<CheckIn>>>(storage), repository.observeDay("p1", 0).toList())
        assertEquals(listOf<Outcome<List<CheckIn>>>(storage), repository.observeRange("p1", 0, 1).toList())
        assertEquals(listOf<Outcome<CheckIn?>>(storage), repository.observe("c1").toList())
    }

    @Test
    fun aFailureOtherThanSqliteIsNotCaught() = runTest {
        val repository = repository(FailingCheckInDao { throw IllegalStateException("not storage") })

        assertFailsWith<IllegalStateException> { repository.delete("c1") }
        assertFailsWith<IllegalStateException> { repository.lastEntry("p1", "i1") }
        assertFailsWith<IllegalStateException> { repository.observe("c1").first() }
    }

    private class Setup(
        val database: AppDatabase,
        val illness: String,
        val itch: String,
        val puffs: String,
        val note: String,
        val areas: String,
    )

    private fun TestScope.repository(dao: CheckInDao) = RoomCheckInRepository(
        dao,
        SequentialIdGenerator("c"),
        TestClock(START),
        applicationScope(),
        NoDetection,
        NoTransaction,
    )

    private fun withSetup(block: suspend TestScope.(IllnessFixture, CheckInRepository, Setup) -> Unit) =
        withDatabase { database ->
            val f = fixture(database)
            val illness = f.illnesses.create(
                f.sam.id,
                IllnessDetails(
                    "Eczema",
                    com.raddware.flaremap.core.model.Accent.Rose,
                    com.raddware.flaremap.core.model.IdentityShape.Arch,
                ),
                listOf(
                    ITCH_DETAILS,
                    MetricDetails(MetricType.Count, "Puffs", false, MetricDirection.Lower, "puffs"),
                    MetricDetails(MetricType.Note, "Notes", false, MetricDirection.None, null),
                    MetricDetails(MetricType.BodyArea, "Areas", false, MetricDirection.None, null),
                ),
            ).saved()
            val metrics = f.metrics.observeActive(illness.id).first().value().map { it.id }
            block(
                f,
                RoomCheckInRepository(
                    database.checkInDao(),
                    SequentialIdGenerator("c"),
                    f.clock,
                    applicationScope(),
                    NoDetection,
                    RoomTransactionRunner(database),
                ),
                Setup(database, illness.id, metrics[0], metrics[1], metrics[2], metrics[3]),
            )
        }

    private fun details(
        s: Setup,
        time: kotlin.time.Instant = START,
        note: String? = null,
        travel: Boolean = false,
        readings: List<MetricReading> = emptyList(),
    ) = CheckInDetails(
        time,
        "UTC",
        note,
        travel,
        stress = false,
        entries = listOf(EntryDetails(s.illness, EntrySource.Sheet, readings)),
    )

    private fun areas(vararg regions: Pair<BodyRegion, Int>) =
        ReadingValue.BodyAreas(regions.map { RegionSeverity(it.first, it.second) })

    private fun Outcome<CheckIn?>.nonNull(): Outcome<CheckIn> = when (this) {
        is Outcome.Success -> Outcome.Success(value ?: error("no sheet"))
        is Outcome.Failure -> this
    }

    private companion object {
        val START = com.raddware.flaremap.core.data.illnesses.START
        val ITCH_DETAILS = MetricDetails(MetricType.Scale, "Itch", true, MetricDirection.Lower, null)
    }
}
