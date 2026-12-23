package com.raddware.flaremap.core.data.opening

import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import com.raddware.flaremap.core.data.SettingEntity
import com.raddware.flaremap.core.data.inventory.crc32
import com.raddware.flaremap.core.data.people.execute
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val WAL = "$DATABASE-wal"
private const val OTHER_TABLES = "UPDATE room_master_table SET identity_hash = 'another'"

/** The database's own header: what names the file as SQLite's. */
private const val DATABASE_HEADER = 100

/** What stands in a `-wal` before its first entry, and in each entry before the page it holds. */
private const val WAL_HEADER = 32
private const val ENTRY_HEADER = 24
private const val ENTRY = ENTRY_HEADER + PAGE

/**
 * What "Save a copy" still finds after Room refused the files (ADR 0015, "What a refusal does to the files"): the app
 * was ended, so the last writes are only in the `-wal`, and SQLite handles both files when the refused open closes.
 */
class RefusedFilesTest {
    @Test
    fun aRefusalKeepsTheLastWritesOfAWholeWal() = runTest {
        val refused = listOf<Pair<String, suspend (TestFolder) -> Unit>>(
            "header" to { folder ->
                leaveLastWrites(folder)
                folder.damage(DATABASE) { Random.nextBytes(DATABASE_HEADER) + it.copyOfRange(DATABASE_HEADER, it.size) }
            },
            "pages the start reads" to { folder ->
                leaveLastWrites(folder)
                folder.damage(DATABASE, DAMAGES.getValue("a few pages overwritten"))
            },
            "cut short" to { folder ->
                leaveLastWrites(folder)
                folder.damage(DATABASE, DAMAGES.getValue("cut short"))
            },
            "other tables" to { folder -> leaveLastWrites(folder, before = OTHER_TABLES) },
            "other tables, in the wal" to { folder -> leaveLastWrites(folder, last = OTHER_TABLES) },
        )
        for ((name, leave) in refused) {
            withFolder { folder ->
                leave(folder)
                val before = folder.pages()

                starting(folder) { start -> assertTrue(start.opening.open() is DataState.Refused, name) }

                assertEquals(before, folder.pages(), name)
            }
        }
    }

    /**
     * SQLite takes a `-wal` up to its first damaged entry and then deletes it, so whole entries after that are gone
     * before the copy can read them. Known and open: S1110.
     */
    @Test
    fun aRefusalDropsWhatFollowsDamageInTheWal() = runTest {
        val damages = mapOf<String, (ByteArray) -> ByteArray>(
            "its header" to { Random.nextBytes(WAL_HEADER) + it.copyOfRange(WAL_HEADER, it.size) },
            "an entry" to { bytes ->
                val entry = WAL_HEADER + ENTRY
                bytes.copyOf(entry) + Random.nextBytes(ENTRY) + bytes.copyOfRange(entry + ENTRY, bytes.size)
            },
        )
        for ((name, damage) in damages) {
            withFolder { folder ->
                leaveLastWrites(folder, before = OTHER_TABLES)
                folder.damage(WAL, damage)
                val lastWrite = crc32(folder.read(WAL).let { it.copyOfRange(it.size - PAGE, it.size) })

                starting(folder) { start -> assertTrue(start.opening.open() is DataState.Refused, name) }

                assertTrue(WAL !in folder.names, name)
                assertTrue(lastWrite !in folder.pages().values, name)
            }
        }
    }

    /**
     * What an ended app left: [before] and a hundred settings are in the database, and five changes to them and [last]
     * only in the `-wal`. They go past Room, which refuses the database after [before].
     */
    private suspend fun TestScope.leaveLastWrites(folder: TestFolder, before: String? = null, last: String? = null) {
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

    private fun TestFolder.damage(name: String, damage: (ByteArray) -> ByteArray) = write(name, damage(read(name)))

    /** The checksum of every page by its number: of the newest one in the `-wal`, or else of the database's. */
    private fun TestFolder.pages(): Map<Int, Long> {
        val database = read(DATABASE)
        val pages = (0 until database.size / PAGE).associateTo(mutableMapOf<Int, Long>()) { index ->
            index + 1 to crc32(database.copyOfRange(index * PAGE, (index + 1) * PAGE))
        }
        val wal = if (WAL in names) read(WAL) else ByteArray(0)
        for (entry in WAL_HEADER..wal.size - ENTRY step ENTRY) {
            pages[wal.number(entry)] = crc32(wal.copyOfRange(entry + ENTRY_HEADER, entry + ENTRY))
        }
        return pages
    }

    /** The four bytes at [at], the highest first. */
    private fun ByteArray.number(at: Int): Int = copyOfRange(at, at + Int.SIZE_BYTES)
        .fold(0) { number, byte -> (number shl Byte.SIZE_BITS) or byte.toUByte().toInt() }
}
