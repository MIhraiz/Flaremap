package com.raddware.flaremap.core.data.opening

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteException
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.driver.bundled.SQLITE_OPEN_READONLY
import com.raddware.flaremap.core.common.AppDispatchers
import com.raddware.flaremap.core.data.APP_DATABASE_VERSION
import com.raddware.flaremap.core.data.SettingKey
import com.raddware.flaremap.core.data.onboarding.OnboardingRules
import com.raddware.flaremap.core.data.onboarding.StartPoint
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import org.koin.core.annotation.Single

/**
 * [DataOpening] with a database of its own for each attempt, closed before the attempt ends, so a failed one leaves no
 * file open and the app's database never meets a file that was not opened here first.
 */
@Single
internal class RoomDataOpening(
    private val files: DataFiles,
    private val dispatchers: AppDispatchers,
    private val access: DataAccess,
    private val reset: PendingReset,
    private val startDatabase: StartDatabase,
    private val libraries: NativeLibraryLoad,
) : DataOpening {
    override val state: StateFlow<DataState> = access.state

    override suspend fun open(): DataState = access.opening { withContext(dispatchers.io) { attempt() } }

    private suspend fun attempt(): DataState {
        // Before anything reads the files: what a stopped delete left is not the user's data any more.
        if (reset.isPending && !reset.finish()) return DataState.Refused(StorageCause.ResetPending, detail = null)
        val notLoaded = libraries.failureOf { BundledSQLiteDriver().open(":memory:").close() }
        return if (notLoaded == null) openFile() else DataState.Refused(StorageCause.LibraryNotLoaded, notLoaded)
    }

    private suspend fun openFile(): DataState {
        val connection = readOnlyConnection()
        return if (connection == null) openWithRoom() else openBeside(connection)
    }

    /** Reads the version on [connection], then lets Room try while it stays open, and closes it whatever happens. */
    private suspend fun openBeside(connection: SQLiteConnection): DataState {
        val state = connection.use {
            val stored = storedVersion(connection)
            if (stored != null && stored > APP_DATABASE_VERSION) {
                DataState.Refused(StorageCause.NewerVersion, detail = null)
            } else {
                openWithRoom()
            }
        }
        // The connection itself may have been in the way: on a phone low on memory Room leaves WAL, and that takes a
        // sole connection. Healthy data must not be refused for it, so this try goes without it, unprotected.
        val inUse = state is DataState.Refused && state.cause == StorageCause.InUse
        return if (inUse) openWithRoom() else state
    }

    /**
     * A connection that stays open while Room tries, so that Room's is never the last one: when the last one closes,
     * SQLite writes the `-wal` back and deletes it, a damaged one too, before "Save a copy" can read it. This one
     * writes nothing back when it closes. `null` when there is no file yet or it cannot be opened like this.
     */
    private fun readOnlyConnection(): SQLiteConnection? {
        if (!files.exists(DataFile.Database)) return null
        return try {
            BundledSQLiteDriver().open(files.pathOf(DataFile.Database), SQLITE_OPEN_READONLY)
        } catch (_: SQLiteException) {
            null
        }
    }

    /**
     * The version the file is in, read without Room, which would switch a newer app's file to its own journal mode
     * before it refused it. `null` when it could not be read: that decides nothing, because what Room then says names
     * the cause. This read is also what makes the connection take hold of the `-wal`.
     */
    private fun storedVersion(connection: SQLiteConnection): Int? = try {
        connection.prepare("PRAGMA user_version").use { statement ->
            statement.step()
            statement.getLong(0).toInt()
        }
    } catch (_: SQLiteException) {
        null
    }

    /**
     * The one place where Room's own refusals are caught. It throws an [IllegalStateException] for a version with no
     * migration, for a table that changed under the same version and for a lock file it cannot take.
     */
    private suspend fun openWithRoom(): DataState = try {
        DataState.Opened(readStart())
    } catch (cancelled: CancellationException) {
        // It is an IllegalStateException too.
        throw cancelled
    } catch (failure: SQLiteException) {
        DataState.Refused(storageCause(failure.message), failure.detail())
    } catch (failure: IllegalStateException) {
        DataState.Refused(StorageCause.NotKnown, failure.detail())
    }

    /** The first read makes Room open the file: it creates or migrates it and compares its tables with the app's. */
    private suspend fun readStart(): StartPoint {
        val database = startDatabase.make()
        try {
            val stored = database.onboardingDao().start(SettingKey.OnboardingStep.storedName)
            return OnboardingRules.start(stored.anyone, stored.marker)
        } finally {
            database.close()
        }
    }

    private fun Throwable.detail() =
        FailureDetail(this::class.qualifiedName ?: this::class.simpleName.orEmpty(), message)
}
