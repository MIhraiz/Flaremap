package com.raddware.flaremap.core.data

import androidx.room3.ConstructedBy
import androidx.room3.Database
import androidx.room3.RoomDatabase
import com.raddware.flaremap.core.data.checkin.CheckInDao
import com.raddware.flaremap.core.data.checkin.CheckInEntity
import com.raddware.flaremap.core.data.checkin.IllnessEntryEntity
import com.raddware.flaremap.core.data.checkin.MetricValueEntity
import com.raddware.flaremap.core.data.checkin.RegionValueEntity
import com.raddware.flaremap.core.data.flare.EpisodeEntity
import com.raddware.flaremap.core.data.flare.ExclusionEntity
import com.raddware.flaremap.core.data.flare.FlareDao
import com.raddware.flaremap.core.data.flare.FlareModeEntity
import com.raddware.flaremap.core.data.flare.FlareSettingEntity
import com.raddware.flaremap.core.data.flare.InsightSeenEntity
import com.raddware.flaremap.core.data.illnesses.IllnessDao
import com.raddware.flaremap.core.data.illnesses.IllnessEntity
import com.raddware.flaremap.core.data.illnesses.MetricDao
import com.raddware.flaremap.core.data.illnesses.MetricEntity
import com.raddware.flaremap.core.data.inventory.DataInventoryDao
import com.raddware.flaremap.core.data.meals.FoodTagDao
import com.raddware.flaremap.core.data.meals.FoodTagEntity
import com.raddware.flaremap.core.data.meals.MealDao
import com.raddware.flaremap.core.data.meals.MealEntity
import com.raddware.flaremap.core.data.meals.MealTagEntity
import com.raddware.flaremap.core.data.meals.UsualMealDao
import com.raddware.flaremap.core.data.meals.UsualMealEntity
import com.raddware.flaremap.core.data.meals.UsualMealTagEntity
import com.raddware.flaremap.core.data.onboarding.OnboardingDao
import com.raddware.flaremap.core.data.people.PersonDao
import com.raddware.flaremap.core.data.people.PersonEditDao
import com.raddware.flaremap.core.data.people.PersonEntity
import com.raddware.flaremap.core.data.people.PersonSettingDao
import com.raddware.flaremap.core.data.people.PersonSettingEntity
import com.raddware.flaremap.core.data.sleep.NapEntity
import com.raddware.flaremap.core.data.sleep.NightEntity
import com.raddware.flaremap.core.data.sleep.NightTagEntity
import com.raddware.flaremap.core.data.sleep.SleepDao
import com.raddware.flaremap.core.data.trackers.TrackerDao
import com.raddware.flaremap.core.data.trackers.TrackerEntryEntity
import com.raddware.flaremap.core.data.trackers.TrackerSwitchEntity
import com.raddware.flaremap.core.data.treatments.DoseEntity
import com.raddware.flaremap.core.data.treatments.TreatmentDao
import com.raddware.flaremap.core.data.treatments.TreatmentEntity
import com.raddware.flaremap.core.data.treatments.TreatmentIllnessEntity
import com.raddware.flaremap.core.data.treatments.TreatmentTimeEntity

/**
 * The version of [AppDatabase]. Its annotation repeats the number, because the schema check reads it there as text;
 * `DataOpeningTest` holds the two together.
 */
internal const val APP_DATABASE_VERSION: Int = 1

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
        TrackerSwitchEntity::class,
        TrackerEntryEntity::class,
        FoodTagEntity::class,
        UsualMealEntity::class,
        UsualMealTagEntity::class,
        MealEntity::class,
        MealTagEntity::class,
        PersonSettingEntity::class,
        NightEntity::class,
        NightTagEntity::class,
        NapEntity::class,
        TreatmentEntity::class,
        TreatmentTimeEntity::class,
        TreatmentIllnessEntity::class,
        DoseEntity::class,
        FlareSettingEntity::class,
        FlareModeEntity::class,
        EpisodeEntity::class,
        ExclusionEntity::class,
        InsightSeenEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
@ConstructedBy(AppDatabaseConstructor::class)
internal abstract class AppDatabase : RoomDatabase() {
    abstract fun settingDao(): SettingDao

    abstract fun personDao(): PersonDao

    abstract fun personEditDao(): PersonEditDao

    abstract fun onboardingDao(): OnboardingDao

    abstract fun illnessDao(): IllnessDao

    abstract fun metricDao(): MetricDao

    abstract fun checkInDao(): CheckInDao

    abstract fun trackerDao(): TrackerDao

    abstract fun foodTagDao(): FoodTagDao

    abstract fun mealDao(): MealDao

    abstract fun usualMealDao(): UsualMealDao

    abstract fun personSettingDao(): PersonSettingDao

    abstract fun sleepDao(): SleepDao

    abstract fun treatmentDao(): TreatmentDao

    abstract fun flareDao(): FlareDao

    abstract fun dataInventoryDao(): DataInventoryDao
}
