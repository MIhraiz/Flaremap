package com.raddware.flaremap.core.data

import androidx.room3.ConstructedBy
import androidx.room3.Database
import androidx.room3.RoomDatabase

/**
 * The app's one database (ADR 0006). The schema changes only through a version bump with a migration and its test,
 * and each version's exported schema is committed under `schemas` (DATA-03).
 */
@Database(entities = [SettingEntity::class], version = 1, exportSchema = true)
@ConstructedBy(AppDatabaseConstructor::class)
internal abstract class AppDatabase : RoomDatabase() {
    abstract fun settingDao(): SettingDao
}
