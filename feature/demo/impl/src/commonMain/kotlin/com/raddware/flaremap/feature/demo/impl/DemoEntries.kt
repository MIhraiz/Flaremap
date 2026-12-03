package com.raddware.flaremap.feature.demo.impl

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.raddware.flaremap.core.designsystem.AppPaneRole
import com.raddware.flaremap.feature.demo.api.DemoListRoute
import com.raddware.flaremap.feature.demo.api.DemoRoute
import com.raddware.flaremap.feature.demo.impl.list.DemoListViewModel
import org.koin.compose.viewmodel.koinViewModel

/** Adds the demo's entries; the `:composeApp` host calls it (ADR 0004). */
public fun EntryProviderScope<NavKey>.demoEntries() {
    entry<DemoRoute> { GapDemoEntry() }
    entry<DemoListRoute>(metadata = AppPaneRole.list()) { DemoListEntry() }
}

/** The entry wrapper: the only place in the feature that touches Koin (DI-02). */
@Composable
private fun GapDemoEntry() {
    val viewModel = koinViewModel<GapDemoViewModel>()
    val state by viewModel.state.collectAsState()
    GapDemoScreen(state = state, onIntent = viewModel::onIntent)
}

/**
 * The proof slice list's entry wrapper (DI-02): it owns the ViewModel. The list has no Effect type; its notices are
 * State (MVI-10). The screen it shows comes with design brief step 20, and the toast library draws the notices (plan,
 * C34).
 */
@Composable
private fun DemoListEntry() {
    koinViewModel<DemoListViewModel>()
}
