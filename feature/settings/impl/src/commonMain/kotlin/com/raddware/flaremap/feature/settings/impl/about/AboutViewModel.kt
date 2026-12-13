package com.raddware.flaremap.feature.settings.impl.about

import com.raddware.flaremap.core.common.AppDispatchers
import com.raddware.flaremap.core.common.BuildInfo
import com.raddware.flaremap.core.mvi.StoreConfig
import com.raddware.flaremap.core.mvi.StoreLogic
import com.raddware.flaremap.core.mvi.StoreViewModel
import com.raddware.flaremap.feature.settings.api.SettingsNavigation
import org.koin.core.annotation.KoinViewModel

/** About's ViewModel: its Store on the entry's scope, reading the version at start (MVI-13, NAV-05). */
@KoinViewModel
internal class AboutViewModel(
    buildInfo: BuildInfo,
    navigation: SettingsNavigation,
    config: StoreConfig,
    dispatchers: AppDispatchers,
) : StoreViewModel<AboutState, AboutIntent, AboutPartial, Nothing>(
    initialState = AboutState(),
    logic = StoreLogic(AboutProcessor(buildInfo, navigation), AboutReducer, ::aboutPolicy),
    config = config,
    main = dispatchers.main,
    startIntents = listOf(AboutIntent.Load),
)
