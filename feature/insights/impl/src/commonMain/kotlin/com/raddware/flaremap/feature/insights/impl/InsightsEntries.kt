package com.raddware.flaremap.feature.insights.impl

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.raddware.flaremap.core.designsystem.AppScaffold
import com.raddware.flaremap.feature.insights.api.ChartRoute
import com.raddware.flaremap.feature.insights.api.InsightsRoute

/** Adds this feature's entries; the `:composeApp` host calls it (ADR 0004). */
public fun EntryProviderScope<NavKey>.insightsEntries() {
    entry<InsightsRoute> { InsightsPlaceholder() }
    entry<ChartRoute> { InsightsPlaceholder() }
}

/** Blank until the feature's screens land; no route reaches it from the UI yet (owner, 2026-12-05). */
@Composable
private fun InsightsPlaceholder() {
    AppScaffold {}
}
