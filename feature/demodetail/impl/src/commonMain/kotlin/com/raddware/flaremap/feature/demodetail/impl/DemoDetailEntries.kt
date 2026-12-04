package com.raddware.flaremap.feature.demodetail.impl

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.raddware.flaremap.core.designsystem.AppPaneRole
import com.raddware.flaremap.feature.demodetail.api.DemoDetailRoute
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** Adds this feature's entries, as the detail pane of a list-detail scene (ADR 0004); `:composeApp` calls it. */
public fun EntryProviderScope<NavKey>.demoDetailEntries() {
    entry<DemoDetailRoute>(metadata = AppPaneRole.detail()) { route -> DemoDetailEntry(route.itemId) }
}

/**
 * The entry wrapper: the only place in the feature that touches Koin (DI-02, MVI-14). It owns the ViewModel and shows
 * the screen with its State. The detail has no Effect type; its notice is State (MVI-10), which the toast library
 * draws once it exists (plan, C34).
 */
@Composable
private fun DemoDetailEntry(itemId: String) {
    val viewModel = koinViewModel<DemoDetailViewModel> { parametersOf(itemId) }
    val state by viewModel.state.collectAsState()
    DemoDetailScreen(state = state, onIntent = viewModel::dispatch)
}
