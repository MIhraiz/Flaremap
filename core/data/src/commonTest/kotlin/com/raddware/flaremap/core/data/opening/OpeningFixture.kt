package com.raddware.flaremap.core.data.opening

import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.raddware.flaremap.core.common.AppDirectories
import com.raddware.flaremap.core.common.AppDispatchers
import com.raddware.flaremap.core.data.AppDatabase
import com.raddware.flaremap.core.data.appDatabase
import com.raddware.flaremap.core.data.onboarding.people
import com.raddware.flaremap.core.data.people.ALEX
import com.raddware.flaremap.core.data.people.value
import com.raddware.flaremap.core.testing.TestAppDispatchers
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

internal const val DATABASE: String = "flaremap.db"

/** One start of the app over the files of a folder: the opening, and the app's own database behind its gate. */
internal class OpeningFixture(dataPath: String, val dispatchers: AppDispatchers) {
    val files: DataFiles = SystemDataFiles(
        object : AppDirectories {
            override val data: String = dataPath
            override val logs: String = dataPath
        },
    )
    val access = DataAccess()
    val opening = opening()
    val gate = GatedDriver(BundledSQLiteDriver(), opening.state)
    val database = appDatabase(files.pathOf(DataFile.Database), dispatchers, gate)

    /** Another opening of the same files under the same lock. */
    fun opening(libraries: NativeLibraryLoad = LoadedLibraries, startDatabase: StartDatabase = room()) =
        RoomDataOpening(files, dispatchers, access, PendingReset(files), startDatabase, libraries)

    private fun room() = RoomStartDatabase(files, dispatchers)
}

/** The tests run where the libraries load. */
internal object LoadedLibraries : NativeLibraryLoad {
    override suspend fun failureOf(use: () -> Unit): FailureDetail? {
        use()
        return null
    }
}

internal fun TestScope.dispatchers() = TestAppDispatchers(testScheduler)

/** A start of the app over [folder], whose database is closed after [block]. */
internal suspend fun TestScope.starting(folder: TestFolder, block: suspend TestScope.(OpeningFixture) -> Unit) {
    val fixture = OpeningFixture(folder.path, dispatchers())
    try {
        block(fixture)
    } finally {
        fixture.database.close()
    }
}

internal fun withStart(block: suspend TestScope.(TestFolder, OpeningFixture) -> Unit) = runTest {
    withFolder { folder -> starting(folder) { block(folder, it) } }
}

/** What an earlier run of the app left in [folder]: Alex with everything [and] adds, closed as it should be. */
internal suspend fun TestScope.leaveData(folder: TestFolder, and: suspend (AppDatabase) -> Unit = {}) {
    val database = appDatabase(folder.pathOf(DATABASE), dispatchers(), BundledSQLiteDriver())
    people(database).create(ALEX).value()
    and(database)
    database.close()
}

/** As [leaveData], but the app was ended: the last writes are only in the `-wal`, and there is no `-shm`. */
internal suspend fun TestScope.leaveDataUnclosed(folder: TestFolder, and: suspend (AppDatabase) -> Unit = {}) {
    withFolder { running ->
        leaveData(running) { database ->
            and(database)
            for (name in listOf(DATABASE, "$DATABASE-wal")) folder.write(name, running.read(name))
        }
    }
}
