package com.raddware.flaremap.feature.illnesses.impl.editor

import com.raddware.flaremap.core.common.AppDispatchers
import com.raddware.flaremap.core.mvi.StoreConfig
import com.raddware.flaremap.core.mvi.StoreLogic
import com.raddware.flaremap.core.mvi.StoreViewModel
import com.raddware.flaremap.feature.illnesses.api.IllnessEditorRoute
import com.raddware.flaremap.feature.illnesses.api.IllnessesNavigation
import org.koin.core.annotation.InjectedParam
import org.koin.core.annotation.KoinViewModel

/** The editor's key in the [MetricHandBack] and the Processor that uses it, made once so both share the key. */
internal class EditorSession(val key: String, val processor: IllnessEditorProcessor)

/**
 * The illness editor's Store on the entry's scope, loading and watching the metric editor's answers at start (MVI-13,
 * NAV-05). When it is cleared it ends its requests in the [handBack], so none outlives the editor. It is a base class
 * so the [session] is made once, before the Store, and still reachable for that (the ViewModel itself has the injected
 * parameters only).
 */
internal open class IllnessEditorStore(
    route: IllnessEditorRoute,
    handBack: MetricHandBack,
    config: StoreConfig,
    dispatchers: AppDispatchers,
    session: EditorSession,
) : StoreViewModel<IllnessEditorState, IllnessEditorIntent, IllnessEditorPartial, Nothing>(
    initialState = IllnessEditorState(illnessId = route.illnessId),
    logic = StoreLogic(session.processor, IllnessEditorReducer, ::illnessEditorPolicy),
    config = config,
    main = dispatchers.main,
    startIntents = listOf(IllnessEditorIntent.Load, IllnessEditorIntent.WatchMetrics),
) {
    init {
        addCloseable(AutoCloseable { handBack.clear(session.key) })
    }
}

/**
 * The illness editor's ViewModel for the [route]: a saved illness, a template, or blank. The route is the injected
 * value, so a missing id needs no null in Koin.
 */
@KoinViewModel
internal class IllnessEditorViewModel(
    @InjectedParam route: IllnessEditorRoute,
    source: IllnessEditorSource,
    handBack: MetricHandBack,
    navigation: IllnessesNavigation,
    config: StoreConfig,
    dispatchers: AppDispatchers,
) : IllnessEditorStore(route, handBack, config, dispatchers, newSession(route, source, handBack, navigation))

private fun newSession(
    route: IllnessEditorRoute,
    source: IllnessEditorSource,
    handBack: MetricHandBack,
    navigation: IllnessesNavigation,
): EditorSession {
    val key = handBack.newEditor()
    return EditorSession(key, IllnessEditorProcessor(route, key, source, handBack, navigation))
}
