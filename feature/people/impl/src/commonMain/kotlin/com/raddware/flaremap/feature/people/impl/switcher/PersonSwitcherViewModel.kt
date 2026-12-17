package com.raddware.flaremap.feature.people.impl.switcher

import com.raddware.flaremap.core.common.AppDispatchers
import com.raddware.flaremap.core.data.people.ActivePerson
import com.raddware.flaremap.core.mvi.StoreConfig
import com.raddware.flaremap.core.mvi.StoreLogic
import com.raddware.flaremap.core.mvi.StoreViewModel
import com.raddware.flaremap.core.toast.Toaster
import com.raddware.flaremap.feature.people.api.PeopleNavigation
import org.koin.core.annotation.KoinViewModel

/**
 * The person switcher's ViewModel: its Store on the entry's scope, observing the people, the active person and today's
 * check-ins at start (MVI-13, NAV-05), and the switcher's [toasts], dismissed when the entry leaves the back stack and
 * the ViewModel is cleared.
 */
@KoinViewModel
internal class PersonSwitcherViewModel(
    source: SwitcherPeopleSource,
    activePerson: ActivePerson,
    navigation: PeopleNavigation,
    config: StoreConfig,
    dispatchers: AppDispatchers,
    toaster: Toaster,
) : StoreViewModel<PersonSwitcherState, PersonSwitcherIntent, PersonSwitcherPartial, Nothing>(
    initialState = PersonSwitcherState(),
    logic = StoreLogic(
        PersonSwitcherProcessor(source, activePerson, navigation),
        PersonSwitcherReducer,
        ::personSwitcherPolicy,
    ),
    config = config,
    main = dispatchers.main,
    startIntents = listOf(PersonSwitcherIntent.Load),
) {
    /** The toasts this switcher has sent; closed with the ViewModel. */
    val toasts: PersonSwitcherToasts = PersonSwitcherToasts(toaster).also(::addCloseable)
}
