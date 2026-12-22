package com.raddware.flaremap.feature.illnesses.impl.metric

import com.raddware.flaremap.core.common.AppDispatchers
import com.raddware.flaremap.core.mvi.StoreConfig
import com.raddware.flaremap.core.mvi.StoreLogic
import com.raddware.flaremap.core.mvi.StoreViewModel
import com.raddware.flaremap.core.navigation.EditorDrafts
import com.raddware.flaremap.feature.illnesses.api.IllnessesNavigation
import com.raddware.flaremap.feature.illnesses.api.MetricEditorRoute
import com.raddware.flaremap.feature.illnesses.impl.editor.MetricHandBack
import org.koin.core.annotation.InjectedParam
import org.koin.core.annotation.KoinViewModel

/**
 * The metric editor's Store on the entry's scope, for the [route]'s request (MVI-13, NAV-05). From here until it is
 * cleared it is in the app's [EditorDrafts], so a navigation by the user does not drop a half-filled metric unasked
 * (owner, 2026-12-22, S994).
 */
@KoinViewModel
internal class MetricEditorViewModel(
    @InjectedParam route: MetricEditorRoute,
    handBack: MetricHandBack,
    navigation: IllnessesNavigation,
    drafts: EditorDrafts,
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
) {
    /**
     * Whether a field said, when it last reported, that it holds typing [state] does not have yet: set when it is
     * sent, so a navigation in the same event as the typing is judged with it, and only ever adding to State (S1041).
     */
    private var reportedPending = false

    init {
        addCloseable(
            drafts.register(route) {
                state.value.let { it.copy(hasPendingInput = it.hasPendingInput || reportedPending).draft }
            },
        )
    }

    /** What the screen sends: [dispatch], with a field's report of pending typing also kept at once. */
    fun send(intent: MetricEditorIntent) {
        if (intent is MetricEditorIntent.InputPending) reportedPending = intent.isPending
        dispatch(intent)
    }
}
