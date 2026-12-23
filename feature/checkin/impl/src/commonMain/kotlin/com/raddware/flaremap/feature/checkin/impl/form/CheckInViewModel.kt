package com.raddware.flaremap.feature.checkin.impl.form

import com.raddware.flaremap.core.common.AppDispatchers
import com.raddware.flaremap.core.mvi.StoreConfig
import com.raddware.flaremap.core.mvi.StoreLogic
import com.raddware.flaremap.core.mvi.StoreViewModel
import com.raddware.flaremap.core.navigation.EditorDrafts
import com.raddware.flaremap.feature.checkin.api.CheckInNavigation
import com.raddware.flaremap.feature.checkin.api.CheckInRoute
import org.koin.core.annotation.InjectedParam
import org.koin.core.annotation.KoinViewModel

/**
 * The check-in's ViewModel for its [route]: its Store on the entry's scope, loading at start (MVI-13, NAV-05). From
 * here until it is cleared it is in the app's [EditorDrafts], so a navigation by the user does not drop a half-filled
 * check-in unasked, half-typed notes included, and does nothing while the save runs (S1129).
 */
@KoinViewModel
internal class CheckInViewModel(
    @InjectedParam route: CheckInRoute,
    source: CheckInSource,
    navigation: CheckInNavigation,
    drafts: EditorDrafts,
    config: StoreConfig,
    dispatchers: AppDispatchers,
) : StoreViewModel<CheckInState, CheckInIntent, CheckInPartial, Nothing>(
    initialState = CheckInState(),
    logic = StoreLogic(CheckInProcessor(route, source, navigation), CheckInReducer, ::checkInPolicy),
    config = config,
    main = dispatchers.main,
    startIntents = listOf(CheckInIntent.Load),
) {
    /**
     * The notes whose field said, when it last reported, that it holds typing [state] does not have yet: kept when it
     * is sent, so a navigation in the same event as the typing is judged with it, and only ever adding to State
     * (S1041).
     */
    private val reportedPending = mutableSetOf<String>()

    init {
        addCloseable(
            drafts.register(route) {
                state.value.let { it.copy(pendingMetrics = it.pendingMetrics + reportedPending).draft }
            },
        )
    }

    /** What the screen sends: [dispatch], with a note field's report of pending typing also kept at once. */
    fun send(intent: CheckInIntent) {
        if (intent is CheckInIntent.InputPending) {
            if (intent.isPending) reportedPending += intent.metricId else reportedPending -= intent.metricId
        }
        dispatch(intent)
    }
}
