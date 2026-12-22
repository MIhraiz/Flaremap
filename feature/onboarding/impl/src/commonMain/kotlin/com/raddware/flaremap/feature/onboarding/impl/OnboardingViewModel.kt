package com.raddware.flaremap.feature.onboarding.impl

import androidx.lifecycle.viewModelScope
import com.raddware.flaremap.core.common.AppDispatchers
import com.raddware.flaremap.core.mvi.StoreConfig
import com.raddware.flaremap.core.mvi.StoreLogic
import com.raddware.flaremap.core.mvi.StoreViewModel
import com.raddware.flaremap.feature.onboarding.api.OnboardingNavigation
import kotlinx.coroutines.launch
import org.koin.core.annotation.KoinViewModel

/** Onboarding's ViewModel: its Store on the entry's scope, reading where onboarding is (MVI-13, NAV-05). */
@KoinViewModel
internal class OnboardingViewModel(
    work: OnboardingWork,
    steps: OnboardingStepWorks,
    navigation: OnboardingNavigation,
    config: StoreConfig,
    dispatchers: AppDispatchers,
    val toasts: OnboardingToasts,
) : StoreViewModel<OnboardingState, OnboardingIntent, OnboardingPartial, Nothing>(
    initialState = OnboardingState(),
    logic = StoreLogic(OnboardingProcessor(work, steps, navigation, toasts), OnboardingReducer, ::onboardingPolicy),
    config = config,
    main = dispatchers.main,
    startIntents = listOf(OnboardingIntent.Load),
) {
    init {
        // The toasts this screen has sent end with the ViewModel; their "Try again" is dispatched to this Store.
        addCloseable(toasts)
        viewModelScope.launch(dispatchers.main) { toasts.retries.collect(::dispatch) }
    }
}
