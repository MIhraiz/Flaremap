package com.raddware.flaremap.feature.settings.impl.stored

import androidx.lifecycle.viewModelScope
import com.raddware.flaremap.core.common.AppDispatchers
import com.raddware.flaremap.core.mvi.StoreConfig
import com.raddware.flaremap.core.mvi.StoreLogic
import com.raddware.flaremap.core.mvi.StoreViewModel
import com.raddware.flaremap.feature.settings.api.SettingsNavigation
import kotlinx.coroutines.launch
import org.koin.core.annotation.KoinViewModel

/** The ViewModel of "What is stored": its Store on the entry's scope, observing the counts (MVI-13, NAV-05). */
@KoinViewModel
internal class StoredViewModel(
    records: StoredRecords,
    navigation: SettingsNavigation,
    config: StoreConfig,
    dispatchers: AppDispatchers,
    val toasts: StoredToasts,
) : StoreViewModel<StoredState, StoredIntent, StoredPartial, Nothing>(
    initialState = StoredState(records.place, records.canExport),
    logic = StoreLogic(StoredProcessor(records, navigation, toasts), StoredReducer, ::storedPolicy),
    config = config,
    main = dispatchers.main,
    startIntents = listOf(StoredIntent.Load),
) {
    init {
        // The toasts this screen has sent end with the ViewModel; their "Try again" is dispatched to this Store.
        addCloseable(toasts)
        viewModelScope.launch(dispatchers.main) { toasts.retries.collect(::dispatch) }
    }
}
