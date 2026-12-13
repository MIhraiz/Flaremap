package com.raddware.flaremap.feature.people.impl.editor

import com.raddware.flaremap.core.common.AppDispatchers
import com.raddware.flaremap.core.data.people.PersonRepository
import com.raddware.flaremap.core.mvi.StoreConfig
import com.raddware.flaremap.core.mvi.StoreLogic
import com.raddware.flaremap.core.mvi.StoreViewModel
import com.raddware.flaremap.feature.people.api.PeopleNavigation
import com.raddware.flaremap.feature.people.api.PersonEditorRoute
import org.koin.core.annotation.InjectedParam
import org.koin.core.annotation.KoinViewModel

/**
 * The person editor's ViewModel for the [route]'s person (a new one when it has none): its Store on the entry's scope,
 * loading at start (MVI-13, NAV-05). The route is the injected value, so a missing id needs no null in Koin.
 */
@KoinViewModel
internal class PersonEditorViewModel(
    @InjectedParam route: PersonEditorRoute,
    people: PersonRepository,
    navigation: PeopleNavigation,
    config: StoreConfig,
    dispatchers: AppDispatchers,
) : StoreViewModel<PersonEditorState, PersonEditorIntent, PersonEditorPartial, Nothing>(
    initialState = PersonEditorState(personId = route.personId),
    logic = StoreLogic(
        PersonEditorProcessor(route.personId, people, navigation),
        PersonEditorReducer,
        ::personEditorPolicy,
    ),
    config = config,
    main = dispatchers.main,
    startIntents = listOf(PersonEditorIntent.Load),
)
