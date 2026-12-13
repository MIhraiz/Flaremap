package com.raddware.flaremap.feature.settings.impl.list

import androidx.lifecycle.viewModelScope
import com.raddware.flaremap.core.common.AppDispatchers
import com.raddware.flaremap.core.data.SettingsStore
import com.raddware.flaremap.core.mvi.StoreConfig
import com.raddware.flaremap.core.mvi.StoreLogic
import com.raddware.flaremap.core.mvi.StoreViewModel
import com.raddware.flaremap.core.platform.Haptics
import com.raddware.flaremap.feature.settings.api.SettingsNavigation
import kotlinx.coroutines.launch
import org.koin.core.annotation.KoinViewModel

/**
 * The Settings list's ViewModel: its Store on the entry's scope, observing the stored settings and the open section at
 * start (MVI-13, NAV-05). Whether the device has haptics is known at once, so the switch is never shown and then taken
 * away (ARCH-02).
 */
@KoinViewModel
internal class SettingsListViewModel(
    settings: SettingsStore,
    haptics: Haptics,
    navigation: SettingsNavigation,
    config: StoreConfig,
    dispatchers: AppDispatchers,
    val toasts: SettingsListToasts,
) : StoreViewModel<SettingsListState, SettingsListIntent, SettingsListPartial, Nothing>(
    initialState = SettingsListState(hapticsAvailable = haptics.isAvailable),
    logic = StoreLogic(SettingsListProcessor(settings, navigation, toasts), SettingsListReducer, ::settingsListPolicy),
    config = config,
    main = dispatchers.main,
    startIntents = listOf(SettingsListIntent.Load, SettingsListIntent.WatchSection),
) {
    init {
        // The toasts this screen has sent end with the ViewModel; their "Try again" is dispatched to this Store.
        addCloseable(toasts)
        viewModelScope.launch(dispatchers.main) { toasts.retries.collect(::dispatch) }
    }
}
