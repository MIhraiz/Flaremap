package com.raddware.flaremap.feature.people.impl

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.raddware.flaremap.core.designsystem.AppScaffold
import com.raddware.flaremap.core.toast.Toaster
import com.raddware.flaremap.feature.people.api.PeopleRoute
import com.raddware.flaremap.feature.people.api.PersonEditorRoute
import com.raddware.flaremap.feature.people.api.PersonSwitcherRoute
import com.raddware.flaremap.feature.people.impl.list.PeopleListScreen
import com.raddware.flaremap.feature.people.impl.list.PeopleListViewModel
import com.raddware.flaremap.feature.people.impl.list.SendPeopleListNotice
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

/** Adds this feature's entries; the `:composeApp` host calls it (ADR 0004). */
public fun EntryProviderScope<NavKey>.peopleEntries() {
    entry<PeopleRoute> { PeopleListEntry() }
    entry<PersonEditorRoute> { PeoplePlaceholder() }
    entry<PersonSwitcherRoute> { PeoplePlaceholder() }
}

/**
 * The people list's entry wrapper (DI-02, MVI-14): it owns the ViewModel, shows the screen with its State and sends the
 * list's notice as a toast.
 */
@Composable
private fun PeopleListEntry() {
    val viewModel = koinViewModel<PeopleListViewModel>()
    val state by viewModel.state.collectAsState()
    SendPeopleListNotice(state.notice, koinInject<Toaster>(), viewModel::dispatch)
    PeopleListScreen(state = state, onIntent = viewModel::dispatch)
}

/** Blank until the editor and the switcher land; the list's rows and "Add person" open the editor's. */
@Composable
private fun PeoplePlaceholder() {
    AppScaffold {}
}
