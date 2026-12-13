package com.raddware.flaremap.feature.illnesses.impl.list

import com.raddware.flaremap.core.common.AppDispatchers
import com.raddware.flaremap.core.mvi.StoreConfig
import com.raddware.flaremap.core.mvi.StoreLogic
import com.raddware.flaremap.core.mvi.StoreViewModel
import com.raddware.flaremap.core.toast.Toaster
import com.raddware.flaremap.feature.illnesses.api.IllnessesNavigation
import org.koin.core.annotation.KoinViewModel

/**
 * The list's ViewModel: its Store on the entry's scope, loading the rows and following the open illness at start
 * (MVI-13, NAV-05), and the list's [toasts], dismissed when the entry leaves the back stack and the ViewModel is
 * cleared.
 */
@KoinViewModel
internal class IllnessesViewModel(
    source: IllnessRowsSource,
    navigation: IllnessesNavigation,
    config: StoreConfig,
    dispatchers: AppDispatchers,
    toaster: Toaster,
) : StoreViewModel<IllnessesState, IllnessesIntent, IllnessesPartial, Nothing>(
    initialState = IllnessesState(),
    logic = StoreLogic(IllnessesProcessor(source, navigation), IllnessesReducer, ::illnessesPolicy),
    config = config,
    main = dispatchers.main,
    startIntents = listOf(IllnessesIntent.Load, IllnessesIntent.ObserveOpenIllness),
) {
    /** The toasts this list has sent; closed with the ViewModel. */
    val toasts: IllnessesToasts = IllnessesToasts(toaster).also(::addCloseable)
}
