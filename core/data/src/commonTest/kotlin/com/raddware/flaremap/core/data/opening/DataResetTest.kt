package com.raddware.flaremap.core.data.opening

import com.raddware.flaremap.core.common.ApplicationScope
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

        assertEquals(ResetResult.Done, reset(files).startFresh())

        val expected = listOf("create ResetPending", "delete Lock", "delete Wal", "delete SharedMemory") +
            listOf("delete Journal", "delete Database", "delete ResetPending")
        assertEquals(expected, files.changes)
        assertEquals(emptySet(), files.there)
    }

    @Test
    fun aMarkerThatCannotBeWrittenDeletesNothing() = runTest {
        val files = FakeDataFiles(DataFile.Database, DataFile.Wal)
        files.createFailure = {}
        assertEquals(ResetResult.NothingDeleted, reset(files).startFresh())
        assertEquals(setOf(DataFile.Database, DataFile.Wal), files.there)

        // It failed after the file was made: left there it would delete the data at the next start.
        files.createFailure = { files.there += it }
        assertEquals(ResetResult.NothingDeleted, reset(files).startFresh())
        assertEquals(setOf(DataFile.Database, DataFile.Wal), files.there)
    }

    /** Then the delete does go on by itself, so the answer must not be "nothing was deleted". */
    @Test
    fun aMarkerThatFailedButStaysIsADeleteThatBegan() = runTest {
        val files = FakeDataFiles(DataFile.Database)
        files.createFailure = { files.there += it }
        files.held += DataFile.ResetPending

        assertEquals(ResetResult.Unfinished, reset(files).startFresh())
        assertEquals(setOf(DataFile.ResetPending), files.there)
    }

    @Test
    fun aFileThatStaysKeepsTheMarkerAndTheNextTryFinishes() = runTest {
        for (stuck in data + DataFile.ResetPending) {
            val files = FakeDataFiles(*data.toTypedArray())
            files.held += stuck

            assertEquals(ResetResult.Unfinished, reset(files).startFresh(), stuck.name)
            assertEquals(setOf(stuck, DataFile.ResetPending), files.there, stuck.name)

            files.held.clear()
            files.createFailure = {}
            assertEquals(ResetResult.Done, reset(files).startFresh(), stuck.name)
            assertEquals(emptySet(), files.there, stuck.name)
        }
    }

    @Test
    fun roomsLockFileMayStay() = runTest {
        val files = FakeDataFiles(DataFile.Database, DataFile.Lock)
        files.held += DataFile.Lock

        assertEquals(ResetResult.Done, reset(files).startFresh())
        assertEquals(setOf(DataFile.Lock), files.there)
    }

    @Test
    fun aDamagedFileIsReplacedByANewEmptyDatabaseInTheSameProcess() = runTest {
        withFolder { folder ->
            leaveDamaged(folder)
            starting(folder) { start ->
                assertIs<DataState.Refused>(start.opening.open())

                assertEquals(ResetResult.Done, reset(start.files, start.access).startFresh())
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
                assertEquals(DataState.Refused(StorageCause.NotKnown, detail = null), opening.open(), stuck.name)
            }
            assertEquals(setOf(stuck, DataFile.ResetPending), files.there)
        }
    }

    @Test
    fun openDataIsNotDeleted() = runTest {
        withFolder { folder ->
            leaveData(folder)
            starting(folder) { start ->
                start.opening.open()

                assertEquals(ResetResult.DataOpened, reset(start.files, start.access).startFresh())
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
        val deleting = async { reset(files, access).startFresh() }
        advanceUntilIdle()
        assertEquals(emptyList(), files.changes)

        attempt.complete(nobody)

        assertEquals(nobody, opening.await())
        assertEquals(ResetResult.DataOpened, deleting.await())
        assertEquals(emptyList(), files.changes)
    }

    /** MVI-11. */
    @Test
    fun aDeleteGoesOnWhenItsCallerLeaves() = runTest {
        val files = FakeDataFiles(DataFile.Database)
        val access = DataAccess()
        val before = CompletableDeferred<Unit>()
        val holding = launch { access.whileClosed(Unit) { before.await() } }
        runCurrent()
        val caller = launch { reset(files, access).startFresh() }
        runCurrent()

        caller.cancel()
        before.complete(Unit)
        advanceUntilIdle()

        holding.join()
        assertEquals(emptySet(), files.there)
    }

    private fun TestScope.reset(
        files: DataFiles,
        access: DataAccess = DataAccess(),
        scope: ApplicationScope = applicationScope(),
    ) = FileDataReset(PendingReset(files), access, dispatchers(), scope)

    private suspend fun TestScope.leaveDamaged(folder: TestFolder) {
        leaveData(folder) { database ->
            repeat(100) { database.settingDao().upsert(SettingEntity("key $it", "x".repeat(1000))) }
        }
        folder.write(DATABASE, DAMAGES.getValue("cut short")(folder.read(DATABASE)))
    }
}
