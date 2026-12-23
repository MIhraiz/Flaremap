package com.raddware.flaremap.feature.settings.impl.logs

import androidx.lifecycle.viewModelScope
import com.raddware.flaremap.core.common.AppDispatchers
import com.raddware.flaremap.core.data.SettingsStore
import com.raddware.flaremap.core.mvi.StoreConfig
import com.raddware.flaremap.core.mvi.StoreLogic
import com.raddware.flaremap.core.mvi.StoreViewModel
import com.raddware.flaremap.feature.settings.api.SettingsNavigation
import kotlinx.coroutines.launch
import org.koin.core.annotation.KoinViewModel

/** The ViewModel of Logs and reports: its Store on the entry's scope, observing the setting (MVI-13, NAV-05). */
@KoinViewModel
internal class LogsViewModel(
    records: LogRecords,
    settings: SettingsStore,
    navigation: SettingsNavigation,
    config: StoreConfig,
    dispatchers: AppDispatchers,
    val toasts: LogsToasts,
) : StoreViewModel<LogsState, LogsIntent, LogsPartial, Nothing>(
    initialState = LogsState(records.canShare),
    logic = StoreLogic(LogsProcessor(records, settings, navigation, toasts), LogsReducer, ::logsPolicy),
    config = config,
    main = dispatchers.main,
    startIntents = listOf(LogsIntent.Load),
) {
    init {
        // The toasts this screen has sent end with the ViewModel; their "Try again" is dispatched to this Store.
        addCloseable(toasts)
        viewModelScope.launch(dispatchers.main) { toasts.retries.collect(::dispatch) }
    }
}
