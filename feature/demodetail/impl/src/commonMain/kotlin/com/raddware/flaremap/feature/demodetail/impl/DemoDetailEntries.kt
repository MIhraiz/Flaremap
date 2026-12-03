package com.raddware.flaremap.feature.demodetail.impl

import androidx.compose.runtime.Composable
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
 * The entry wrapper: the only place in the feature that touches Koin (DI-02). It owns the ViewModel. The detail has no
 * Effect type; its notice is State (MVI-10). The screen it shows comes with design brief step 20, and the toast library
 * draws the notice (plan, C34).
 */
@Composable
private fun DemoDetailEntry(itemId: String) {
    koinViewModel<DemoDetailViewModel> { parametersOf(itemId) }
}
