package com.raddware.flaremap.feature.onboarding.impl

import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.onboarding.OnboardingStep
import org.koin.core.annotation.Factory

/**
 * The home of the step classes (ADR 0014, decision 3: a Strategy per step), so each takes only what its step reads and
 * writes and the Processor takes one value for all of them.
 */
@Factory
internal class OnboardingStepWorks(private val name: NameStepWork) {
    /** The work of [step]. */
    fun of(step: OnboardingStep): OnboardingStepWork = when (step) {
        OnboardingStep.Name -> name

        OnboardingStep.Illnesses,
        OnboardingStep.Metrics,
        OnboardingStep.Trackers,
        OnboardingStep.WorkDays,
        OnboardingStep.Reminder,
        -> MarkerOnly
    }

    /** What is stored for every step, read once by Load. */
    suspend fun read(): Outcome<OnboardingAnswers> = when (val name = name.read()) {
        is Outcome.Failure -> name
        is Outcome.Success -> Outcome.Success(OnboardingAnswers(name = name.value))
    }
}
