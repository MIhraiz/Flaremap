package com.raddware.flaremap.feature.illnesses.impl.editor

import com.raddware.flaremap.core.common.AppDispatchers
import com.raddware.flaremap.core.mvi.StoreConfig
import com.raddware.flaremap.core.mvi.StoreLogic
import com.raddware.flaremap.core.mvi.StoreViewModel
import com.raddware.flaremap.core.navigation.EditorDrafts
import com.raddware.flaremap.feature.illnesses.api.IllnessEditorRoute
import com.raddware.flaremap.feature.illnesses.api.IllnessesNavigation
import org.koin.core.annotation.Factory
import org.koin.core.annotation.InjectedParam
import org.koin.core.annotation.KoinViewModel

/** What joins an editor to the rest of the app: the metric editor's [handBack], its [navigation] and the [drafts]. */
@Factory
internal class EditorLinks(val handBack: MetricHandBack, val navigation: IllnessesNavigation, val drafts: EditorDrafts)

/** The editor's key in the hand-back of its [links] and the Processor that uses it, made once so both share the key. */
internal class EditorSession(val key: String, val links: EditorLinks, val processor: IllnessEditorProcessor)

/**
 * The illness editor's Store on the entry's scope, loading and watching the metric editor's answers at start (MVI-13,
 * NAV-05). From here until it is cleared it is in the app's [EditorDrafts], so the user is asked before a navigation
 * drops its changes (ADR 0004, amendment of 2026-12-20). When it is cleared it ends its requests in the
 * [MetricHandBack] too, so none outlives the editor. It is a base class so the [session] is made once, before the
 * Store, and still reachable for that (the ViewModel itself has the injected parameters only).
 */
internal open class IllnessEditorStore(
    route: IllnessEditorRoute,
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
    /**
     * Whether the name field said, when it last reported, that it holds typing [state] does not have yet. A report
     * reaches State two turns of the main queue after it is sent, so a Back or Escape in the same event as the typing
     * would be judged without it; this is set when it is sent, and only ever adds to what State says (S999).
     */
    private var reportedPending = false

    init {
        addCloseable(AutoCloseable { session.links.handBack.clear(session.key) })
        addCloseable(
            session.links.drafts.register(route) {
                state.value.let { it.copy(hasPendingInput = it.hasPendingInput || reportedPending).draft }
            },
        )
    }

    /** What the screen sends: [dispatch], with the field's report of pending typing also kept at once. */
    fun send(intent: IllnessEditorIntent) {
        if (intent is IllnessEditorIntent.InputPending) reportedPending = intent.isPending
        dispatch(intent)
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
    links: EditorLinks,
    config: StoreConfig,
    dispatchers: AppDispatchers,
) : IllnessEditorStore(route, config, dispatchers, newSession(route, source, links))

private fun newSession(route: IllnessEditorRoute, source: IllnessEditorSource, links: EditorLinks): EditorSession {
    val key = links.handBack.newEditor()
    val processor = IllnessEditorProcessor(route, key, source, links.handBack, links.navigation)
    return EditorSession(key, links, processor)
}
