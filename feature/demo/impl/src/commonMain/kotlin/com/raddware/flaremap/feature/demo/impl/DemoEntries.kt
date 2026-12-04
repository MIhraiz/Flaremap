package com.raddware.flaremap.feature.demo.impl

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.raddware.flaremap.core.designsystem.AppPaneRole
import com.raddware.flaremap.feature.demo.api.DemoListRoute
import com.raddware.flaremap.feature.demo.impl.list.DemoListPlaceholder
import com.raddware.flaremap.feature.demo.impl.list.DemoListScreen
import com.raddware.flaremap.feature.demo.impl.list.DemoListViewModel
import org.koin.compose.viewmodel.koinViewModel

/** Adds the demo's entries, the proof slice's list; the `:composeApp` host calls it (ADR 0004). */
public fun EntryProviderScope<NavKey>.demoEntries() {
    entry<DemoListRoute>(metadata = AppPaneRole.list { DemoListPlaceholder() }) { DemoListEntry() }
}

/**
 * The proof slice list's entry wrapper (DI-02, MVI-14): it owns the ViewModel and shows the screen with its State. The
 * list has no Effect type; its notices are State (MVI-10), which the toast library draws once it exists (plan, C34).
 */
@Composable
private fun DemoListEntry() {
    val viewModel = koinViewModel<DemoListViewModel>()
    val state by viewModel.state.collectAsState()
    DemoListScreen(state = state, onIntent = viewModel::dispatch)
}
