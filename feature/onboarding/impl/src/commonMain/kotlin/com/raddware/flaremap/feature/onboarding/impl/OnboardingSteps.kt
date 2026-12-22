package com.raddware.flaremap.feature.onboarding.impl

import com.raddware.flaremap.core.data.onboarding.OnboardingStep

/**
 * The order of the steps (ADR 0014, decision 3; S927, S928): pure functions of the step and of whether the metrics
 * step is one of the steps, [showsMetrics]. The Processor chooses the step it stores with them, and the Reducer and the
 * screen show it with them, so the stored step and the shown one are worked out the same way (MVI-06).
 */
internal object OnboardingSteps {
    /** The step after [step], or `null` after the last: onboarding is finished. */
    fun after(step: OnboardingStep, showsMetrics: Boolean): OnboardingStep? {
        val steps = steps(showsMetrics)
        return steps.getOrNull(steps.indexOf(shown(step, showsMetrics)) + 1)
    }

    /** The step before [step], or `null` on the first, which has no Back. */
    fun before(step: OnboardingStep, showsMetrics: Boolean): OnboardingStep? {
        val steps = steps(showsMetrics)
        return steps.getOrNull(steps.indexOf(shown(step, showsMetrics)) - 1)
    }

    /** The step shown for a stored [step]: the metrics step with no metric to confirm is the trackers step. */
    fun shown(step: OnboardingStep, showsMetrics: Boolean): OnboardingStep =
        if (step == OnboardingStep.Metrics && !showsMetrics) OnboardingStep.Trackers else step

    /**
     * Whether [step] has "Skip": the name step has none, since a name is needed, and the work or school days step has
     * none, since "Next" always works there (S928).
     */
    fun hasSkip(step: OnboardingStep): Boolean = when (step) {
        OnboardingStep.Name, OnboardingStep.WorkDays -> false
        OnboardingStep.Illnesses, OnboardingStep.Metrics, OnboardingStep.Trackers, OnboardingStep.Reminder -> true
    }

    /**
     * Where [step] is among the steps: of 6 until the illnesses step is behind, then of 5 when the metrics step is
     * left out, with no gap in the numbers (owner, 2026-12-19, Q7; S927).
     */
    fun position(step: OnboardingStep, showsMetrics: Boolean): StepPosition {
        val shown = shown(step, showsMetrics)
        val steps = steps(showsMetrics || shown <= OnboardingStep.Illnesses)
        return StepPosition(index = steps.indexOf(shown), count = steps.size)
    }

    private fun steps(showsMetrics: Boolean): List<OnboardingStep> =
        if (showsMetrics) OnboardingStep.entries else OnboardingStep.entries - OnboardingStep.Metrics
}

/** A step's place: [index] counted from 0, of [count] steps. */
internal data class StepPosition(val index: Int, val count: Int)
