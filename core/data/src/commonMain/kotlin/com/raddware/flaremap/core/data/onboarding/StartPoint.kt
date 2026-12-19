package com.raddware.flaremap.core.data.onboarding

/** What the app shows when it starts (ADR 0014, decision 1), as [OnboardingRules.start] works it out. */
public sealed interface StartPoint {
    /**
     * Onboarding, at the step [resumeAt]. [nobody]: no person exists, so [resumeAt] is the name step; otherwise there
     * is a person whose onboarding is not finished.
     */
    public data class Onboarding(val resumeAt: OnboardingStep, val nobody: Boolean) : StartPoint

    /** The app itself: someone exists and no onboarding is unfinished. */
    public data object App : StartPoint
}
