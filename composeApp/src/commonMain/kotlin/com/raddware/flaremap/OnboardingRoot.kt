package com.raddware.flaremap

import com.raddware.flaremap.feature.onboarding.api.OnboardingRoute

/**
 * Shows onboarding alone, with every other stack gone, unless it is shown already: then its entry stays as it is (ADR
 * 0014, decision 4).
 */
internal fun AppNavigator.enterOnboarding() {
    startOver(OnboardingRoute) { it != OnboardingRoute }
}

/**
 * Goes from onboarding to the start destination, and changes nothing when onboarding is not shown (ADR 0014, decision
 * 4). A screen opened right after it is queued behind it, so it opens over the start destination (NAV-04).
 */
internal fun AppNavigator.leaveOnboarding() {
    startOver(StartRoute) { it == OnboardingRoute }
}
