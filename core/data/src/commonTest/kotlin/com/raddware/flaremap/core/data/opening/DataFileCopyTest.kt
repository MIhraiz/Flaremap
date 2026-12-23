package com.raddware.flaremap.core.data.opening

import com.raddware.flaremap.core.data.SettingEntity
import com.raddware.flaremap.core.data.inventory.DEVICE_ZONE
import com.raddware.flaremap.core.data.inventory.EVENING
import com.raddware.flaremap.core.data.inventory.ExportedFile
import com.raddware.flaremap.core.data.inventory.ZipEntry
import com.raddware.flaremap.core.data.inventory.bytes
import com.raddware.flaremap.core.data.inventory.writeZip
import com.raddware.flaremap.core.data.onboarding.StartPoint
import com.raddware.flaremap.core.data.people.applicationScope
import com.raddware.flaremap.core.data.people.execute
import com.raddware.flaremap.core.testing.FakeTimeZoneSource
import com.raddware.flaremap.core.testing.TestClock
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.io.IOException
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/**
 * "Save a copy" (ADR 0015, decision 5). The ZIP is compared with one that [writeZip] makes of the same bytes in memory,
 * which `ZipReaderTest` opens with Java's readers.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class DataFileCopyTest {
    private val now = EVENING.toLocalDateTime(TimeZone.of(DEVICE_ZONE))
    private val files = FakeDataFiles(DataFile.Database, DataFile.Wal).apply {
        pieces[DataFile.Database] = listOf(byteArrayOf(1, 2), byteArrayOf(3))
        pieces[DataFile.Wal] = listOf(byteArrayOf(4))
    }

    /** On the day it is on the device, which is a day later than in UTC here. */
    @Test
    fun theCopyIsOneZipOfTheRefusedDatabaseAndItsWal() = runTest {
        withFolder { folder ->
            leaveDataUnclosed(folder) { database ->
                repeat(100) { database.settingDao().upsert(SettingEntity("key $it", "x".repeat(1000))) }
                database.execute("PRAGMA user_version = 99")
            }
            starting(folder) { start ->
                assertIs<DataState.Refused>(start.opening.open())
                val expected = zipOf(DATABASE to folder.read(DATABASE), "$DATABASE-wal" to folder.read("$DATABASE-wal"))

                val result = copy(start.files, start.access).copy { file ->
                    assertContentEquals(expected, file.bytes())
                    file.name
                }

                assertEquals(CopyResult.Asked("flaremap-data-2026-12-19.zip", sourceFailed = false), result)
            }
        }
    }

    @Test
    fun aWalThatIsEmptyOrMissingIsLeftOut() = runTest {
        val expected = zipOf(DATABASE to byteArrayOf(1, 2, 3))
        files.pieces[DataFile.Wal] = emptyList()
        copy(files).copy { assertContentEquals(expected, it.bytes()) }

        files.there -= DataFile.Wal
        copy(files).copy { assertContentEquals(expected, it.bytes()) }
    }

    @Test
    fun aFileThatCannotBeReadAsksNothing() = runTest {
        for (file in listOf(DataFile.Database, DataFile.Wal)) {
            files.unreadable += file
            assertEquals(CopyResult.Unreadable, copy(files).copy { error("no dialog") }, file.name)
            files.unreadable.clear()
        }
        files.there -= DataFile.Database
        assertEquals(CopyResult.Unreadable, copy(files).copy { error("no dialog") })
    }

    /** S1076. */
    @Test
    fun whatADeleteLeftIsNotCopied() = runTest {
        files.there += DataFile.ResetPending

        assertEquals(CopyResult.Unreadable, copy(files).copy { error("no dialog") })
    }

    /** S1073: known before the first byte is written. Two headers of 30, names of 11 and 15, and 3 and 1 bytes. */
    @Test
    fun filesTooLargeForAZipAreRefused() {
        assertNull(DataZip.of(files, now, limit = 90))
        assertNotNull(DataZip.of(files, now, limit = 91))
    }

    @Test
    fun aFileThatChangedOrWentAfterItWasMeasuredIsTheSourcesFailure() = runTest {
        val changes = mapOf<String, () -> Unit>(
            "changed" to { files.pieces[DataFile.Wal] = listOf(byteArrayOf(5)) },
            "unreadable" to { files.unreadable += DataFile.Database },
        )
        for ((name, change) in changes) {
            val result = copy(files).copy { file ->
                change()
                assertFailsWith<IOException>(name) { file.bytes() }
                "not saved"
            }
            assertEquals(CopyResult.Asked("not saved", sourceFailed = true), result, name)
        }
    }

    /** The place is told apart from the source by who failed, also when the save writes again from the start. */
    @Test
    fun aPlaceThatCannotBeWrittenIsNotTheSourcesFailure() = runTest {
        val full = copy(files).copy { file ->
            assertFailsWith<IOException> { file.writeTo { throw IOException("full") } }
        }
        assertFalse(assertIs<CopyResult.Asked<*>>(full).sourceFailed)

        val again = copy(files).copy { file ->
            files.unreadable += DataFile.Database
            assertFailsWith<IOException> { file.bytes() }
            files.unreadable.clear()
            file.bytes().size
        }
        assertFalse(assertIs<CopyResult.Asked<*>>(again).sourceFailed)
    }

    /** S1074: from the first read to the end of the save, the dialog included, nothing opens or deletes the data. */
    @Test
    fun anAttemptAndADeleteWaitForTheSaveToEnd() = runTest {
        val access = DataAccess()
        val dialog = CompletableDeferred<Unit>()
        val copying = async { copy(files, access).copy { dialog.await() } }
        advanceUntilIdle()
        val opened = DataState.Opened(StartPoint.App)
        val opening = async { access.opening { opened } }
        val deleting = async {
            FileDataReset(PendingReset(files), access, dispatchers(), applicationScope()).startFresh { true }
        }
        advanceUntilIdle()
        assertEquals(DataState.NotTried, access.state.value)
        assertEquals(emptyList(), files.changes)

        dialog.complete(Unit)

        assertEquals(CopyResult.Asked(Unit, sourceFailed = false), copying.await())
        assertEquals(opened, opening.await())
        assertEquals(ResetResult.DataOpened, deleting.await())
        assertEquals(CopyResult.DataOpened, copy(files, access).copy { error("no dialog") })
    }

    /** MVI-11: the dialog is still open, so the lock is still held; a save that throws lets it go. */
    @Test
    fun aSaveGoesOnWhenItsCallerLeavesAndOneThatThrowsLetsTheDataGo() = runTest {
        val access = DataAccess()
        val dialog = CompletableDeferred<Unit>()
        var saved = false
        val caller = launch {
            copy(files, access).copy {
                dialog.await()
                saved = true
            }
        }
        advanceUntilIdle()
        caller.cancel()
        dialog.complete(Unit)
        advanceUntilIdle()
        assertEquals(true, saved)

        assertFailsWith<IllegalStateException> { copy(files, access).copy { error("a bug") } }
        assertEquals(DataState.Opened(StartPoint.App), access.opening { DataState.Opened(StartPoint.App) })
    }

    @Test
    fun aLargeFileIsReadInPieces() = withStart { folder, start ->
        val bytes = ByteArray(200_000) { (it % 251).toByte() }
        folder.write(DATABASE, bytes)
        val pieces = mutableListOf<ByteArray>()

        start.files.read(DataFile.Database, pieces::add)

        assertContentEquals(bytes, pieces.reduce(ByteArray::plus))
        assertEquals(true, pieces.size > 1 && pieces.all { it.size <= 65_536 })
    }

    private fun zipOf(vararg contents: Pair<String, ByteArray>): ByteArray = ExportedFile("a.zip") { write ->
        writeZip(contents.map { (name, bytes) -> ZipEntry(name) { bytes } }, now, write = write)
    }.bytes()

    private fun TestScope.copy(files: DataFiles, access: DataAccess = DataAccess()) = ZipDataFileCopy(
        DataZips(files, PendingReset(files), TestClock(EVENING), FakeTimeZoneSource(DEVICE_ZONE)),
        access,
        dispatchers(),
        applicationScope(),
    )
}
