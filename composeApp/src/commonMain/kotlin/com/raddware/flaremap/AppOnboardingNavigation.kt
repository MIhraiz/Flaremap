package com.raddware.flaremap

import com.raddware.flaremap.feature.onboarding.api.OnboardingNavigation
import org.koin.core.annotation.Single

/** Where this feature's wishes lead; Koin binds it to [OnboardingNavigation] (NAV-02, ADR 0005). */
@Single
internal class AppOnboardingNavigation : OnboardingNavigation
