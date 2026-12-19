package com.raddware.flaremap.core.testing

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.SettingKey
import com.raddware.flaremap.core.data.onboarding.OnboardingIllnesses
import com.raddware.flaremap.core.data.onboarding.OnboardingRules
import kotlinx.coroutines.flow.update

/**
 * An [OnboardingIllnesses] over the other fakes, with the same guard as the real one ([OnboardingRules.canRemove]): the
 * marker is in [settings], the person being set up is the one of [active], and the records that can name an illness are
 * those of [records]; without it there are none. It fails with [failure] or the failure set on any of those fakes, and
 * then changes nothing.
 */
public class FakeOnboardingIllnesses(
    private val illnesses: FakeIllnessRepository,
    private val active: FakeActivePerson,
    private val settings: FakeSettingsStore,
    private val records: FakeIllnessRecords = FakeIllnessRecords(),
) : OnboardingIllnesses {
    /** Makes every later call fail with this error, until set back to `null`. */
    public var failure: AppError? = null

    override suspend fun remove(illnessId: String): Outcome<Unit> {
        val error = setFailure()
        val removable = OnboardingRules.canRemove(
            onboarding = settings.valueOf(SettingKey.OnboardingStep) != null,
            ownerId = illnesses.illnesses.firstOrNull { it.id == illnessId }?.personId,
            personId = active.current?.id,
            hasRecords = records.name(illnessId),
        )
        return when {
            error != null -> Outcome.Failure(error)

            !removable -> Outcome.Failure(AppError.Invalid)

            else -> {
                illnesses.stored.update { data ->
                    FakeIllnessData(
                        illnesses = data.illnesses.filterNot { it.id == illnessId },
                        metrics = data.metrics.filterNot { it.illnessId == illnessId },
                    )
                }
                Outcome.Success(Unit)
            }
        }
    }

    private fun setFailure(): AppError? =
        failure ?: illnesses.failure ?: active.failure ?: settings.readFailure ?: records.setFailure()
}

private fun FakeIllnessRecords.name(illnessId: String): Boolean = listOf(
    checkIns?.checkIns.orEmpty().flatMap { it.entries }.map { it.illnessId },
    flares?.modes.orEmpty().map { it.illnessId },
    flares?.episodes.orEmpty().map { it.illnessId },
    flares?.exclusions.orEmpty().map { it.illnessId },
    treatments?.treatments.orEmpty().flatMap { it.illnessIds },
    sleep?.nights.orEmpty().map { it.wokeForIllnessId },
    flareSettings?.settings.orEmpty().keys,
).any { illnessId in it }

private fun FakeIllnessRecords.setFailure(): AppError? =
    checkIns?.failure ?: flares?.failure ?: treatments?.failure ?: sleep?.failure ?: flareSettings?.failure
