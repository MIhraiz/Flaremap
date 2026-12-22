package com.raddware.flaremap.core.data.opening

import androidx.sqlite.SQLiteException
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/**
 * The causes from failures the bundled driver really raises, never from texts written here, so an update of
 * androidx.sqlite that changes its messages fails this test (ADR 0015, decision 2).
 */
class StorageCauseTest {
    private val driver = BundledSQLiteDriver()

    @Test
    fun aFileThatIsNotADatabaseIsDamaged() = withFolder { folder ->
        folder.write("a.db", Random.nextBytes(PAGE * 2))

        assertCause(StorageCause.Damaged, code = 26) { readFrom(folder.pathOf("a.db")) }
    }

    @Test
    fun aDatabaseWithBrokenPagesIsDamaged() = withFolder { folder ->
        fill(folder.pathOf("a.db"))
        val bytes = folder.read("a.db")
        folder.write("a.db", bytes.copyOf(PAGE) + Random.nextBytes(bytes.size - PAGE))

        assertCause(StorageCause.Damaged, code = 11) { readFrom(folder.pathOf("a.db")) }
    }

    @Test
    fun aDatabaseThatCannotGrowHasNoSpace() = withFolder { folder ->
        assertCause(StorageCause.NoSpace, code = 13) {
            fill(folder.pathOf("a.db"), before = "PRAGMA max_page_count = 5")
        }
    }

    @Test
    fun aDatabaseLockedByAnotherConnectionIsInUse() = withFolder { folder ->
        val path = folder.pathOf("a.db")
        fill(path)
        driver.open(path).use { other ->
            other.execSQL("BEGIN EXCLUSIVE")

            assertCause(StorageCause.InUse, code = 5) { readFrom(path) }
        }
    }

    /** A failed `open` has a number and no text. */
    @Test
    fun aFileThatCannotBeOpenedIsNotKnown() = withFolder { folder ->
        val failure = assertFailsWith<SQLiteException> { driver.open(folder.pathOf("missing/a.db")).close() }

        assertEquals("Error code: 14", failure.message)
        assertEquals(StorageCause.NotKnown, storageCause(failure.message))
    }

    /** 1555 is a constraint (19) with its reason in the high byte: proof that the codes are extended ones. */
    @Test
    fun theCodesAreExtendedOnes() {
        assertCause(StorageCause.NotKnown, code = 1555) {
            driver.open(":memory:").use { connection ->
                connection.execSQL("CREATE TABLE t(a PRIMARY KEY)")
                repeat(2) { connection.execSQL("INSERT INTO t VALUES (1)") }
            }
        }
    }

    /**
     * Extended codes of the named causes, SQLITE_CORRUPT_INDEX and SQLITE_BUSY_SNAPSHOT, which nothing here can raise
     * at will: only the number is written out, in the form the tests above prove.
     */
    @Test
    fun anExtendedCodeHasTheCauseOfItsPrimaryCode() {
        assertEquals(StorageCause.Damaged, storageCause("Error code: 779, message: x"))
        assertEquals(StorageCause.InUse, storageCause("Error code: 517"))
    }

    @Test
    fun aTextWithoutACodeAtItsStartIsNotKnown() {
        val tooLong = "Error code: 11111111111"
        val texts = listOf(null, "", "the database is closed", "x Error code: 11", "Error code: ", tooLong)
        for (text in texts) assertEquals(StorageCause.NotKnown, storageCause(text), text)
    }

    private fun assertCause(cause: StorageCause, code: Int, block: () -> Unit) {
        val message = assertFailsWith<SQLiteException> { block() }.message.orEmpty()

        assertEquals("Error code: $code", message.substringBefore(", message: "))
        assertEquals(cause, storageCause(message))
    }

    private fun fill(path: String, before: String = "PRAGMA user_version") = driver.open(path).use { connection ->
        connection.execSQL("CREATE TABLE t(a)")
        connection.execSQL(before)
        repeat(30) { connection.execSQL("INSERT INTO t VALUES (zeroblob(3000))") }
    }

    private fun readFrom(path: String) = driver.open(path).use { connection ->
        connection.prepare("SELECT a FROM t").use { statement -> while (statement.step()) statement.getBlob(0) }
    }
}
