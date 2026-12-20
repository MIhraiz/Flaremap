package com.raddware.flaremap.feature.onboarding.impl

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.raddware.flaremap.core.designsystem.AppScaffold
import com.raddware.flaremap.feature.onboarding.api.OnboardingRoute

/** Adds this feature's entries; the `:composeApp` host calls it (ADR 0004). */
public fun EntryProviderScope<NavKey>.onboardingEntries() {
    entry<OnboardingRoute> { OnboardingPlaceholder() }
}

/**
 * Stage 5 of ADR 0014 replaces this with the screens, whose Store reads the step to resume at from
 * `OnboardingProgress.observeStart`. The app already shows it while nobody exists or onboarding is unfinished, with no
 * way on, so stage 4 reaches `main` only together with stage 5.
 */
@Composable
private fun OnboardingPlaceholder() {
    AppScaffold {}
}
