package com.raddware.flaremap.feature.illnessdetail.impl

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.raddware.flaremap.core.designsystem.AppPaneRole
import com.raddware.flaremap.core.designsystem.AppScaffold
import com.raddware.flaremap.feature.illnessdetail.api.IllnessDetailRoute
import com.raddware.flaremap.feature.illnessdetail.api.PhotoRoute

/**
 * Adds this feature's entries; the `:composeApp` host calls it (ADR 0004). An illness's detail is the detail pane
 * beside the Illnesses list on a wide window (P1 plan, section 7.7, `illnesses` row 1).
 */
public fun EntryProviderScope<NavKey>.illnessDetailEntries() {
    entry<IllnessDetailRoute>(metadata = AppPaneRole.detail()) { IllnessDetailPlaceholder() }
    entry<PhotoRoute> { IllnessDetailPlaceholder() }
}

/**
 * Blank until the feature's screens land. The Illnesses list opens it for an active illness, and the owner keeps it
 * reachable until then (2026-12-13).
 */
@Composable
private fun IllnessDetailPlaceholder() {
    AppScaffold {}
}
