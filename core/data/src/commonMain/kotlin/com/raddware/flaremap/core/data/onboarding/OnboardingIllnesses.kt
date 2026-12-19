package com.raddware.flaremap.core.data.onboarding

import com.raddware.flaremap.core.common.Outcome

/**
 * The one way an illness is deleted: onboarding takes back one it made, when it is unticked after its step was saved
 * (SPEC A2; S926). Everywhere else an illness is only archived.
 */
public interface OnboardingIllnesses {
    /**
     * Deletes the illness and its metrics if this onboarding created it and no record names it: onboarding is not
     * finished, and the illness belongs to the active person, who is the one being set up
     * ([OnboardingRules.canRemove]). A record is a check-in entry, flare mode, an episode, "Not a flare" days, a link
     * to a treatment, a night that gives the illness as the reason for waking, or its changed flare settings (S982).
     * Anything else, an unknown id too, is `AppError.Invalid` and nothing changes. It is checked in the same
     * transaction as the delete, and finishes even if the caller is cancelled (MVI-11).
     */
    public suspend fun remove(illnessId: String): Outcome<Unit>
}
