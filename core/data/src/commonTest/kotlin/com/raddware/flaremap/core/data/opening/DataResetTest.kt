package com.raddware.flaremap.core.data.opening

import com.raddware.flaremap.core.data.SettingEntity
import com.raddware.flaremap.core.data.onboarding.OnboardingStep
import com.raddware.flaremap.core.data.onboarding.StartPoint
import com.raddware.flaremap.core.data.people.applicationScope
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** "Start fresh" (ADR 0015, decision 4): its order and half-done ends with fake files, the whole with real ones. */
@OptIn(ExperimentalCoroutinesApi::class)
class DataResetTest {
    private val nobody = DataState.Opened(StartPoint.Onboarding(OnboardingStep.Name, nobody = true))
    private val data = listOf(DataFile.Wal, DataFile.SharedMemory, DataFile.Journal, DataFile.Database)

    @Test
    fun theMarkerIsWrittenFirstAndRemovedLastAndTheDatabaseGoesAfterItsWal() = runTest {
        val files = FakeDataFiles(DataFile.Database, DataFile.Wal, DataFile.Lock)

        assertEquals(ResetResult.Done, reset(files).startFresh(always))

        val expected = listOf("create ResetPending", "delete Lock", "delete Wal", "delete SharedMemory") +
            listOf("delete Journal", "delete Database", "delete ResetPending")
        assertEquals(expected, files.changes)
        assertEquals(emptySet(), files.there)
    }

    @Test
    fun aMarkerThatCannotBeWrittenDeletesNothing() = runTest {
        val files = FakeDataFiles(DataFile.Database, DataFile.Wal)
        files.createFailure = {}
        assertEquals(ResetResult.NothingDeleted, reset(files).startFresh(always))
        assertEquals(setOf(DataFile.Database, DataFile.Wal), files.there)

        // It failed after the file was made: left there it would delete the data at the next start.
        files.createFailure = { files.there += it }
        assertEquals(ResetResult.NothingDeleted, reset(files).startFresh(always))
        assertEquals(setOf(DataFile.Database, DataFile.Wal), files.there)
    }

    /** Then the delete does go on by itself, so the answer must not be "nothing was deleted". */
    @Test
    fun aMarkerThatFailedButStaysIsADeleteThatBegan() = runTest {
        val files = FakeDataFiles(DataFile.Database)
        files.createFailure = { files.there += it }
        files.held += DataFile.ResetPending

        assertEquals(ResetResult.Unfinished, reset(files).startFresh(always))
        assertEquals(setOf(DataFile.ResetPending), files.there)
    }

    @Test
    fun aFileThatStaysKeepsTheMarkerAndTheNextTryFinishes() = runTest {
        for (stuck in data + DataFile.ResetPending) {
            val files = FakeDataFiles(*data.toTypedArray())
            files.held += stuck

            assertEquals(ResetResult.Unfinished, reset(files).startFresh(always), stuck.name)
            assertEquals(setOf(stuck, DataFile.ResetPending), files.there, stuck.name)

            files.held.clear()
            files.createFailure = {}
            assertEquals(ResetResult.Done, reset(files).startFresh(always), stuck.name)
            assertEquals(emptySet(), files.there, stuck.name)
        }
    }

    @Test
    fun roomsLockFileMayStay() = runTest {
        val files = FakeDataFiles(DataFile.Database, DataFile.Lock)
        files.held += DataFile.Lock

        assertEquals(ResetResult.Done, reset(files).startFresh(always))
        assertEquals(setOf(DataFile.Lock), files.there)
    }

    @Test
    fun aDamagedFileIsReplacedByANewEmptyDatabaseInTheSameProcess() = runTest {
        withFolder { folder ->
            leaveDamaged(folder)
            starting(folder) { start ->
                assertIs<DataState.Refused>(start.opening.open())

                assertEquals(ResetResult.Done, reset(start.files, start.access).startFresh(always))
                assertEquals(emptyList(), folder.names)

                assertEquals(nobody, start.opening.open())
                assertEquals(emptyList(), start.database.onboardingDao().people())
                assertEquals(0, start.gate.refusedOpens.value)
            }
        }
    }

    /** The files are whole and would open, but the user asked for their deletion before the app was ended. */
    @Test
    fun aMarkerLeftBehindIsFinishedBeforeAnythingIsRead() = runTest {
        withFolder { folder ->
            leaveData(folder)
            folder.write("reset-pending", ByteArray(0))
            starting(folder) { start ->
                assertEquals(nobody, start.opening.open())
                assertTrue("reset-pending" !in folder.names)
            }
        }
    }

    @Test
    fun whatIsLeftOfADeleteIsNeverOpened() = runTest {
        for (stuck in data + DataFile.ResetPending) {
            val files = FakeDataFiles(DataFile.ResetPending, *data.toTypedArray())
            files.held += stuck
            val never = StartDatabase { error("never opened") }
            val opening =
                RoomDataOpening(files, dispatchers(), DataAccess(), PendingReset(files), never, LoadedLibraries)

            repeat(2) {
                assertEquals(DataState.Refused(StorageCause.ResetPending, detail = null), opening.open(), stuck.name)
            }
            assertEquals(setOf(stuck, DataFile.ResetPending), files.there)
        }
    }

