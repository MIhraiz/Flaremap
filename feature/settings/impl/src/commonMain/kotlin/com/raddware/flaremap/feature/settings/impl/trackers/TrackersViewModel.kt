package com.raddware.flaremap.feature.settings.impl.trackers

import androidx.lifecycle.viewModelScope
import com.raddware.flaremap.core.common.AppDispatchers
import com.raddware.flaremap.core.data.trackers.TrackerRepository
import com.raddware.flaremap.core.mvi.StoreConfig
import com.raddware.flaremap.core.mvi.StoreLogic
import com.raddware.flaremap.core.mvi.StoreViewModel
import com.raddware.flaremap.feature.settings.api.SettingsNavigation
import kotlinx.coroutines.launch
import org.koin.core.annotation.KoinViewModel

/** Trackers' ViewModel: its Store on the entry's scope, observing the active person's switches (MVI-13, NAV-05). */
@KoinViewModel
internal class TrackersViewModel(
    switches: TrackerSwitches,
    trackers: TrackerRepository,
    navigation: SettingsNavigation,
    config: StoreConfig,
    dispatchers: AppDispatchers,
    val toasts: TrackersToasts,
) : StoreViewModel<TrackersState, TrackersIntent, TrackersPartial, Nothing>(
    initialState = TrackersState(),
    logic = StoreLogic(
        TrackersProcessor(switches, trackers, navigation, toasts),
        TrackersReducer,
        ::trackersPolicy,
    ),
    config = config,
    main = dispatchers.main,
    startIntents = listOf(TrackersIntent.Load),
) {
    init {
        // The toasts this screen has sent end with the ViewModel; their "Try again" is dispatched to this Store.
        addCloseable(toasts)
        viewModelScope.launch(dispatchers.main) { toasts.retries.collect(::dispatch) }
    }
}
