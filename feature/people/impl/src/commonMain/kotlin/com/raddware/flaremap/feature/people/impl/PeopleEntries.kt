package com.raddware.flaremap.feature.people.impl

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.raddware.flaremap.core.designsystem.AppMenuAnchor
import com.raddware.flaremap.core.designsystem.AppModalRole
import com.raddware.flaremap.feature.people.api.PeopleRoute
import com.raddware.flaremap.feature.people.api.PersonEditorRoute
import com.raddware.flaremap.feature.people.api.PersonSwitcherRoute
import com.raddware.flaremap.feature.people.impl.editor.PersonEditorScreen
import com.raddware.flaremap.feature.people.impl.editor.PersonEditorViewModel
import com.raddware.flaremap.feature.people.impl.list.PeopleListScreen
import com.raddware.flaremap.feature.people.impl.list.PeopleListViewModel
import com.raddware.flaremap.feature.people.impl.list.SendPeopleListNotice
import com.raddware.flaremap.feature.people.impl.switcher.PersonSwitcherScreen
import com.raddware.flaremap.feature.people.impl.switcher.PersonSwitcherViewModel
import com.raddware.flaremap.feature.people.impl.switcher.SendPersonSwitcherNotices
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** Adds this feature's entries; the `:composeApp` host calls it (ADR 0004). */
public fun EntryProviderScope<NavKey>.peopleEntries() {
    entry<PeopleRoute> { PeopleListEntry() }
    entry<PersonEditorRoute>(metadata = AppModalRole.form()) { route -> PersonEditorEntry(route) }
    entry<PersonSwitcherRoute>(metadata = AppModalRole.menu(AppMenuAnchor.PersonAvatar)) { PersonSwitcherEntry() }
}

/**
 * The people list's entry wrapper (DI-02, MVI-14): it owns the ViewModel, shows the screen with its State and sends the
 * list's notice as a toast.
 */
@Composable
private fun PeopleListEntry() {
    val viewModel = koinViewModel<PeopleListViewModel>()
    val state by viewModel.state.collectAsState()
    SendPeopleListNotice(state.notice, viewModel.toasts, viewModel::dispatch)
    PeopleListScreen(state = state, onIntent = viewModel::dispatch)
}

/**
 * The person editor's entry wrapper (DI-02, MVI-14): it owns the ViewModel for the route's person (a new one with none)
 * and shows the screen with its State. It sends no toast: the editor's errors are lines in the form.
 */
@Composable
private fun PersonEditorEntry(route: PersonEditorRoute) {
    val viewModel = koinViewModel<PersonEditorViewModel> { parametersOf(route) }
    val state by viewModel.state.collectAsState()
    PersonEditorScreen(state = state, onIntent = viewModel::dispatch)
}

/**
 * The person switcher's entry wrapper (DI-02, MVI-14): it owns the ViewModel, shows the screen with its State and sends
 * the switcher's notices as toasts. The entry is a menu under Today's avatar (S731), at the top-start corner while
 * nothing marks that avatar.
 */
@Composable
private fun PersonSwitcherEntry() {
    val viewModel = koinViewModel<PersonSwitcherViewModel>()
    val state by viewModel.state.collectAsState()
    SendPersonSwitcherNotices(state.notices, viewModel.toasts, viewModel::dispatch)
    PersonSwitcherScreen(state = state, onIntent = viewModel::dispatch)
}
