package com.raddware.flaremap.core.data.opening

import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import com.raddware.flaremap.core.data.SettingEntity
import com.raddware.flaremap.core.data.people.execute
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals

private const val WAL = "$DATABASE-wal"
private const val OTHER_TABLES = "UPDATE room_master_table SET identity_hash = 'another'"
private const val NEWER = "PRAGMA user_version = 99"

/** The database's own header: what names the file as SQLite's. */
private const val DATABASE_HEADER = 100

/** What stands in a `-wal` before its first entry, and the size of an entry: a header and a page. */
private const val WAL_HEADER = 32
private const val ENTRY = 24 + PAGE

private typealias Damage = (ByteArray) -> ByteArray

/**
 * What "Save a copy" finds after an attempt (ADR 0015, the amendment of 2026-12-23): the app was ended, so the last
 * writes are only in the `-wal`, and the attempt leaves both files byte for byte, whatever is wrong with them.
 */
class RefusedFilesTest {
    private val whole: Damage = { it }

    private val headerGone: Damage = { Random.nextBytes(DATABASE_HEADER) + it.copyOfRange(DATABASE_HEADER, it.size) }
    private val firstPageGone: Damage = { Random.nextBytes(PAGE) + it.copyOfRange(PAGE, it.size) }
    private val startPagesGone: Damage = DAMAGES.getValue("a few pages overwritten")
    private val cutShort: Damage = DAMAGES.getValue("cut short")

    private val walHeaderGone: Damage = { Random.nextBytes(WAL_HEADER) + it.copyOfRange(WAL_HEADER, it.size) }
    private val walEntryGone: Damage = { bytes ->
        val entry = WAL_HEADER + ENTRY
        bytes.copyOf(entry) + Random.nextBytes(ENTRY) + bytes.copyOfRange(entry + ENTRY, bytes.size)
    }
    private val walCutShort: Damage = { it.copyOf(WAL_HEADER + ENTRY + ENTRY / 2) }

    @Test
    fun damagedDataIsRefusedAndKeepsEveryByte() = runTest {
        for (database in listOf(headerGone, firstPageGone, startPagesGone, cutShort)) {
            assertKept(StorageCause.Damaged, database = database)
        }
        for (wal in listOf(walHeaderGone, walEntryGone)) {
            assertKept(StorageCause.Damaged, database = headerGone, wal = wal)
            assertKept(StorageCause.Damaged, database = startPagesGone, wal = wal)
        }
        assertKept(StorageCause.Damaged, database = cutShort, wal = walEntryGone)
    }

    @Test
    fun dataWithOtherTablesOrANewerVersionIsRefusedAndKeepsEveryByte() = runTest {
        assertKept(StorageCause.NotKnown, before = OTHER_TABLES)
        assertKept(StorageCause.NotKnown, last = OTHER_TABLES)
        assertKept(StorageCause.NotKnown, before = OTHER_TABLES, wal = walHeaderGone)
        assertKept(StorageCause.NotKnown, before = OTHER_TABLES, wal = walEntryGone)
        assertKept(StorageCause.NewerVersion, before = NEWER)
    }

    /**
     * SQLite's own way with a damaged `-wal`: the data opens without the writes from the damage on, and nothing says
     * so. The attempt changes no byte of it, but the app's database, which opens next, deletes that `-wal` in time.
     */
    @Test
    fun healthyDataOpensAlsoWithADamagedWalAndKeepsEveryByte() = runTest {
        for (wal in listOf(whole, walHeaderGone, walEntryGone, walCutShort)) assertKept(refusal = null, wal = wal)
    }

    /**
     * Compares the files after the attempt, when nothing holds them any more, with those before. [before] and [last]
     * are as in [leaveLastWrites]; [refusal] is `null` for data that opens.
     */
    private suspend fun TestScope.assertKept(
        refusal: StorageCause?,
        database: Damage = whole,
        wal: Damage = whole,
        before: String? = null,
        last: String? = null,
    ) = withFolder { folder ->
        leaveLastWrites(folder, before, last)
        folder.write(DATABASE, database(folder.read(DATABASE)))
        folder.write(WAL, wal(folder.read(WAL)))
        val files = listOf(DATABASE, WAL).associateWith(folder::read)

        starting(folder) { start -> assertEquals(refusal, (start.opening.open() as? DataState.Refused)?.cause) }

        for ((name, bytes) in files) assertContentEquals(bytes, folder.read(name), name)
        folder.deleteFiles()
    }

    /**
     * What an ended app left: [before] and a hundred settings are in the database, and five changes to them and [last]
     * only in the `-wal`. They go past Room, which refuses the database after [before].
     */
    private suspend fun TestScope.leaveLastWrites(folder: TestFolder, before: String?, last: String?) {
        withFolder { running ->
            leaveData(running) { database ->
                repeat(100) { database.settingDao().upsert(SettingEntity("key $it", "x".repeat(1000))) }
                before?.let { database.execute(it) }
            }
            BundledSQLiteDriver().open(running.pathOf(DATABASE)).use { connection ->
                repeat(5) { connection.execSQL("UPDATE setting SET value = 'last' WHERE `key` = 'key $it'") }
                last?.let(connection::execSQL)
                for (name in listOf(DATABASE, WAL)) folder.write(name, running.read(name))
            }
        }
    }
}
