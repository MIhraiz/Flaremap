package com.raddware.flaremap.feature.demodetail.impl

import com.raddware.flaremap.core.common.AppDispatchers
import com.raddware.flaremap.core.mvi.StoreConfig
import com.raddware.flaremap.core.mvi.StoreLogic
import com.raddware.flaremap.core.mvi.StoreViewModel
import com.raddware.flaremap.feature.demodetail.api.DemoDetailNavigation
import org.koin.core.annotation.InjectedParam
import org.koin.core.annotation.KoinViewModel

/** The detail's ViewModel for the route's [itemId]: its Store on the entry's scope, loading at start (MVI-13). */
@KoinViewModel
internal class DemoDetailViewModel(
    @InjectedParam itemId: String,
    source: DemoDetailSource,
    navigation: DemoDetailNavigation,
    config: StoreConfig,
    dispatchers: AppDispatchers,
) : StoreViewModel<DemoDetailState, DemoDetailIntent, DemoDetailPartial, DemoDetailEffect>(
    initialState = DemoDetailState(itemId),
    logic = StoreLogic(DemoDetailProcessor(source, navigation), DemoDetailReducer, ::demoDetailPolicy),
    config = config,
    main = dispatchers.main,
    startIntents = listOf(DemoDetailIntent.Load),
)
