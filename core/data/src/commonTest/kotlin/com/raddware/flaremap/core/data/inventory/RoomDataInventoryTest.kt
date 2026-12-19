package com.raddware.flaremap.core.data.inventory

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.ApplicationScope
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.AppDatabase
import com.raddware.flaremap.core.data.people.applicationScope
import com.raddware.flaremap.core.data.people.execute
import com.raddware.flaremap.core.data.people.foreground
import com.raddware.flaremap.core.data.people.sqliteFailure
import com.raddware.flaremap.core.data.people.value
import com.raddware.flaremap.core.data.people.withDatabase
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.testing.FakeTimeZoneSource
import com.raddware.flaremap.core.testing.FakeTrackerDefinitionRepository
import com.raddware.flaremap.core.testing.TestClock
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class RoomDataInventoryTest {
    private val trackers = FakeTrackerDefinitionRepository(TRACKERS)
    private val filled =
        DataCounts(people = 2, illnesses = 2, checkIns = 3, meals = 2, sleep = 2, treatments = 2)

    @Test
    fun theCountsCoverEveryoneAndCountEachRecordOnce() = withDatabase { database ->
        val inventory = inventory(database)
        assertEquals(DataCounts(0, 0, 0, 0, 0, 0), inventory.observeCounts().first().value())

        database.fillEveryTable()

        // One sheet and two tracker entries on their own, without the entries of the sheet and of the meal.
        assertEquals(filled, inventory.observeCounts().first().value())
    }

    @Test
    fun theCountsFollowAChange() = withDatabase { database ->
        database.fillEveryTable()
        val seen = mutableListOf<DataCounts>()
        val collecting = foreground().launch {
            inventory(database).observeCounts().collect { seen += it.value() }
        }
        advanceUntilIdle()

        database.execute("DELETE FROM nap")
        advanceUntilIdle()
        database.execute("DELETE FROM tracker_entry WHERE id = 'k3'")
        advanceUntilIdle()
        collecting.cancel()

        assertEquals(filled, seen.first())
        assertEquals(filled.copy(sleep = 1, checkIns = 2), seen.last())
    }

    @Test
    fun aStorageFailureIsEmittedOnceAndEndsTheFlow() = runTest {
        val inventory = inventory(FailingInventory { sqliteFailure() })

        assertEquals(listOf(Outcome.Failure(AppError.Storage)), inventory.observeCounts().toList())
        assertEquals(Outcome.Failure(AppError.Storage), inventory.export(AppLanguage.English))
    }

    @Test
    fun aFailureOtherThanSqliteIsNotCaught() = runTest {
        val inventory = inventory(FailingInventory { throw IllegalStateException("not storage") })

        assertFailsWith<IllegalStateException> { inventory.observeCounts().first() }
        assertFailsWith<IllegalStateException> { inventory.export(AppLanguage.English) }
    }

    @Test
    fun theExportIsOneZipNamedForTheLocalDayInTheLanguageAskedFor() = withDatabase { database ->
        database.fillEveryTable()
        val progress = mutableListOf<ExportProgress>()

        val file = inventory(database).export(AppLanguage.Arabic) { progress += it }.value()

        assertEquals("flaremap-2026-12-19.zip" to "application/zip", file.name to file.mimeType)
        // Stored, not compressed, so the names and the texts can be read as they are.
        val text = file.bytes().decodeToString()
        assertContains(text, "flaremap-2026-12-19.json{\"app\":\"Flaremap\"")
        for (name in listOf("people", "illnesses", "check-ins", "meals", "sleep", "treatments")) {
            assertContains(text, "flaremap-2026-12-19-$name.csv\uFEFF")
        }
        assertContains(text, "\"exported\":\"2026-12-18T22:30:00Z\"")
        assertContains(text, "الماء: كوبان")
        assertContentEquals(file.bytes(), file.bytes())
        assertEquals(progress.last().total, progress.last().done)
    }

    /** MVI-11: the screen that asked is left while the rows are read. */
    @Test
    fun anExportFinishesAfterItsCallerLeft() = runTest {
        for (failing in listOf(false, true)) {
            val lost = mutableListOf<Throwable>()
            val reader = WaitingReader(failing)
            val inventory = inventory(reader, reader, ApplicationScope(foreground()) { lost += it })
            val caller = launch { inventory.export(AppLanguage.English) }
            advanceUntilIdle()

            caller.cancelAndJoin()
            reader.gate.complete(Unit)
            advanceUntilIdle()

            assertTrue(reader.finished, "the reading was cancelled with its caller")
            // The storage failure became a result inside the work, so it is not a lost write.
            assertEquals(emptyList(), lost)
        }
    }

    @Test
    fun anExportWithoutTheTrackerDefinitionsFails() = withDatabase { database ->
        trackers.failure = AppError.Unexpected

        assertEquals(Outcome.Failure(AppError.Unexpected), inventory(database).export(AppLanguage.English))
    }

    private fun TestScope.inventory(database: AppDatabase) =
        inventory(database.dataInventoryDao(), RoomDataExportReader(database))

    private fun TestScope.inventory(failing: FailingInventory) = inventory(failing, failing)

    private fun TestScope.inventory(
        dao: DataInventoryDao,
        reader: DataExportReader,
        scope: ApplicationScope = applicationScope(),
    ) = RoomDataInventory(
        dao,
        reader,
        trackers,
        TestClock(EVENING),
        FakeTimeZoneSource(DEVICE_ZONE),
        scope,
    )
}

private class FailingInventory(private val failure: () -> Nothing) :
    DataInventoryDao,
    DataExportReader {
    override fun observeCounts(): Flow<DataCountsRow> = flow { failure() }

    override suspend fun read(onProgress: (ExportProgress) -> Unit): StoredRows = failure()
}

/** Reads nothing until [gate] opens, then no rows or a storage failure. */
private class WaitingReader(private val failing: Boolean) :
    DataInventoryDao,
    DataExportReader {
    val gate = CompletableDeferred<Unit>()
    var finished = false
        private set

    override fun observeCounts(): Flow<DataCountsRow> = emptyFlow()

    override suspend fun read(onProgress: (ExportProgress) -> Unit): StoredRows {
        gate.await()
        finished = true
        return if (failing) sqliteFailure() else StoredRows(schemaVersion = 1, tables = emptyMap())
    }
}
