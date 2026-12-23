package com.raddware.flaremap.core.data.opening

import androidx.room3.RoomDatabase
import androidx.sqlite.SQLiteException
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.APP_DATABASE_VERSION
import com.raddware.flaremap.core.data.AppDatabase
import com.raddware.flaremap.core.data.SettingEntity
import com.raddware.flaremap.core.data.SettingKey
import com.raddware.flaremap.core.data.appDatabaseBuilder
import com.raddware.flaremap.core.data.onboarding.OnboardingStep
import com.raddware.flaremap.core.data.onboarding.StartPoint
import com.raddware.flaremap.core.data.onboarding.settings
import com.raddware.flaremap.core.data.people.execute
import com.raddware.flaremap.core.data.people.value
import com.raddware.flaremap.core.testing.FakeDataOpening
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertSame
import kotlin.test.assertTrue

/** The one step that opens the data (ADR 0015, decision 1), on real files. */
class DataOpeningTest {
    private val nobody = DataState.Opened(StartPoint.Onboarding(OnboardingStep.Name, nobody = true))

    @Test
    fun aFirstInstallOpensWithNobodyAndLetsTheAppsDatabaseIn() = withStart { _, start ->
        assertEquals(DataState.NotTried, start.opening.state.value)

        assertEquals(nobody, start.opening.open())

        assertEquals(nobody, start.opening.state.value)
        assertEquals(emptyList(), start.database.onboardingDao().people())
        assertEquals(0, start.gate.refusedOpens.value)
    }

    @Test
    fun theStartIsReadWithTheData() = runTest {
        withFolder { folder ->
            leaveData(folder)
            starting(folder) { assertEquals(DataState.Opened(StartPoint.App), it.opening.open()) }
        }
        withFolder { folder ->
            leaveData(folder) { it.settingDao().upsert(SettingEntity("onboarding_step", "metrics")) }
            val start = StartPoint.Onboarding(OnboardingStep.Metrics, nobody = false)
            starting(folder) { assertEquals(DataState.Opened(start), it.opening.open()) }
        }
    }

    @Test
    fun openDataStaysOpen() = withStart { _, start ->
        val first = start.opening.open()
        start.database.execute("PRAGMA user_version = 99")

        assertSame(first, start.opening.open())
    }

    @Test
    fun aDamagedFileIsRefusedAndNothingHoldsItOrReadsIt() = runTest {
        for ((name, damage) in DAMAGES) {
            withFolder { folder ->
                leaveData(folder) { database ->
                    repeat(100) { database.settingDao().upsert(SettingEntity("key $it", "x".repeat(1000))) }
                }
                folder.write(DATABASE, damage(folder.read(DATABASE)))
                starting(folder) { start ->
                    val refused = assertIs<DataState.Refused>(start.opening.open(), name)

                    assertEquals(StorageCause.Damaged, refused.cause, name)
                    assertTrue(refused.detail?.type.orEmpty().endsWith("SQLiteException"), name)
                    assertEquals(refused, start.opening.state.value, name)
                    val theme = settings(start.database).observe(SettingKey.ThemeMode).first()
                    assertEquals(Outcome.Failure(AppError.Storage), theme, name)

                    folder.deleteFiles()

                    assertEquals(nobody, start.opening.open(), name)
                    assertEquals(emptyList(), start.database.onboardingDao().people(), name)
                }
            }
        }
    }

    /** The version is in the `-wal` only, and Room never comes near: it would leave its lock file. */
    @Test
    fun aFileFromANewerVersionIsRefusedAndNotChanged() = runTest {
        for (leave in listOf(::leaveNewer, ::leaveNewerUnclosed)) {
            withFolder { folder ->
                leave(this, folder)
                val before = folder.names.associateWith(folder::read)
                starting(folder) { start ->
                    val expected = DataState.Refused(StorageCause.NewerVersion, detail = null)

                    assertEquals(expected, start.opening.open())
                }
                for ((file, bytes) in before) assertContentEquals(bytes, folder.read(file), file)
                assertTrue("$DATABASE.lck" !in folder.names)
            }
        }
    }

