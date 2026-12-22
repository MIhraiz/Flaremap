package com.raddware.flaremap.feature.onboarding.impl

import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.illnesses.Illness
import com.raddware.flaremap.core.data.illnesses.IllnessRepository
import com.raddware.flaremap.core.data.illnesses.MetricRepository
import com.raddware.flaremap.core.data.onboarding.OnboardingProgress
import com.raddware.flaremap.core.data.onboarding.OnboardingStep
import com.raddware.flaremap.core.data.onboarding.StartPoint
import com.raddware.flaremap.core.data.people.ActivePerson
import com.raddware.flaremap.core.logging.AppLogger
import com.raddware.flaremap.core.logging.LogEvent
import com.raddware.flaremap.core.logging.LogTag
import kotlinx.coroutines.flow.first
import org.koin.core.annotation.Factory

/**
 * One step's reads and writes, so the Processor stays small (ADR 0014, decision 3: a Strategy per step).
 */
internal interface OnboardingStepWork {
    /**
     * "Next": makes what is stored match the step's answer in [state], then stores the step after it through [marker]
     * (ADR 0014, decision 2). The name step calls [marker] first while nobody exists. It returns what [marker]
     * returned, or a failure: the type lets a step move on only through the marker.
     */
    suspend fun <T> next(state: () -> OnboardingState, marker: suspend () -> Outcome<T>): Outcome<T>

    /** "Skip": stores only the step after it, through [marker]; the reminder step also clears a stored time. */
    suspend fun <T> skip(marker: suspend () -> Outcome<T>): Outcome<T> = marker()
}

/** A step whose answer is not stored yet: "Next" stores only the step after it. Each step's own work replaces it. */
internal object MarkerOnly : OnboardingStepWork {
    override suspend fun <T> next(state: () -> OnboardingState, marker: suspend () -> Outcome<T>): Outcome<T> = marker()
}

/**
 * What onboarding reads and writes besides each step's answer: the start, the marker of the step shown ([progress])
 * and whether the metrics step is one of the steps. The person being set up is the active person, who during
 * onboarding is the only one (ADR 0014, decision 2).
 */
@Factory
internal class OnboardingWork(
    private val progress: OnboardingProgress,
    private val activePerson: ActivePerson,
    private val illnesses: IllnessRepository,
    private val metrics: MetricRepository,
    private val logger: AppLogger,
) {
    /** The work of [step]. */
    fun of(step: OnboardingStep): OnboardingStepWork = when (step) {
        OnboardingStep.Name,
        OnboardingStep.Illnesses,
        OnboardingStep.Metrics,
        OnboardingStep.Trackers,
        OnboardingStep.WorkDays,
        OnboardingStep.Reminder,
        -> MarkerOnly
    }

    /** Where the app starts now: the first value only (ADR 0014, decision 3). */
    suspend fun start(): Outcome<StartPoint> = progress.observeStart().first()

    suspend fun moveTo(step: OnboardingStep): Outcome<Unit> = progress.moveTo(step)

    /** Ends onboarding: no step is stored any more. */
    suspend fun finish(): Outcome<Unit> = progress.finish()

    /** Stores [step] after Back has shown it; a failure is logged and costs a resume one step later (decision 2). */
    suspend fun moveBackTo(step: OnboardingStep) {
        if (progress.moveTo(step) is Outcome.Failure) logger.warn(LogTag.Data, OnboardingEvent.BackNotStored)
    }

    /**
     * Whether the metrics step is one of the steps: an active illness of the person being set up has an active metric
     * (S927). With nobody yet, it is not.
     */
    suspend fun showsMetrics(): Outcome<Boolean> = when (val person = activePerson.observe().first()) {
        is Outcome.Failure -> person
        is Outcome.Success -> person.value?.let { hasMetric(it.id) } ?: Outcome.Success(false)
    }

    private suspend fun hasMetric(personId: String): Outcome<Boolean> =
        when (val active = illnesses.observeActive(personId).first()) {
            is Outcome.Failure -> active
            is Outcome.Success -> anyHasMetric(active.value)
        }

    private suspend fun anyHasMetric(active: List<Illness>): Outcome<Boolean> {
        var found: Outcome<Boolean> = Outcome.Success(false)
        for (illness in active) {
            found = when (val read = metrics.observeActive(illness.id).first()) {
                is Outcome.Failure -> read
                is Outcome.Success -> Outcome.Success(read.value.isNotEmpty())
            }
            if (found != Outcome.Success(false)) break
        }
        return found
    }
}

/** What onboarding logs; no user data (SEC-01). */
internal enum class OnboardingEvent : LogEvent {
    /** The step Back showed was not stored; a closed app resumes one step later. */
    BackNotStored,
}
