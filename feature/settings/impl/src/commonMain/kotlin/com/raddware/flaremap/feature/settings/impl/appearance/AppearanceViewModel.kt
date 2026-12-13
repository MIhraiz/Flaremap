package com.raddware.flaremap.feature.settings.impl.appearance

import androidx.lifecycle.viewModelScope
import com.raddware.flaremap.core.common.AppDispatchers
import com.raddware.flaremap.core.data.SettingsStore
import com.raddware.flaremap.core.mvi.StoreConfig
import com.raddware.flaremap.core.mvi.StoreLogic
import com.raddware.flaremap.core.mvi.StoreViewModel
import com.raddware.flaremap.feature.settings.api.SettingsNavigation
import kotlinx.coroutines.launch
import org.koin.core.annotation.KoinViewModel

/** Appearance's ViewModel: its Store on the entry's scope, observing the stored choices at start (MVI-13, NAV-05). */
@KoinViewModel
internal class AppearanceViewModel(
    settings: SettingsStore,
    navigation: SettingsNavigation,
    config: StoreConfig,
    dispatchers: AppDispatchers,
    val toasts: AppearanceToasts,
) : StoreViewModel<AppearanceState, AppearanceIntent, AppearancePartial, Nothing>(
    initialState = AppearanceState(),
    logic = StoreLogic(AppearanceProcessor(settings, navigation, toasts), AppearanceReducer, ::appearancePolicy),
    config = config,
    main = dispatchers.main,
    startIntents = listOf(AppearanceIntent.Load),
) {
    init {
        // The toasts this screen has sent end with the ViewModel; their "Try again" is dispatched to this Store.
        addCloseable(toasts)
        viewModelScope.launch(dispatchers.main) { toasts.retries.collect(::dispatch) }
    }
}
