package com.raddware.flaremap.feature.settings.impl

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.raddware.flaremap.core.designsystem.AppPaneRole
import com.raddware.flaremap.core.designsystem.AppScaffold
import com.raddware.flaremap.core.ui.OnStartedAgain
import com.raddware.flaremap.feature.settings.api.AboutRoute
import com.raddware.flaremap.feature.settings.api.AppearanceRoute
import com.raddware.flaremap.feature.settings.api.DataRoute
import com.raddware.flaremap.feature.settings.api.LicencesRoute
import com.raddware.flaremap.feature.settings.api.LogsRoute
import com.raddware.flaremap.feature.settings.api.PrivacyRoute
import com.raddware.flaremap.feature.settings.api.SettingsRoute
import com.raddware.flaremap.feature.settings.api.TrackersRoute
import com.raddware.flaremap.feature.settings.impl.about.AboutScreen
import com.raddware.flaremap.feature.settings.impl.about.AboutViewModel
import com.raddware.flaremap.feature.settings.impl.about.LicencesScreen
import com.raddware.flaremap.feature.settings.impl.appearance.AppearanceScreen
import com.raddware.flaremap.feature.settings.impl.appearance.AppearanceViewModel
import com.raddware.flaremap.feature.settings.impl.appearance.SendAppearanceNotices
import com.raddware.flaremap.feature.settings.impl.list.SendSettingsListNotices
import com.raddware.flaremap.feature.settings.impl.list.SettingsListScreen
import com.raddware.flaremap.feature.settings.impl.list.SettingsListViewModel
import com.raddware.flaremap.feature.settings.impl.logs.LogsIntent
import com.raddware.flaremap.feature.settings.impl.logs.LogsScreen
import com.raddware.flaremap.feature.settings.impl.logs.LogsViewModel
import com.raddware.flaremap.feature.settings.impl.logs.SendLogsNotices
import com.raddware.flaremap.feature.settings.impl.privacy.PrivacyIntent
import com.raddware.flaremap.feature.settings.impl.privacy.PrivacyScreen
import com.raddware.flaremap.feature.settings.impl.privacy.PrivacyViewModel
import com.raddware.flaremap.feature.settings.impl.privacy.SendPrivacyNotices
import com.raddware.flaremap.feature.settings.impl.stored.SendStoredNotices
import com.raddware.flaremap.feature.settings.impl.stored.StoredScreen
import com.raddware.flaremap.feature.settings.impl.stored.StoredViewModel
import com.raddware.flaremap.feature.settings.impl.trackers.SendTrackersNotices
import com.raddware.flaremap.feature.settings.impl.trackers.TrackersScreen
import com.raddware.flaremap.feature.settings.impl.trackers.TrackersViewModel
import org.koin.compose.viewmodel.koinViewModel

/** Adds this feature's entries; the `:composeApp` host calls it (ADR 0004). */
public fun EntryProviderScope<NavKey>.settingsEntries() {
    entry<SettingsRoute>(metadata = AppPaneRole.list { SettingsDetailPlaceholder() }) { SettingsListEntry() }
    entry<AppearanceRoute>(metadata = AppPaneRole.detail()) { AppearanceEntry() }
    entry<TrackersRoute>(metadata = AppPaneRole.detail()) { TrackersEntry() }
    entry<PrivacyRoute>(metadata = AppPaneRole.detail()) { PrivacyEntry() }
    entry<DataRoute>(metadata = AppPaneRole.detail()) { StoredEntry() }
    entry<LogsRoute>(metadata = AppPaneRole.detail()) { route -> LogsEntry(route.openReport) }
    entry<AboutRoute>(metadata = AppPaneRole.detail()) { AboutEntry() }
    entry<LicencesRoute>(metadata = AppPaneRole.detail()) { LicencesEntry() }
}

/** The Settings list's entry wrapper (DI-02, MVI-14): it owns the ViewModel, shows the screen and sends the notice. */
@Composable
private fun SettingsListEntry() {
    val viewModel = koinViewModel<SettingsListViewModel>()
    val state by viewModel.state.collectAsState()
    SendSettingsListNotices(state.notices, viewModel.toasts, viewModel::dispatch)
    SettingsListScreen(state = state, onIntent = viewModel::dispatch)
}

/** Appearance's entry wrapper: the same, with its own notices. */
@Composable
private fun AppearanceEntry() {
    val viewModel = koinViewModel<AppearanceViewModel>()
    val state by viewModel.state.collectAsState()
    SendAppearanceNotices(state.notices, viewModel.toasts, viewModel::dispatch)
    AppearanceScreen(state = state, onIntent = viewModel::dispatch)
}

/** Trackers' entry wrapper: the same, with its own notices. */
@Composable
private fun TrackersEntry() {
    val viewModel = koinViewModel<TrackersViewModel>()
    val state by viewModel.state.collectAsState()
    SendTrackersNotices(state.notices, viewModel.toasts, viewModel::dispatch)
    TrackersScreen(state = state, onIntent = viewModel::dispatch)
}

/**
 * Privacy's entry wrapper: the same, with its own notices; back after a stop, it reads the device's lock again, so a
 * screen lock set meanwhile in the system's settings shows (S796).
 */
@Composable
private fun PrivacyEntry() {
    val viewModel = koinViewModel<PrivacyViewModel>()
    val state by viewModel.state.collectAsState()
    OnStartedAgain { viewModel.dispatch(PrivacyIntent.StartedAgain) }
    SendPrivacyNotices(state.notices, viewModel.toasts, viewModel::dispatch)
    PrivacyScreen(state = state, onIntent = viewModel::dispatch)
}

/** The entry wrapper of What is stored: the same, with its own notices. */
@Composable
private fun StoredEntry() {
    val viewModel = koinViewModel<StoredViewModel>()
    val state by viewModel.state.collectAsState()
    SendStoredNotices(state.notices, viewModel.toasts, viewModel::dispatch)
    StoredScreen(state = state, onIntent = viewModel::dispatch)
}

/** The entry wrapper of Logs and reports: the same, with its own notices. */
@Composable
private fun LogsEntry(openReport: Boolean) {
    val viewModel = koinViewModel<LogsViewModel>()
    val state by viewModel.state.collectAsState()
    // Opened from the crash offer: the preview opens once, not again when the entry comes back after the app was ended.
    var reportOpened by rememberSaveable { mutableStateOf(false) }
    SideEffect {
        if (openReport && !reportOpened) {
            reportOpened = true
            viewModel.dispatch(LogsIntent.OpenReport)
        }
    }
    SendLogsNotices(state.notices, viewModel.toasts, viewModel::dispatch)
    LogsScreen(state = state, onIntent = viewModel::dispatch)
}

/** About's entry wrapper: the same, with no notices. */
@Composable
private fun AboutEntry() {
    val viewModel = koinViewModel<AboutViewModel>()
    val state by viewModel.state.collectAsState()
    AboutScreen(state = state, onIntent = viewModel::dispatch)
}

/** The licences placeholder's entry wrapper: About's ViewModel, whose licences Back leaves the licences. */
@Composable
private fun LicencesEntry() {
    val viewModel = koinViewModel<AboutViewModel>()
    val state by viewModel.state.collectAsState()
    LicencesScreen(state = state, onIntent = viewModel::dispatch)
}

/** What the detail pane shows beside the list while no section is open: blank, as the other lists' placeholders. */
@Composable
private fun SettingsDetailPlaceholder() {
    AppScaffold {}
}
