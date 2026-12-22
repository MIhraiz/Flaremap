package com.raddware.flaremap.core.data.opening

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteDriver
import androidx.sqlite.throwSQLiteException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

/** SQLITE_CANTOPEN. */
private const val CANNOT_OPEN = 14

/**
 * [driver] for the app's own database, shut until [state] is [DataState.Opened] (ADR 0015, decision 1). Until then
 * every open fails as SQLite's own failures do, so the repositories answer `AppError.Storage`, and the file is neither
 * touched nor held. It is the second guard: Room takes its lock file before it asks the driver, so no reader should use
 * the database before then, and [refusedOpens] tells a test whether one did.
 */
internal class GatedDriver(private val driver: SQLiteDriver, private val state: StateFlow<DataState>) :
    SQLiteDriver by driver {
    private val refused = MutableStateFlow(0)

    /** How many times the database was asked to open before the data was. */
    val refusedOpens: Int get() = refused.value

    override fun open(fileName: String): SQLiteConnection {
        if (state.value !is DataState.Opened) {
            refused.update { it + 1 }
            throwSQLiteException(CANNOT_OPEN, "the data is not open")
        }
        return driver.open(fileName)
    }
}
