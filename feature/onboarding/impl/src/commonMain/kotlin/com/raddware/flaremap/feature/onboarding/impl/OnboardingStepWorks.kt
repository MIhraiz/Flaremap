package com.raddware.flaremap.feature.onboarding.impl

import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.onboarding.OnboardingStep
import org.koin.core.annotation.Factory

/**
 * The home of the step classes (ADR 0014, decision 3: a Strategy per step), so each takes only what its step reads and
 * writes and the Processor takes one value for all of them.
 */
@Factory
internal class OnboardingStepWorks(
    private val name: NameStepWork,
    private val illnesses: IllnessesStepWork,
    private val metrics: MetricsStepWork,
) {
    /** The work of [step]. */
    fun of(step: OnboardingStep): OnboardingStepWork = when (step) {
        OnboardingStep.Name -> name

        OnboardingStep.Illnesses -> illnesses

        OnboardingStep.Metrics -> metrics

        OnboardingStep.Trackers,
        OnboardingStep.WorkDays,
        OnboardingStep.Reminder,
        -> MarkerOnly
    }

    /** What is stored for every step, read once by Load. */
    suspend fun read(): Outcome<OnboardingAnswers> {
        val name = when (val read = name.read()) {
            is Outcome.Failure -> return read
            is Outcome.Success -> read.value
        }
        return when (val after = afterIllnesses()) {
            is Outcome.Failure -> after
            is Outcome.Success -> Outcome.Success(after.value.copy(name = name))
        }
    }

    /**
     * The illnesses and the metrics steps as stored, read again when either step is left: the metrics step shows the
     * illnesses just stored, the stored "Other" is known before the end (decision 4), and what "Skip" left unsaved
     * is not shown again.
     */
    suspend fun afterIllnesses(): Outcome<OnboardingAnswers> {
        val stored = when (val read = illnesses.read()) {
            is Outcome.Failure -> return read
            is Outcome.Success -> read.value
        }
        return when (val read = metrics.read()) {
            is Outcome.Failure -> read
            is Outcome.Success -> Outcome.Success(OnboardingAnswers(illnesses = stored, metrics = read.value))
        }
    }
}
