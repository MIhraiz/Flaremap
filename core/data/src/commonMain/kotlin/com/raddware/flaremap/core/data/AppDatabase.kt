package com.raddware.flaremap.core.data

import androidx.room3.ConstructedBy
import androidx.room3.Database
import androidx.room3.RoomDatabase
import com.raddware.flaremap.core.data.checkin.CheckInDao
import com.raddware.flaremap.core.data.checkin.CheckInEntity
import com.raddware.flaremap.core.data.checkin.IllnessEntryEntity
import com.raddware.flaremap.core.data.checkin.MetricValueEntity
import com.raddware.flaremap.core.data.checkin.RegionValueEntity
import com.raddware.flaremap.core.data.illnesses.IllnessDao
import com.raddware.flaremap.core.data.illnesses.IllnessEntity
import com.raddware.flaremap.core.data.illnesses.MetricDao
import com.raddware.flaremap.core.data.illnesses.MetricEntity
import com.raddware.flaremap.core.data.people.PersonDao
import com.raddware.flaremap.core.data.people.PersonEntity

/**
 * The app's one database (ADR 0006). Until the first release the schema stays at version 1 and is edited in place,
 * with its exported JSON under `schemas` regenerated in the same commit; from the first release every change is a
 * version bump with a migration and its test (DATA-03).
 */
@Database(
    entities = [
        SettingEntity::class,
        PersonEntity::class,
        IllnessEntity::class,
        MetricEntity::class,
        CheckInEntity::class,
        IllnessEntryEntity::class,
        MetricValueEntity::class,
        RegionValueEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
@ConstructedBy(AppDatabaseConstructor::class)
internal abstract class AppDatabase : RoomDatabase() {
    abstract fun settingDao(): SettingDao

    abstract fun personDao(): PersonDao

    abstract fun illnessDao(): IllnessDao

    abstract fun metricDao(): MetricDao

    abstract fun checkInDao(): CheckInDao
}
