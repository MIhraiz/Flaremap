package com.raddware.flaremap.core.data

import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.ApplicationScope
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.testing.TestAppDispatchers
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds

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
        val store = RoomSettingsStore(FailingSettingDao { sqliteFailure() }, applicationScope())

        assertEquals(Outcome.Failure(AppError.Storage), store.put(SettingKey.ThemeMode, "Dark"))
        assertEquals(Outcome.Failure(AppError.Storage), store.put(SettingKey.ThemeMode, null))
    }

    @Test
    fun aFailedReadEndsWithAStorageFailure() = runTest {
        val store = RoomSettingsStore(FailingSettingDao { sqliteFailure() }, applicationScope())

        assertEquals(listOf(Outcome.Failure(AppError.Storage)), store.observe(SettingKey.ThemeMode).toList())
    }

    @Test
    fun aFailureOtherThanSqliteIsNotCaught() = runTest {
        val dao = FailingSettingDao { throw IllegalStateException("not storage") }
        val store = RoomSettingsStore(dao, applicationScope())

        assertFailsWith<IllegalStateException> { store.put(SettingKey.ThemeMode, "Dark") }
        assertFailsWith<IllegalStateException> { store.observe(SettingKey.ThemeMode).first() }
    }

    @Test
    fun aWriteFinishesWhenItsCallerIsCancelled() = runTest {
        val dao = SlowSettingDao()
        val store = RoomSettingsStore(dao, applicationScope())
        val caller = foreground().launch { store.put(SettingKey.ThemeMode, "Dark") }
        runCurrent()

        caller.cancel()
        advanceUntilIdle()

        assertTrue(caller.isCancelled)
        assertEquals(listOf(SettingEntity(SettingKey.ThemeMode.storedName, "Dark")), dao.upserted)
    }

    /** A real database in a new file under the working directory's `build`, with queries on the test scheduler. */
    private fun withStore(block: suspend TestScope.(SettingsStore) -> Unit) = runTest {
        val database = appDatabaseBuilder("build/settings-store-test-${Random.nextLong()}.db")
            .setDriver(BundledSQLiteDriver())
            .setQueryCoroutineContext(TestAppDispatchers(testScheduler).io)
            .build()
        try {
            block(RoomSettingsStore(database.settingDao(), applicationScope()))
        } finally {
            database.close()
        }
    }
}

/** An application scope that ends with the test, on its scheduler (TEST-02). */
private fun TestScope.applicationScope() = ApplicationScope(foreground()) {}

/** A scope that ends with the test but whose work `advanceUntilIdle` runs, unlike `backgroundScope`'s. */
private fun TestScope.foreground() =
    CoroutineScope(SupervisorJob(backgroundScope.coroutineContext.job) + TestAppDispatchers(testScheduler).io)

/** Takes [WRITE_TIME] for each write, then keeps it. */
private class SlowSettingDao : SettingDao {
    val upserted = mutableListOf<SettingEntity>()

    override fun observe(key: String): Flow<String?> = flow { emit(null) }

    override suspend fun upsert(setting: SettingEntity) {
        delay(WRITE_TIME)
        upserted += setting
    }

    override suspend fun delete(key: String) = delay(WRITE_TIME)
}

private val WRITE_TIME = 100.milliseconds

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
