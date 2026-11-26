package com.raddware.flaremap.core.data

import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.testing.TestAppDispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class RoomSettingsStoreTest {
    @Test
    fun anUnsetKeyIsNull() = withStore { store ->
        assertEquals(Outcome.Success(null), store.observe(SettingKey.ThemeMode).first())
    }

    @Test
    fun aStoredValueIsObservedAndNullRemovesIt() = withStore { store ->
        assertEquals(Outcome.Success(Unit), store.put(SettingKey.ThemeMode, "Dark"))
        assertEquals(Outcome.Success("Dark"), store.observe(SettingKey.ThemeMode).first())

        assertEquals(Outcome.Success(Unit), store.put(SettingKey.ThemeMode, null))
        assertEquals(Outcome.Success(null), store.observe(SettingKey.ThemeMode).first())
    }

    @Test
    fun anObserverReceivesEachLaterChange() = withStore { store ->
        val seen = mutableListOf<Outcome<String?>>()
        val observer = launch { store.observe(SettingKey.ThemeMode).collect { seen += it } }
        advanceUntilIdle()

        store.put(SettingKey.ThemeMode, "Dark")
        advanceUntilIdle()
        store.put(SettingKey.ThemeMode, null)
        advanceUntilIdle()
        observer.cancel()

        val expected: List<Outcome<String?>> =
            listOf(Outcome.Success(null), Outcome.Success("Dark"), Outcome.Success(null))
        assertEquals(expected, seen)
    }

    @Test
    fun keysAreStoredApart() = withStore { store ->
        store.put(SettingKey.ThemeMode, "Dark")
        store.put(SettingKey.LoggingEnabled, "true")

        assertEquals(Outcome.Success("Dark"), store.observe(SettingKey.ThemeMode).first())
        assertEquals(Outcome.Success("true"), store.observe(SettingKey.LoggingEnabled).first())
    }

    @Test
    fun aFailedWriteIsAStorageFailure() = runTest {
        val store = RoomSettingsStore(FailingSettingDao { sqliteFailure() })

        assertEquals(Outcome.Failure(AppError.Storage), store.put(SettingKey.ThemeMode, "Dark"))
        assertEquals(Outcome.Failure(AppError.Storage), store.put(SettingKey.ThemeMode, null))
    }

    @Test
    fun aFailedReadEndsWithAStorageFailure() = runTest {
        val store = RoomSettingsStore(FailingSettingDao { sqliteFailure() })

        assertEquals(listOf(Outcome.Failure(AppError.Storage)), store.observe(SettingKey.ThemeMode).toList())
    }

    @Test
    fun aFailureOtherThanSqliteIsNotCaught() = runTest {
        val store = RoomSettingsStore(FailingSettingDao { throw IllegalStateException("not storage") })

        assertFailsWith<IllegalStateException> { store.put(SettingKey.ThemeMode, "Dark") }
        assertFailsWith<IllegalStateException> { store.observe(SettingKey.ThemeMode).first() }
    }

    /** A real database in a new file under the working directory's `build`, with queries on the test scheduler. */
    private fun withStore(block: suspend TestScope.(SettingsStore) -> Unit) = runTest {
        val database = appDatabaseBuilder("build/settings-store-test-${Random.nextLong()}.db")
            .setDriver(BundledSQLiteDriver())
            .setQueryCoroutineContext(TestAppDispatchers(testScheduler).io)
            .build()
        try {
            block(RoomSettingsStore(database.settingDao()))
        } finally {
            database.close()
        }
    }
}

/**
 * A genuine [androidx.sqlite.SQLiteException], raised by the bundled driver on invalid SQL: its constructor is
 * restricted to the library group, so a test does not create one itself.
 */
private fun sqliteFailure(): Nothing = BundledSQLiteDriver().open(":memory:").use { connection ->
    connection.prepare("SELECT FROM nothing").close()
    error("the invalid statement was accepted")
}

/** Every call fails with what [failure] throws. */
private class FailingSettingDao(private val failure: () -> Nothing) : SettingDao {
    override fun observe(key: String): Flow<String?> = flow { failure() }

    override suspend fun upsert(setting: SettingEntity) = failure()

    override suspend fun delete(key: String) = failure()
}
