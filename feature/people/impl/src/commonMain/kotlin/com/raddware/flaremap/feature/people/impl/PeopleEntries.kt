package com.raddware.flaremap.feature.people.impl

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.raddware.flaremap.core.designsystem.AppScaffold
import com.raddware.flaremap.feature.people.api.PeopleRoute
import com.raddware.flaremap.feature.people.api.PersonEditorRoute
import com.raddware.flaremap.feature.people.api.PersonSwitcherRoute

/** Adds this feature's entries; the `:composeApp` host calls it (ADR 0004). */
public fun EntryProviderScope<NavKey>.peopleEntries() {
    entry<PeopleRoute> { PeoplePlaceholder() }
    entry<PersonEditorRoute> { PeoplePlaceholder() }
    entry<PersonSwitcherRoute> { PeoplePlaceholder() }
}

/** Blank until the feature's screens land; no route reaches it from the UI yet (owner, 2026-12-05). */
@Composable
private fun PeoplePlaceholder() {
    AppScaffold {}
}
