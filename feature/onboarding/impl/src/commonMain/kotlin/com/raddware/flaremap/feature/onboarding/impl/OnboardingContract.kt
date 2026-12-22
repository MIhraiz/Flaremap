package com.raddware.flaremap.feature.onboarding.impl

import com.raddware.flaremap.core.data.onboarding.OnboardingStep
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase

/**
 * Onboarding (SPEC A3; ADR 0014, decision 3; onboarding drafts): one Store for the six steps, [step] the one shown. A
 * step change is a field change, never a reload (MVI-01, MVI-02). [showsMetrics] says whether the metrics step is one
 * of the steps: it is when a stored illness of the person being set up has a metric (S927), read by Load and again
 * when the illnesses step is left. [isMoving] while "Next" or "Skip" stores the step's answer and the step after it;
 * [isLeaving] once onboarding is finished and only the leave is left, after which no step changes.
 */
internal data class OnboardingState(
    val phase: ScreenPhase = ScreenPhase.Loading,
    val step: OnboardingStep = OnboardingStep.Name,
    val showsMetrics: Boolean = true,
    val isMoving: Boolean = false,
    val isLeaving: Boolean = false,
)

/** Onboarding's own failures (UI-16), each worded by its error slot. */
internal sealed interface OnboardingFailure : ScreenError.Specific {
    /** Where onboarding is, or what its step shows, did not load: nothing is shown ("Couldn't load your setup"). */
    data object DidNotLoad : OnboardingFailure
}

internal sealed interface OnboardingIntent {
    /** A start intent: reads once where onboarding is (ADR 0014, decision 3). */
    data object Load : OnboardingIntent

    /** "Try again" on the load failure. */
    data object Retry : OnboardingIntent

    /** "Next" on [from], also the failure toast's "Try again"; nothing once another step is shown. */
    data class Next(val from: OnboardingStep) : OnboardingIntent

    /** "Skip" on [from], also the failure toast's "Try again"; nothing once another step is shown. */
    data class Skip(val from: OnboardingStep) : OnboardingIntent

    /** Back on [from]: the button, or the system's Back through the step's interceptor. */
    data class Back(val from: OnboardingStep) : OnboardingIntent
}

internal sealed interface OnboardingPartial {
    data object Loading : OnboardingPartial

    /** Load read where onboarding is: the stored [step], with [showsMetrics]. */
    data class Loaded(val step: OnboardingStep, val showsMetrics: Boolean) : OnboardingPartial

    data class Failed(val error: ScreenError) : OnboardingPartial

    /** "Next" or "Skip" began storing. */
    data object Moving : OnboardingPartial

    /** "Next" or "Skip" did not store: the step and its input stay. */
    data object MoveFailed : OnboardingPartial

    /** [step] is shown, with [showsMetrics]: after "Next", "Skip" or Back. */
    data class Shown(val step: OnboardingStep, val showsMetrics: Boolean) : OnboardingPartial

    /** Onboarding is finished, or already was: only the leave is left. */
    data object Leaving : OnboardingPartial
}
