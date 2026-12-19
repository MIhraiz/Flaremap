package com.raddware.flaremap.core.data.onboarding

/** The rules of onboarding's data (ADR 0014), in one place so the Room implementations and the fakes agree. */
public object OnboardingRules {
    /** The text stored as the marker while the person is on [step]. */
    public fun markerOf(step: OnboardingStep): String = step.storedName

    /**
     * Where the app starts: with nobody, onboarding from its first step whatever [marker] says; with someone, the
     * step [marker] names, or the app when there is no marker (`null`). A marker this build does not know starts at
     * the first step. A failed read is not an input: it is a failure, never "nobody".
     */
    public fun start(anyoneExists: Boolean, marker: String?): StartPoint = when {
        !anyoneExists -> StartPoint.Onboarding(OnboardingStep.Name, nobody = true)

        marker == null -> StartPoint.App

        else -> StartPoint.Onboarding(
            resumeAt = OnboardingStep.entries.firstOrNull { markerOf(it) == marker } ?: OnboardingStep.Name,
            nobody = false,
        )
    }

    /**
     * Whether onboarding may delete an illness (S926): an [onboarding] is unfinished, the illness's owner [ownerId]
     * (`null`: no such illness) is [personId], the person being set up (`null`: nobody), and no record names it
     * ([hasRecords], S982). The person was created by this onboarding, because onboarding starts only with nobody, so
     * their illnesses were too.
     */
    public fun canRemove(onboarding: Boolean, ownerId: String?, personId: String?, hasRecords: Boolean): Boolean =
        onboarding && ownerId != null && ownerId == personId && !hasRecords
}
