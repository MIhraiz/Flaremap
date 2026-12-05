package com.raddware.flaremap.feature.illnesses.impl

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.raddware.flaremap.core.designsystem.AppScaffold
import com.raddware.flaremap.feature.illnesses.api.AddIllnessRoute
import com.raddware.flaremap.feature.illnesses.api.IllnessEditorRoute
import com.raddware.flaremap.feature.illnesses.api.IllnessesRoute
import com.raddware.flaremap.feature.illnesses.api.MetricEditorRoute

/** Adds this feature's entries; the `:composeApp` host calls it (ADR 0004). */
public fun EntryProviderScope<NavKey>.illnessesEntries() {
    entry<IllnessesRoute> { IllnessesPlaceholder() }
    entry<AddIllnessRoute> { IllnessesPlaceholder() }
    entry<IllnessEditorRoute> { IllnessesPlaceholder() }
    entry<MetricEditorRoute> { IllnessesPlaceholder() }
}

/** Blank until the feature's screens land; no route reaches it from the UI yet (owner, 2026-12-05). */
@Composable
private fun IllnessesPlaceholder() {
    AppScaffold {}
}
