package com.raddware.flaremap.feature.people.impl.switcher

import androidx.compose.runtime.Composable

/**
 * What the switcher's entry shows (MVI-14): the screen with its [state], and the state's notices sent through [toasts]
 * as toasts. The entry collects the ViewModel's State and passes it here, with the ViewModel's toasts and dispatch, so
 * this part is testable without Koin.
 */
@Composable
internal fun PersonSwitcherEntryContent(
    state: PersonSwitcherState,
    toasts: PersonSwitcherToasts,
    onIntent: (PersonSwitcherIntent) -> Unit,
) {
    SendPersonSwitcherNotices(state.notices, toasts, onIntent)
    PersonSwitcherScreen(state = state, onIntent = onIntent)
}
