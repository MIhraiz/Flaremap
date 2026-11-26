package com.raddware.flaremap.core.data

import androidx.room3.RoomDatabase
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.raddware.flaremap.core.common.AppDirectories
import com.raddware.flaremap.core.common.AppDispatchers

private const val DATABASE_FILE = "flaremap.db"

/**
 * Room's builder for [AppDatabase] at [path]. Room declares `databaseBuilder` on each platform with the same signature
 * but not in common code, so this is the third `expect` of the module (KMP-02, ADR 0006, owner 2026-11-26).
 */
internal expect fun appDatabaseBuilder(path: String): RoomDatabase.Builder<AppDatabase>

/** The database in the app's data directory, on the bundled SQLite, with queries on the io dispatcher (DATA-01). */
internal fun appDatabase(directories: AppDirectories, dispatchers: AppDispatchers): AppDatabase =
    appDatabaseBuilder("${directories.data}/$DATABASE_FILE")
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(dispatchers.io)
        .build()
