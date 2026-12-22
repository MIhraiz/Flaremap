package com.raddware.flaremap.feature.onboarding.api

/** Where this feature can go; only `:composeApp` implements it (NAV-02). */
public interface OnboardingNavigation {
    /**
     * The one way out of onboarding (ADR 0014, decision 3; NAV-06): to the start destination, then to the editor of
     * the "Other" illness [otherIllnessId] when there is one (S907). Called once onboarding is stored as finished.
     */
    public fun finish(otherIllnessId: String? = null)
}
