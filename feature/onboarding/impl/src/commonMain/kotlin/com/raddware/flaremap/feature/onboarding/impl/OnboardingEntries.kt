package com.raddware.flaremap.feature.onboarding.impl

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.raddware.flaremap.feature.onboarding.api.OnboardingRoute
import org.koin.compose.viewmodel.koinViewModel

/** Adds this feature's entries; the `:composeApp` host calls it (ADR 0004). */
public fun EntryProviderScope<NavKey>.onboardingEntries() {
    entry<OnboardingRoute> { OnboardingEntry() }
}

/** Onboarding's entry wrapper (DI-02, MVI-14): it owns the ViewModel and shows the screen. */
@Composable
private fun OnboardingEntry() {
    val viewModel = koinViewModel<OnboardingViewModel>()
    val state by viewModel.state.collectAsState()
    OnboardingScreen(state = state, onIntent = viewModel::dispatch)
}
