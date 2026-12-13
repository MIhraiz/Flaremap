package com.raddware.flaremap.feature.illnesses.impl

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.raddware.flaremap.core.designsystem.AppPaneRole
import com.raddware.flaremap.core.designsystem.AppScaffold
import com.raddware.flaremap.feature.illnesses.api.AddIllnessRoute
import com.raddware.flaremap.feature.illnesses.api.IllnessEditorRoute
import com.raddware.flaremap.feature.illnesses.api.IllnessesRoute
import com.raddware.flaremap.feature.illnesses.api.MetricEditorRoute
import com.raddware.flaremap.feature.illnesses.impl.list.IllnessesPlaceholder
import com.raddware.flaremap.feature.illnesses.impl.list.IllnessesScreen
import com.raddware.flaremap.feature.illnesses.impl.list.IllnessesViewModel
import com.raddware.flaremap.feature.illnesses.impl.list.SendIllnessesNotice
import org.koin.compose.viewmodel.koinViewModel

/**
 * Adds this feature's entries; the `:composeApp` host calls it (ADR 0004). The list is the list pane, with an illness's
 * detail beside it on a wide window.
 */
public fun EntryProviderScope<NavKey>.illnessesEntries() {
    entry<IllnessesRoute>(metadata = AppPaneRole.list { IllnessesPlaceholder() }) { IllnessesEntry() }
    entry<AddIllnessRoute> { NotBuiltYet() }
    entry<IllnessEditorRoute> { NotBuiltYet() }
    entry<MetricEditorRoute> { NotBuiltYet() }
}

/**
 * The list's entry wrapper (DI-02, MVI-14): it owns the ViewModel, shows the screen with its State and sends the list's
 * notice as a toast. The list has no Effect type; its notices are State until sent (MVI-10).
 */
@Composable
private fun IllnessesEntry() {
    val viewModel = koinViewModel<IllnessesViewModel>()
    val state by viewModel.state.collectAsState()
    SendIllnessesNotice(state.notice, viewModel.toasts, viewModel::dispatch)
    IllnessesScreen(state = state, onIntent = viewModel::dispatch)
}

/**
 * Blank until the feature's other screens land (P1 plan, section 7.7, `illnesses` rows 2 to 4). "Add illness" and an
 * archived illness open it, and the owner keeps it reachable until then (2026-12-13).
 */
@Composable
private fun NotBuiltYet() {
    AppScaffold {}
}
