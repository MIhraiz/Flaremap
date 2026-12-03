package com.raddware.flaremap.feature.demo.impl.list

import com.raddware.flaremap.core.common.AppDispatchers
import com.raddware.flaremap.core.mvi.StoreConfig
import com.raddware.flaremap.core.mvi.StoreLogic
import com.raddware.flaremap.core.mvi.StoreViewModel
import com.raddware.flaremap.feature.demo.api.DemoNavigation
import org.koin.core.annotation.KoinViewModel

/** The list's ViewModel: its Store on the entry's scope, loading the items and following the open item at start
 * (MVI-13, NAV-05). */
@KoinViewModel
internal class DemoListViewModel(
    source: DemoItemSource,
    navigation: DemoNavigation,
    config: StoreConfig,
    dispatchers: AppDispatchers,
) : StoreViewModel<DemoListState, DemoListIntent, DemoListPartial, Nothing>(
    initialState = DemoListState(),
    logic = StoreLogic(DemoListProcessor(source, navigation), DemoListReducer, ::demoListPolicy),
    config = config,
    main = dispatchers.main,
    startIntents = listOf(DemoListIntent.Load, DemoListIntent.ObserveOpenItem),
)
