package com.raddware.flaremap

import androidx.navigation3.runtime.NavKey
import com.raddware.flaremap.feature.onboarding.api.OnboardingRoute

/**
 * Shows onboarding alone, with every other stack gone, unless it is shown already: then its entry stays as it is (ADR
 * 0014, decision 4).
 */
internal fun AppNavigator.enterOnboarding() {
    startOver(OnboardingRoute) { it != OnboardingRoute }
}

/**
 * Goes from onboarding to the start destination, with [opening] over it, and changes nothing when onboarding is not
 * shown (ADR 0014, decision 4): [opening] is opened only by the leave itself, never by a later call.
 */
internal fun AppNavigator.leaveOnboarding(opening: NavKey? = null) {
    startOver(StartRoute, above = listOfNotNull(opening)) { it == OnboardingRoute }
}
