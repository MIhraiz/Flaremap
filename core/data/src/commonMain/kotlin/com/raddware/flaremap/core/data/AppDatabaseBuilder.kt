package com.raddware.flaremap.core.data

import androidx.room3.RoomDatabase
import androidx.sqlite.SQLiteDriver
import com.raddware.flaremap.core.common.AppDispatchers

/**
 * Room's builder for [AppDatabase] at [path]. Room declares `databaseBuilder` on each platform with the same signature
 * but not in common code, so this is the third `expect` of the module (KMP-02, ADR 0006, owner 2026-11-26).
 */
internal expect fun appDatabaseBuilder(path: String): RoomDatabase.Builder<AppDatabase>

/** The database at [path], with queries on the io dispatcher. [driver] is the bundled SQLite or wraps it (DATA-01). */
internal fun appDatabase(path: String, dispatchers: AppDispatchers, driver: SQLiteDriver): AppDatabase =
    appDatabaseBuilder(path)
        .setDriver(driver)
        .setQueryCoroutineContext(dispatchers.io)
        .build()
