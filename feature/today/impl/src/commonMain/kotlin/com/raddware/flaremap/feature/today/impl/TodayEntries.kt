package com.raddware.flaremap.feature.today.impl

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.raddware.flaremap.core.designsystem.AppScaffold
import com.raddware.flaremap.feature.today.api.DayRoute
import com.raddware.flaremap.feature.today.api.EditTodayRoute
import com.raddware.flaremap.feature.today.api.EvidenceRoute
import com.raddware.flaremap.feature.today.api.TodayRoute
import com.raddware.flaremap.feature.today.impl.today.SendTodayNotice
import com.raddware.flaremap.feature.today.impl.today.TodayScreen
import com.raddware.flaremap.feature.today.impl.today.TodayViewModel
import com.raddware.flaremap.feature.today.impl.today.WithdrawTodayNotice
import org.koin.compose.viewmodel.koinViewModel

/** Adds this feature's entries; the `:composeApp` host calls it (ADR 0004). */
public fun EntryProviderScope<NavKey>.todayEntries() {
    entry<TodayRoute> { TodayEntry() }
    entry<DayRoute> { TodayPlaceholder() }
    entry<EditTodayRoute> { TodayPlaceholder() }
    entry<EvidenceRoute> { TodayPlaceholder() }
}

/**
 * Today's entry wrapper (DI-02, MVI-14): it owns the ViewModel, shows the screen with its State and sends its notice as
 * a toast, which it withdraws once the person has loaded again.
 */
@Composable
private fun TodayEntry() {
    val viewModel = koinViewModel<TodayViewModel>()
    val state by viewModel.state.collectAsState()
    SendTodayNotice(state.notice, viewModel.toasts, viewModel::dispatch)
    WithdrawTodayNotice(state.isOutOfDate, viewModel.toasts)
    TodayScreen(state = state, onIntent = viewModel::dispatch)
}

/** Blank until the feature's other screens land; no route reaches it from the UI yet (owner, 2026-12-05). */
@Composable
private fun TodayPlaceholder() {
    AppScaffold {}
}