    @Test
    fun dataThatAnEndedAppLeftOpensWithItsLastWrites() = runTest {
        withFolder { folder ->
            leaveDataUnclosed(folder) { it.settingDao().upsert(SettingEntity("theme_mode", "Dark")) }
            starting(folder) { start ->
                assertEquals(DataState.Opened(StartPoint.App), start.opening.open())

                assertEquals("Dark", settings(start.database).observe(SettingKey.ThemeMode).first().value())
            }
        }
    }

    /** What a developer's device holds after a table changed: Room compares this hash and throws its own exception. */
    @Test
    fun aChangedTableUnderTheSameVersionIsNotKnownAndDoesNotThrow() = runTest {
        withFolder { folder ->
            leaveData(folder) { it.execute("UPDATE room_master_table SET identity_hash = 'another'") }
            starting(folder) { start -> assertRoomsOwnRefusal(start.opening.open()) }
        }
    }

    /** A folder that cannot be made, because a file has its name: Room cannot take its lock file. */
    @Test
    fun aFolderThatCannotBeUsedIsNotKnownAndDoesNotThrow() = runTest {
        withFolder { folder ->
            folder.write("data", ByteArray(1))
            val start = OpeningFixture(folder.pathOf("data"), dispatchers())

            assertRoomsOwnRefusal(start.opening.open())
        }
    }

    @Test
    fun theGateIsShutUntilTheDataIsOpenAndCountsWhoCameTooEarly() = withStart { folder, start ->
        assertFailsWith<SQLiteException> { start.database.settingDao().observe("theme_mode").first() }
        assertEquals(1, start.gate.refusedOpens.value)
        assertTrue(DATABASE !in folder.names)

        start.opening.open()

        assertEquals(null, start.database.settingDao().observe("theme_mode").first())
        assertEquals(1, start.gate.refusedOpens.value)
    }

    /** A failed attempt does not let a reader in, and one that waits comes in by itself once the data is open. */
    @Test
    fun whoReadsWhenOpenIsNotCalledBefore() = runTest {
        val late = FakeDataOpening(DataState.NotTried)
        var calls = 0
        val read = async {
            late.whenOpen {
                calls++
                flowOf("read")
            }.toList()
        }
        for (state in listOf(DataState.NotTried, DataState.Refused(StorageCause.InUse, detail = null))) {
            late.arrive(state)
            runCurrent()
            assertEquals(0, calls)
        }

        late.arrive(DataState.Opened(StartPoint.App))

        assertEquals(listOf("read"), read.await())
        assertEquals(1, calls)
    }

    @Test
    fun attemptsAtTheSameTimeRunOneAfterTheOther() = withStart { _, start ->
        val attempts = List(3) { async { start.opening.open() } }.map { it.await() }

        attempts.forEach { assertSame(attempts.first(), it) }
    }

    /**
     * A cancellation is an `IllegalStateException`, which Room's refusals are too; it must not read as one. Two places
     * see to it, the opening's own catch and `withContext` around it, so this passes without the first.
     */
    @Test
    fun anAttemptCancelledWhileRoomOpensIsNoRefusalAndLeavesNothingOpen() = withStart { folder, start ->
        leaveDataUnclosed(folder)
        var attempt: Job? = null
        val opening = start.opening {
            attempt?.cancel()
            RoomStartDatabase(start.files, start.dispatchers).make()
        }
        attempt = launch { opening.open() }
        attempt.join()

        assertTrue(attempt.isCancelled)
        assertEquals(DataState.NotTried, start.opening.state.value)
        folder.deleteFiles()
        assertEquals(nobody, start.opening.open())
    }

