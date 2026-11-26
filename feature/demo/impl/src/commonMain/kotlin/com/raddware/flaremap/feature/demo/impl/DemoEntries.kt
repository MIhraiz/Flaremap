package com.raddware.flaremap.feature.demo.impl

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.raddware.flaremap.feature.demo.api.DemoDetailRoute
import com.raddware.flaremap.feature.demo.api.DemoRoute
import org.koin.compose.viewmodel.koinViewModel

/** Adds the demo's entries; the `:composeApp` host calls it (ADR 0004). */
public fun EntryProviderScope<NavKey>.demoEntries() {
    entry<DemoRoute> { DemoEntry() }
    entry<DemoDetailRoute> { route -> DemoDetailEntry(route.itemId) }
}

/** The entry wrappers: the only place in the feature that touches Koin (DI-02). */
@Composable
private fun DemoEntry() {
    val viewModel = koinViewModel<DemoViewModel>()
    DemoScreen(onIntent = viewModel::onIntent)
}

@Composable
private fun DemoDetailEntry(itemId: String) {
    val viewModel = koinViewModel<DemoViewModel>()
    DemoDetailScreen(itemId = itemId, onIntent = viewModel::onIntent)
}
