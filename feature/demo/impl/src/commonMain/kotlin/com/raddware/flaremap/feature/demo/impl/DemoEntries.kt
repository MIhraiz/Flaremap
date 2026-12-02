package com.raddware.flaremap.feature.demo.impl

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.raddware.flaremap.feature.demo.api.DemoRoute
import org.koin.compose.viewmodel.koinViewModel

/** Adds the demo's entries; the `:composeApp` host calls it (ADR 0004). */
public fun EntryProviderScope<NavKey>.demoEntries() {
    entry<DemoRoute> { GapDemoEntry() }
}

/** The entry wrapper: the only place in the feature that touches Koin (DI-02). */
@Composable
private fun GapDemoEntry() {
    val viewModel = koinViewModel<GapDemoViewModel>()
    val state by viewModel.state.collectAsState()
    GapDemoScreen(state = state, onIntent = viewModel::onIntent)
}
