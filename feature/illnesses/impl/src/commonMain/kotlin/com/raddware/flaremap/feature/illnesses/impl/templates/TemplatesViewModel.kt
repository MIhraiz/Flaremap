package com.raddware.flaremap.feature.illnesses.impl.templates

import com.raddware.flaremap.core.common.AppDispatchers
import com.raddware.flaremap.core.mvi.StoreConfig
import com.raddware.flaremap.core.mvi.StoreLogic
import com.raddware.flaremap.core.mvi.StoreViewModel
import com.raddware.flaremap.core.toast.Toaster
import com.raddware.flaremap.feature.illnesses.api.IllnessesNavigation
import org.koin.core.annotation.KoinViewModel

/**
 * The templates screen's ViewModel: its Store on the entry's scope, loading the templates at start (MVI-13, NAV-05),
 * and the screen's [toasts], dismissed when the entry leaves the back stack and the ViewModel is cleared.
 */
@KoinViewModel
internal class TemplatesViewModel(
    source: TemplatesSource,
    navigation: IllnessesNavigation,
    config: StoreConfig,
    dispatchers: AppDispatchers,
    toaster: Toaster,
) : StoreViewModel<TemplatesState, TemplatesIntent, TemplatesPartial, Nothing>(
    initialState = TemplatesState(),
    logic = StoreLogic(TemplatesProcessor(source, navigation), TemplatesReducer, ::templatesPolicy),
    config = config,
    main = dispatchers.main,
    startIntents = listOf<TemplatesIntent>(TemplatesIntent.Load),
) {
    /** The toasts this screen has sent; closed with the ViewModel. */
    val toasts: TemplatesToasts = TemplatesToasts(toaster).also(::addCloseable)
}
