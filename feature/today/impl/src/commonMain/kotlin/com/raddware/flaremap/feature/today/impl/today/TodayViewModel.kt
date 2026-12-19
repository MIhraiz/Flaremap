package com.raddware.flaremap.feature.today.impl.today

import com.raddware.flaremap.core.common.AppDispatchers
import com.raddware.flaremap.core.data.people.ActivePerson
import com.raddware.flaremap.core.mvi.StoreConfig
import com.raddware.flaremap.core.mvi.StoreLogic
import com.raddware.flaremap.core.mvi.StoreViewModel
import com.raddware.flaremap.core.toast.Toaster
import com.raddware.flaremap.feature.today.api.TodayNavigation
import org.koin.core.annotation.KoinViewModel

/**
 * Today's ViewModel: its Store on the entry's scope, observing the active person at start (MVI-13, NAV-05), and its
 * [toasts], dismissed when the entry leaves the back stack and the ViewModel is cleared.
 */
@KoinViewModel
internal class TodayViewModel(
    activePerson: ActivePerson,
    navigation: TodayNavigation,
    config: StoreConfig,
    dispatchers: AppDispatchers,
    toaster: Toaster,
) : StoreViewModel<TodayState, TodayIntent, TodayPartial, Nothing>(
    initialState = TodayState(),
    logic = StoreLogic(TodayProcessor(activePerson, navigation), TodayReducer, ::todayPolicy),
    config = config,
    main = dispatchers.main,
    startIntents = listOf(TodayIntent.Load),
) {
    /** The toasts Today has sent; closed with the ViewModel. */
    val toasts: TodayToasts = TodayToasts(toaster).also(::addCloseable)
}
