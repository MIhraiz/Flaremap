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
    private val trackers: TrackersStepWork,
    private val workDays: WorkDaysStepWork,
    private val reminder: ReminderStepWork,
) {
    /** The work of [step]. */
    fun of(step: OnboardingStep): OnboardingStepWork = when (step) {
        OnboardingStep.Name -> name
        OnboardingStep.Illnesses -> illnesses
        OnboardingStep.Metrics -> metrics
        OnboardingStep.Trackers -> trackers
        OnboardingStep.WorkDays -> workDays
        OnboardingStep.Reminder -> reminder
    }

    /** What is stored for every step, read once by Load. */
    suspend fun read(): Outcome<OnboardingAnswers> = when (val read = name.read()) {
        is Outcome.Failure -> read

        is Outcome.Success -> when (val stored = stored()) {
            is Outcome.Failure -> stored
            is Outcome.Success -> Outcome.Success(stored.value.copy(name = read.value))
        }
    }

    /**
     * What is stored for every step but the name, read again after each move: the metrics step shows the illnesses
     * just stored, the stored "Other" is known before the end (decision 4), and what "Skip" left unsaved is not shown
     * again (S1014).
     */
    suspend fun stored(): Outcome<OnboardingAnswers> {
        var answers = OnboardingAnswers()
        val reads = listOf<suspend () -> Outcome<Unit>>(
            { illnesses.read().into { answers = answers.copy(illnesses = it) } },
            { metrics.read().into { answers = answers.copy(metrics = it) } },
            { trackers.read().into { answers = answers.copy(trackers = it) } },
            { workDays.read().into { answers = answers.copy(workDays = it) } },
            { reminder.read().into { answers = answers.copy(reminder = it) } },
        )
        for (read in reads) {
            val done = read()
            if (done is Outcome.Failure) return done
        }
        return Outcome.Success(answers)
    }
}

/** This value given to [keep], or the failure. */
private inline fun <T> Outcome<T>.into(keep: (T) -> Unit): Outcome<Unit> = when (this) {
    is Outcome.Failure -> this

    is Outcome.Success -> {
        keep(value)
        Outcome.Success(Unit)
    }
}
