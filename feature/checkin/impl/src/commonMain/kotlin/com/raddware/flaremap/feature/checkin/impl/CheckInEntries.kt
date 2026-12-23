package com.raddware.flaremap.feature.checkin.impl

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.raddware.flaremap.core.designsystem.AppModalRole
import com.raddware.flaremap.feature.checkin.api.CheckInRoute
import com.raddware.flaremap.feature.checkin.impl.form.CheckInScreen
import com.raddware.flaremap.feature.checkin.impl.form.CheckInViewModel
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * Adds this feature's entries; the `:composeApp` host calls it (ADR 0004). Check-in is a form: a sheet at Compact, a
 * dialog of 560dp at most at Medium and a 400dp supporting pane at Expanded and larger (`AppModalRole.form()`; P1 S5).
 */
public fun EntryProviderScope<NavKey>.checkInEntries() {
    entry<CheckInRoute>(metadata = AppModalRole.form()) { route -> CheckInEntry(route) }
}

/**
 * The check-in's entry wrapper (DI-02, MVI-14): it owns the ViewModel for the [route] and shows the screen with its
 * State. It sends no toast: a failure is in the form, or told by `CheckInSaves` when the form is gone.
 */
@Composable
private fun CheckInEntry(route: CheckInRoute) {
    val viewModel = koinViewModel<CheckInViewModel> { parametersOf(route) }
    val state by viewModel.state.collectAsState()
    CheckInScreen(state = state, onIntent = viewModel::send)
}
