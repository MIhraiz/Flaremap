package com.raddware.flaremap

import com.raddware.flaremap.feature.illnesses.api.IllnessEditorRoute
import com.raddware.flaremap.feature.onboarding.api.OnboardingNavigation
import org.koin.core.annotation.Single

/** Where this feature's wishes lead; Koin binds it to [OnboardingNavigation] (NAV-02, ADR 0005). */
@Single
internal class AppOnboardingNavigation(
    private val navigator: AppNavigator,
    private val illnesses: AppIllnessesNavigation,
) : OnboardingNavigation {
    /**
     * Leaves onboarding for the start destination with, for [otherIllnessId], that illness's editor over it, in one
     * change (ADR 0014, decision 4; S907). It runs only while onboarding is shown, so a second call, before or after
     * the editor has closed, changes nothing (NAV-04). The editor takes its number from the illnesses' navigation, as
     * every illness editor does.
     */
    override fun finish(otherIllnessId: String?) {
        val editor = otherIllnessId?.let { IllnessEditorRoute(illnessId = it, opening = illnesses.openings.next()) }
        navigator.leaveOnboarding(opening = editor)
    }
}
