package com.raddware.flaremap.feature.treatments.impl

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.raddware.flaremap.core.designsystem.AppScaffold
import com.raddware.flaremap.feature.treatments.api.AsNeededRoute
import com.raddware.flaremap.feature.treatments.api.TreatmentEditorRoute
import com.raddware.flaremap.feature.treatments.api.TreatmentsRoute

/** Adds this feature's entries; the `:composeApp` host calls it (ADR 0004). */
public fun EntryProviderScope<NavKey>.treatmentsEntries() {
    entry<TreatmentsRoute> { TreatmentsPlaceholder() }
    entry<TreatmentEditorRoute> { TreatmentsPlaceholder() }
    entry<AsNeededRoute> { TreatmentsPlaceholder() }
}

/** Blank until the feature's screens land; no route reaches it from the UI yet (owner, 2026-12-05). */
@Composable
private fun TreatmentsPlaceholder() {
    AppScaffold {}
}
