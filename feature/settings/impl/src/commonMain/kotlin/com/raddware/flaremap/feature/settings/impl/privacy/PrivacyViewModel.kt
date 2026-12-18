package com.raddware.flaremap.feature.settings.impl.privacy

import androidx.lifecycle.viewModelScope
import com.raddware.flaremap.core.common.AppDispatchers
import com.raddware.flaremap.core.mvi.StoreConfig
import com.raddware.flaremap.core.mvi.StoreLogic
import com.raddware.flaremap.core.mvi.StoreViewModel
import com.raddware.flaremap.feature.settings.api.SettingsNavigation
import kotlinx.coroutines.launch
import org.koin.core.annotation.KoinViewModel

/** Privacy's ViewModel: its Store on the entry's scope, observing the settings and the people (MVI-13, NAV-05). */
@KoinViewModel
internal class PrivacyViewModel(
    settings: PrivacySettings,
    unlock: PrivacyUnlock,
    navigation: SettingsNavigation,
    config: StoreConfig,
    dispatchers: AppDispatchers,
    val toasts: PrivacyToasts,
) : StoreViewModel<PrivacyState, PrivacyIntent, PrivacyPartial, Nothing>(
    initialState = PrivacyState(),
    logic = StoreLogic(
        PrivacyProcessor(settings, unlock, navigation, toasts),
        PrivacyReducer,
        ::privacyPolicy,
    ),
    config = config,
    main = dispatchers.main,
    startIntents = listOf(PrivacyIntent.Load),
) {
    init {
        // The toasts this screen has sent end with the ViewModel; their "Try again" is dispatched to this Store.
        addCloseable(toasts)
        viewModelScope.launch(dispatchers.main) { toasts.retries.collect(::dispatch) }
    }
}
