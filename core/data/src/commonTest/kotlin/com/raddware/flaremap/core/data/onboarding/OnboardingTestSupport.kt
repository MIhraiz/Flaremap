package com.raddware.flaremap.core.data.onboarding

import com.raddware.flaremap.core.data.AppDatabase
import com.raddware.flaremap.core.data.RoomSettingsStore
import com.raddware.flaremap.core.data.SettingKey
import com.raddware.flaremap.core.data.people.RoomPersonRepository
import com.raddware.flaremap.core.data.people.applicationScope
import com.raddware.flaremap.core.testing.SequentialIdGenerator
import com.raddware.flaremap.core.testing.TestClock
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope

internal fun TestScope.settings(database: AppDatabase) = RoomSettingsStore(database.settingDao(), applicationScope())

internal fun TestScope.progress(database: AppDatabase) =
    RoomOnboardingProgress(database.onboardingDao(), settings(database))

/** People with the ids `p1`, `p2` and so on. */
internal fun TestScope.people(database: AppDatabase) = RoomPersonRepository(
    database.personDao(),
    database.personEditDao(),
    SequentialIdGenerator("p"),
    TestClock(),
    applicationScope(),
)

/** The stored marker, or `null`. */
internal suspend fun AppDatabase.marker(): String? = settingDao().observe(SettingKey.OnboardingStep.storedName).first()