    /** S1193: only the marker tells, so every attempt says so while it is there, and none once the delete finished. */
    @Test
    fun aDeleteThatDidNotFinishIsToldUntilItHas() = runTest {
        withFolder { folder ->
            leaveDamaged(folder)
            starting(folder) { start ->
                var isHeld = true
                val files = object : DataFiles by start.files {
                    override fun delete(file: DataFile) {
                        if (isHeld && file == DataFile.Database) throw IOException("held")
                        start.files.delete(file)
                    }
                }
                val database = RoomStartDatabase(files, start.dispatchers)
                val marker = PendingReset(files)
                val opening =
                    RoomDataOpening(files, start.dispatchers, start.access, marker, database, LoadedLibraries)
                assertEquals(StorageCause.Damaged, assertIs<DataState.Refused>(opening.open()).cause)

                assertEquals(ResetResult.Unfinished, reset(files, start.access).startFresh(always))
                repeat(2) {
                    assertEquals(DataState.Refused(StorageCause.ResetPending, detail = null), opening.open())
                }
                assertTrue("reset-pending" in folder.names)

                isHeld = false
                assertEquals(nobody, opening.open())
                assertTrue("reset-pending" !in folder.names)
            }
        }
    }

    @Test
    fun openDataIsNotDeleted() = runTest {
        withFolder { folder ->
            leaveData(folder)
            starting(folder) { start ->
                start.opening.open()

                assertEquals(ResetResult.DataOpened, reset(start.files, start.access).startFresh(always))
                assertEquals(1, start.database.onboardingDao().people().size)
                assertTrue("reset-pending" !in folder.names)
            }
        }
    }

    /** Asked for at once, whichever is first: the delete never meets an attempt, nor an attempt the delete. */
    @Test
    fun aDeleteAndAnAttemptAtTheSameTimeRunOneAfterTheOther() = runTest {
        val files = FakeDataFiles(DataFile.Database)
        val access = DataAccess()
        val attempt = CompletableDeferred<DataState>()
        val opening = async { access.opening { attempt.await() } }
        runCurrent()
        val deleting = async { resetOver(files, access).startFresh(always) }
        advanceUntilIdle()
        assertEquals(emptyList(), files.changes)

        attempt.complete(nobody)

        assertEquals(nobody, opening.await())
        assertEquals(ResetResult.DataOpened, deleting.await())
        assertEquals(emptyList(), files.changes)
    }

    /**
     * The cause a delete was confirmed for may be another one by the time it has its turn: the attempt it waited for
     * decides, and data it may not be made for is left as it is, with no marker that would delete it later.
     */
    @Test
    fun aDeleteLooksAtTheCauseOnceTheAttemptItWaitedForHasEnded() = runTest {
        val mayDelete = { cause: StorageCause -> cause == StorageCause.NotKnown }
        for (cause in StorageCause.entries) {
            val files = FakeDataFiles(DataFile.Database, DataFile.Wal)
            val access = DataAccess()
            val reset = reset(files, access, StorageCause.NotKnown)
            val attempt = CompletableDeferred<DataState>()
            val opening = async { access.opening { attempt.await() } }
            runCurrent()
            val deleting = async { reset.startFresh(mayDelete) }
            advanceUntilIdle()

            attempt.complete(DataState.Refused(cause, detail = null))
            opening.await()

            val isDeleted = cause == StorageCause.NotKnown
            assertEquals(if (isDeleted) ResetResult.Done else ResetResult.NotOffered, deleting.await(), "$cause")
            assertEquals(if (isDeleted) emptySet() else setOf(DataFile.Database, DataFile.Wal), files.there, "$cause")
            assertEquals(isDeleted, files.changes.isNotEmpty(), "$cause")
        }
    }

    /** Nobody has seen why it is refused, so nobody can have confirmed a delete for it. */
    @Test
    fun dataThatWasNeverTriedIsNotDeleted() = runTest {
        val files = FakeDataFiles(DataFile.Database)

        assertEquals(ResetResult.NotOffered, resetOver(files, DataAccess()).startFresh(always))
        assertEquals(emptyList(), files.changes)
    }

    /** MVI-11. */
    @Test
    fun aDeleteGoesOnWhenItsCallerLeaves() = runTest {
        val files = FakeDataFiles(DataFile.Database)
        val access = DataAccess()
        val reset = reset(files, access)
        val before = CompletableDeferred<Unit>()
        val holding = launch { access.whileClosed(Unit) { before.await() } }
        runCurrent()
        val caller = launch { reset.startFresh(always) }
        runCurrent()

        caller.cancel()
        before.complete(Unit)
        advanceUntilIdle()

        holding.join()
        assertEquals(emptySet(), files.there)
    }

    /** [cause] is why the data is refused: a delete needs data that was tried. Open data stays open. */
    private suspend fun TestScope.reset(
        files: DataFiles,
        access: DataAccess = DataAccess(),
        cause: StorageCause = StorageCause.Damaged,
    ): DataReset {
        access.opening { DataState.Refused(cause, detail = null) }
        return resetOver(files, access)
    }

    private fun TestScope.resetOver(files: DataFiles, access: DataAccess) =
        FileDataReset(PendingReset(files), access, dispatchers(), applicationScope())

    private val always: (StorageCause) -> Boolean = { true }

    private suspend fun TestScope.leaveDamaged(folder: TestFolder) {
        leaveData(folder) { database ->
            repeat(100) { database.settingDao().upsert(SettingEntity("key $it", "x".repeat(1000))) }
        }
        folder.write(DATABASE, DAMAGES.getValue("cut short")(folder.read(DATABASE)))
    }
}
