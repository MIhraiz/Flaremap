package com.raddware.flaremap.core.data

import androidx.room3.Room
import androidx.room3.RoomDatabase

/** The overload without a `Context`: [path] is absolute. */
internal actual fun appDatabaseBuilder(path: String): RoomDatabase.Builder<AppDatabase> =
    Room.databaseBuilder(path) { AppDatabaseConstructor.initialize() }
