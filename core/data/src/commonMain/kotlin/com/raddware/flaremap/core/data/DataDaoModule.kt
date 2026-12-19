package com.raddware.flaremap.core.data

import com.raddware.flaremap.core.data.checkin.CheckInDao
import com.raddware.flaremap.core.data.illnesses.IllnessDao
import com.raddware.flaremap.core.data.illnesses.MetricDao
import com.raddware.flaremap.core.data.meals.FoodTagDao
import com.raddware.flaremap.core.data.meals.MealDao
import com.raddware.flaremap.core.data.meals.UsualMealDao
import com.raddware.flaremap.core.data.onboarding.OnboardingDao
import com.raddware.flaremap.core.data.people.PersonDao
import com.raddware.flaremap.core.data.people.PersonEditDao
import com.raddware.flaremap.core.data.trackers.TrackerDao
import org.koin.core.annotation.Module
import org.koin.core.annotation.Single

/** The DAO definitions of [DataModule], one per DAO of [AppDatabase]. */
@Module
public class DataDaoModule {
    @Single
    internal fun settingDao(database: AppDatabase): SettingDao = database.settingDao()

    @Single
    internal fun personDao(database: AppDatabase): PersonDao = database.personDao()

    @Single
    internal fun personEditDao(database: AppDatabase): PersonEditDao = database.personEditDao()

    @Single
    internal fun onboardingDao(database: AppDatabase): OnboardingDao = database.onboardingDao()

    @Single
    internal fun illnessDao(database: AppDatabase): IllnessDao = database.illnessDao()

    @Single
    internal fun metricDao(database: AppDatabase): MetricDao = database.metricDao()

    @Single
    internal fun checkInDao(database: AppDatabase): CheckInDao = database.checkInDao()

    @Single
    internal fun trackerDao(database: AppDatabase): TrackerDao = database.trackerDao()

    @Single
    internal fun foodTagDao(database: AppDatabase): FoodTagDao = database.foodTagDao()

    @Single
    internal fun mealDao(database: AppDatabase): MealDao = database.mealDao()

    @Single
    internal fun usualMealDao(database: AppDatabase): UsualMealDao = database.usualMealDao()
}
