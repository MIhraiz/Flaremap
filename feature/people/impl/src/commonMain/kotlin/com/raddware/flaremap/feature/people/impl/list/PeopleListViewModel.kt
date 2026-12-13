package com.raddware.flaremap.feature.people.impl.list

import com.raddware.flaremap.core.common.AppDispatchers
import com.raddware.flaremap.core.data.people.PersonRepository
import com.raddware.flaremap.core.mvi.StoreConfig
import com.raddware.flaremap.core.mvi.StoreLogic
import com.raddware.flaremap.core.mvi.StoreViewModel
import com.raddware.flaremap.core.toast.Toaster
import com.raddware.flaremap.feature.people.api.PeopleNavigation
import org.koin.core.annotation.KoinViewModel

/**
 * The people list's ViewModel: its Store on the entry's scope, observing the people at start (MVI-13, NAV-05), and the
 * list's [toasts], dismissed when the entry leaves the back stack and the ViewModel is cleared.
 */
@KoinViewModel
internal class PeopleListViewModel(
    people: PersonRepository,
    navigation: PeopleNavigation,
    config: StoreConfig,
    dispatchers: AppDispatchers,
    toaster: Toaster,
) : StoreViewModel<PeopleListState, PeopleListIntent, PeopleListPartial, Nothing>(
    initialState = PeopleListState(),
    logic = StoreLogic(PeopleListProcessor(people, navigation), PeopleListReducer, ::peopleListPolicy),
    config = config,
    main = dispatchers.main,
    startIntents = listOf(PeopleListIntent.Load),
) {
    /** The toasts this list has sent; closed with the ViewModel. */
    val toasts: PeopleListToasts = PeopleListToasts(toaster).also(::addCloseable)
}
