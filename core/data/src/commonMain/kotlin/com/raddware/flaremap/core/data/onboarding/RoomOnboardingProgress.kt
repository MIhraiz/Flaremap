package com.raddware.flaremap.core.data.onboarding

import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.SettingKey
import com.raddware.flaremap.core.data.SettingsStore
import com.raddware.flaremap.core.data.people.storageFailures
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.koin.core.annotation.Single

/**
 * [OnboardingProgress] from the `person` table and the [SettingKey.OnboardingStep] setting. The [SettingsStore] gives
 * the writes their storage failures (ARCH-03) and lets them finish when the caller is gone (MVI-11).
 */
@Single
internal class RoomOnboardingProgress(private val dao: OnboardingDao, private val settings: SettingsStore) :
    OnboardingProgress {
    override fun observeStart(): Flow<Outcome<StartPoint>> = dao.observeStart(SettingKey.OnboardingStep.storedName)
        .map { stored -> OnboardingRules.start(stored.anyone, stored.marker) }
        .distinctUntilChanged()
        .map<StartPoint, Outcome<StartPoint>> { Outcome.Success(it) }
        .storageFailures()

    override suspend fun moveTo(step: OnboardingStep): Outcome<Unit> =
        settings.put(SettingKey.OnboardingStep, OnboardingRules.markerOf(step))

    override suspend fun finish(): Outcome<Unit> = settings.put(SettingKey.OnboardingStep, null)
}
