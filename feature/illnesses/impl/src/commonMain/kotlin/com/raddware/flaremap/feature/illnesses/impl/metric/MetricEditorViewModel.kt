package com.raddware.flaremap.feature.illnesses.impl.metric

import com.raddware.flaremap.core.common.AppDispatchers
import com.raddware.flaremap.core.mvi.StoreConfig
import com.raddware.flaremap.core.mvi.StoreLogic
import com.raddware.flaremap.core.mvi.StoreViewModel
import com.raddware.flaremap.feature.illnesses.api.IllnessesNavigation
import com.raddware.flaremap.feature.illnesses.api.MetricEditorRoute
import com.raddware.flaremap.feature.illnesses.impl.editor.MetricHandBack
import org.koin.core.annotation.InjectedParam
import org.koin.core.annotation.KoinViewModel

/** The metric editor's Store on the entry's scope, for the [route]'s request (MVI-13, NAV-05). */
@KoinViewModel
internal class MetricEditorViewModel(
    @InjectedParam route: MetricEditorRoute,
    handBack: MetricHandBack,
    navigation: IllnessesNavigation,
    config: StoreConfig,
    dispatchers: AppDispatchers,
) : StoreViewModel<MetricEditorState, MetricEditorIntent, MetricEditorPartial, Nothing>(
    initialState = MetricEditorState(),
    logic = StoreLogic(
        MetricEditorProcessor(route.requestKey, handBack, navigation),
        MetricEditorReducer,
        ::metricEditorPolicy,
    ),
    config = config,
    main = dispatchers.main,
    startIntents = listOf(MetricEditorIntent.Load),
)
