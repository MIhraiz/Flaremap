package com.raddware.flaremap.feature.people.impl.editor

import com.raddware.flaremap.core.common.AppDispatchers
import com.raddware.flaremap.core.data.people.PersonRepository
import com.raddware.flaremap.core.mvi.StoreConfig
import com.raddware.flaremap.core.mvi.StoreLogic
import com.raddware.flaremap.core.mvi.StoreViewModel
import com.raddware.flaremap.core.navigation.EditorDrafts
import com.raddware.flaremap.feature.people.api.PeopleNavigation
import com.raddware.flaremap.feature.people.api.PersonEditorRoute
import org.koin.core.annotation.InjectedParam
import org.koin.core.annotation.KoinViewModel

/**
 * The person editor's ViewModel for the [route]'s person (a new one when it has none): its Store on the entry's scope,
 * loading at start (MVI-13, NAV-05). The route is the injected value, so a missing id needs no null in Koin. From here
 * until it is cleared it is in the app's [EditorDrafts], so a navigation by the user does not drop unsaved changes
 * unasked, half-typed text included (owner, 2026-12-22: "Yes, ask there too").
 */
@KoinViewModel
internal class PersonEditorViewModel(
    @InjectedParam route: PersonEditorRoute,
    people: PersonRepository,
    navigation: PeopleNavigation,
    drafts: EditorDrafts,
    config: StoreConfig,
    dispatchers: AppDispatchers,
) : StoreViewModel<PersonEditorState, PersonEditorIntent, PersonEditorPartial, Nothing>(
    initialState = PersonEditorState(personId = route.personId),
    logic = StoreLogic(
        PersonEditorProcessor(route, people, navigation),
        PersonEditorReducer,
        ::personEditorPolicy,
    ),
    config = config,
    main = dispatchers.main,
    startIntents = listOf(PersonEditorIntent.Load),
) {
    /**
     * Whether the name field said, when it last reported, that it holds typing [state] does not have yet: set when it
     * is sent, so a navigation in the same event as the typing is judged with it, and only ever adding to State
     * (S1041).
     */
    private var reportedPending = false

    init {
        addCloseable(
            drafts.register(route) {
                state.value.let { it.copy(hasPendingInput = it.hasPendingInput || reportedPending).draft }
            },
        )
    }

    /** What the screen sends: [dispatch], with the name field's report of pending typing also kept at once. */
    fun send(intent: PersonEditorIntent) {
        if (intent is PersonEditorIntent.InputPending) reportedPending = intent.isPending
        dispatch(intent)
    }
}