    /** The data may be whole, so this is not read as a file that cannot be opened, and the files are not touched. */
    @Test
    fun aLibraryThatDoesNotLoadIsRefusedAsThatBeforeTheFileIsTouched() = withStart { folder, start ->
        leaveDataUnclosed(folder)
        val before = folder.names
        val said = FailureDetail("java.lang.UnsatisfiedLinkError", "no sqliteJni in java.library.path")
        val opening = start.opening(
            libraries = object : NativeLibraryLoad {
                override suspend fun failureOf(use: () -> Unit): FailureDetail = said
            },
        )

        assertEquals(DataState.Refused(StorageCause.LibraryNotLoaded, said), opening.open())

        assertEquals(before, folder.names)
        assertEquals(DataState.Opened(StartPoint.App), start.opening.open())
    }

    /** A programming error: it reaches the caller, and nothing holds the files. */
    @Test
    fun anAttemptThatThrowsLeavesNothingOpen() = withStart { folder, start ->
        leaveDataUnclosed(folder)
        val opening = start.opening { throw IllegalArgumentException("not a refusal") }

        assertFailsWith<IllegalArgumentException> { opening.open() }

        assertEquals(DataState.NotTried, start.opening.state.value)
        folder.deleteFiles()
        assertEquals(nobody, start.opening.open())
    }

    /**
     * What Room asks for on a phone that is low on memory, when the data came from another one. SQLite leaves WAL only
     * for a sole connection, so the attempt's own read-only one is in the way the first time.
     */
    @Test
    fun healthyDataWhoseJournalModeChangesOpensAtTheSecondTry() = withStart { folder, start ->
        leaveDataUnclosed(folder)
        var tries = 0
        val opening = start.opening {
            tries++
            withoutWal(folder)
        }

        assertEquals(DataState.Opened(StartPoint.App), opening.open())

        assertEquals(2, tries)
        assertTrue("$DATABASE-wal" !in folder.names)
        folder.deleteFiles()
    }

    @Test
    fun dataThatAnotherProgramHoldsIsRefusedAfterTheSecondTry() = withStart { folder, start ->
        leaveDataUnclosed(folder)
        var tries = 0
        val opening = start.opening {
            tries++
            withoutWal(folder)
        }
        val other = BundledSQLiteDriver().open(folder.pathOf(DATABASE))
        other.use { connection ->
            connection.prepare("SELECT * FROM setting").use { it.step() }

            assertEquals(StorageCause.InUse, assertIs<DataState.Refused>(opening.open()).cause)
        }

        assertEquals(2, tries)
        folder.deleteFiles()
    }

    /** The number stands twice in `AppDatabase.kt`; this is the one that Room writes. */
    @Test
    fun theVersionTheProbeComparesWithIsTheOneRoomWrites() = withStart { folder, _ ->
        leaveData(folder)

        val written = BundledSQLiteDriver().open(folder.pathOf(DATABASE)).use { connection ->
            connection.prepare("PRAGMA user_version").use { statement ->
                statement.step()
                statement.getLong(0)
            }
        }
        assertEquals(APP_DATABASE_VERSION.toLong(), written)
    }

    private fun TestScope.withoutWal(folder: TestFolder): AppDatabase = appDatabaseBuilder(folder.pathOf(DATABASE))
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(dispatchers().io)
        .setJournalMode(RoomDatabase.JournalMode.TRUNCATE)
        .build()

    private fun assertRoomsOwnRefusal(state: DataState) {
        val refused = assertIs<DataState.Refused>(state)
        assertEquals(StorageCause.NotKnown, refused.cause)
        assertTrue(refused.detail?.type.orEmpty().endsWith("IllegalStateException"))
        assertTrue(refused.detail?.message.orEmpty().isNotEmpty())
        // The message may name the file, so it is in no text made of the state (SEC-01).
        assertTrue(refused.detail?.message.orEmpty() !in refused.toString())
    }

    private suspend fun leaveNewer(scope: TestScope, folder: TestFolder) {
        scope.leaveData(folder) { it.execute("PRAGMA user_version = 99") }
        folder.delete("$DATABASE.lck")
    }

    private suspend fun leaveNewerUnclosed(scope: TestScope, folder: TestFolder) =
        scope.leaveDataUnclosed(folder) { it.execute("PRAGMA user_version = 99") }
}
