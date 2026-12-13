package com.raddware.flaremap.feature.settings.impl

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.raddware.flaremap.core.designsystem.AppScaffold
import com.raddware.flaremap.feature.settings.api.AboutRoute
import com.raddware.flaremap.feature.settings.api.AppearanceRoute
import com.raddware.flaremap.feature.settings.api.DataRoute
import com.raddware.flaremap.feature.settings.api.LicencesRoute
import com.raddware.flaremap.feature.settings.api.LogsRoute
import com.raddware.flaremap.feature.settings.api.PrivacyRoute
import com.raddware.flaremap.feature.settings.api.SettingsRoute
import com.raddware.flaremap.feature.settings.api.TrackersRoute

/** Adds this feature's entries; the `:composeApp` host calls it (ADR 0004). */
public fun EntryProviderScope<NavKey>.settingsEntries() {
    entry<SettingsRoute> { SettingsPlaceholder() }
    entry<AppearanceRoute> { SettingsPlaceholder() }
    entry<TrackersRoute> { SettingsPlaceholder() }
    entry<PrivacyRoute> { SettingsPlaceholder() }
    entry<DataRoute> { SettingsPlaceholder() }
    entry<LogsRoute> { SettingsPlaceholder() }
    entry<AboutRoute> { SettingsPlaceholder() }
    entry<LicencesRoute> { SettingsPlaceholder() }
}

/** Blank until the feature's screens land; no route reaches it from the UI yet (owner, 2026-12-05). */
@Composable
private fun SettingsPlaceholder() {
    AppScaffold {}
}
