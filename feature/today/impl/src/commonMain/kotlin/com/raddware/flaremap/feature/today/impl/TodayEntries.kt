package com.raddware.flaremap.feature.today.impl

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.raddware.flaremap.core.designsystem.AppScaffold
import com.raddware.flaremap.feature.today.api.DayRoute
import com.raddware.flaremap.feature.today.api.EditTodayRoute
import com.raddware.flaremap.feature.today.api.EvidenceRoute
import com.raddware.flaremap.feature.today.api.TodayRoute

/** Adds this feature's entries; the `:composeApp` host calls it (ADR 0004). */
public fun EntryProviderScope<NavKey>.todayEntries() {
    entry<TodayRoute> { TodayPlaceholder() }
    entry<DayRoute> { TodayPlaceholder() }
    entry<EditTodayRoute> { TodayPlaceholder() }
    entry<EvidenceRoute> { TodayPlaceholder() }
}

/** Blank until the feature's screens land; no route reaches it from the UI yet (owner, 2026-12-05). */
@Composable
private fun TodayPlaceholder() {
    AppScaffold {}
}
