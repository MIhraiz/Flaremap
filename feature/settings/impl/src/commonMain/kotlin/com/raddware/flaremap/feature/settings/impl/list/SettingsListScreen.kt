package com.raddware.flaremap.feature.settings.impl.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import com.raddware.flaremap.core.designsystem.AppIcons
import com.raddware.flaremap.core.designsystem.AppPreview
import com.raddware.flaremap.core.designsystem.AppSettingsRowContent
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.designsystem.AppTopBar
import com.raddware.flaremap.core.designsystem.AppTopBarBack
import com.raddware.flaremap.core.designsystem.IconAppListRow
import com.raddware.flaremap.core.designsystem.IconAppSwitchRow
import com.raddware.flaremap.core.designsystem.ThemedPreviewParameter
import com.raddware.flaremap.core.designsystem.isListBesideDetail
import com.raddware.flaremap.core.ui.ErrorState
import com.raddware.flaremap.core.ui.ErrorStateAction
import com.raddware.flaremap.core.ui.ScreenStateLayout
import com.raddware.flaremap.core.ui.ScreenStateSlots
import com.raddware.flaremap.core.ui.specificErrorSlot
import com.raddware.flaremap.feature.settings.api.SettingsSectionId
import com.raddware.flaremap.feature.settings.impl.choice.label
import com.raddware.flaremap.feature.settings.impl.currentSettingsStrings

/**
 * The Settings list (SPEC; settings design and F1): the "Settings" top bar with Back, then the list's phase through
 * `ScreenStateLayout` (UI-06). Content is the rows that are built, in the design's order: Appearance with the theme as
 * its value, the Haptics switch where the device has haptics, Trackers, Privacy and lock with the lock's position,
 * What is stored, Logs and reports, and About (owner, 2026-12-13); each later screen adds its own row. The row
 * of the section open beside the list is drawn selected, only while the list is beside a detail (ADR 0010, decision 1).
 * Its own failure is worded here (UI-16). [SettingsListState.notices] is sent as a toast by the entry, not drawn here.
 */
@Composable
internal fun SettingsListScreen(
    state: SettingsListState,
    onIntent: (SettingsListIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val retry = { onIntent(SettingsListIntent.Retry) }
    val strings = currentSettingsStrings()
    Column(modifier = modifier.fillMaxSize()) {
        AppTopBar(title = strings.title, back = AppTopBarBack(strings.back) { onIntent(SettingsListIntent.Back) })
        ScreenStateLayout(
            phase = state.phase,
            onRetry = retry,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            slots = ScreenStateSlots(
                error = specificErrorSlot<SettingsListFailure> { failure ->
                    when (failure) {
                        SettingsListFailure.DidNotLoad -> ErrorState(
                            message = strings.didNotLoad,
                            action = ErrorStateAction(strings.tryAgain, onClick = retry, icon = AppIcons.Retry),
                        )
                    }
                },
            ),
        ) {
            SettingsListContent(state, onIntent)
        }
    }
}

/** The rows a row gap apart. They keep clear of the side system bars and scroll above the bottom one. */
@Composable
private fun SettingsListContent(
    state: SettingsListState,
    onIntent: (SettingsListIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = currentSettingsStrings()
    val sideBars = WindowInsets.systemBars.only(WindowInsetsSides.Horizontal)
    val openSection = if (isListBesideDetail()) state.openSection else null
    LazyColumn(
        modifier = modifier.fillMaxSize().windowInsetsPadding(sideBars),
        contentPadding = WindowInsets.systemBars.only(WindowInsetsSides.Bottom).asPaddingValues(),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.rowGap),
    ) {
        item(key = SettingsSectionId.Appearance) {
            IconAppListRow(
                content = AppSettingsRowContent(strings.appearance, AppIcons.Theme, state.theme.label(strings)),
                onClick = { onIntent(SettingsListIntent.OpenAppearance) },
                selected = openSection == SettingsSectionId.Appearance,
            )
        }
        if (state.hapticsAvailable) {
            item(key = HAPTICS_KEY) {
                IconAppSwitchRow(
                    icon = AppIcons.Haptics,
                    label = strings.haptics,
                    checked = state.shownHaptics,
                    onCheckedChange = { onIntent(SettingsListIntent.SetHaptics(it)) },
                )
            }
        }
        item(key = SettingsSectionId.Trackers) {
            IconAppListRow(
                content = AppSettingsRowContent(strings.trackers, AppIcons.Trackers),
                onClick = { onIntent(SettingsListIntent.OpenTrackers) },
                selected = openSection == SettingsSectionId.Trackers,
            )
        }
        item(key = SettingsSectionId.Privacy) {
            val lock = if (state.lockOn) strings.privacy.lockOn else strings.privacy.lockOff
            IconAppListRow(
                content = AppSettingsRowContent(strings.privacy.title, AppIcons.Privacy, lock),
                onClick = { onIntent(SettingsListIntent.OpenPrivacy) },
                selected = openSection == SettingsSectionId.Privacy,
            )
        }
        item(key = SettingsSectionId.Stored) {
            IconAppListRow(
                content = AppSettingsRowContent(strings.stored.title, AppIcons.Storage),
                onClick = { onIntent(SettingsListIntent.OpenStored) },
                selected = openSection == SettingsSectionId.Stored,
            )
        }
        item(key = SettingsSectionId.Logs) { LogsRow(state.logOn, openSection, onIntent) }
        item(key = SettingsSectionId.About) {
            IconAppListRow(
                content = AppSettingsRowContent(strings.about, AppIcons.Info),
                onClick = { onIntent(SettingsListIntent.OpenAbout) },
                selected = openSection == SettingsSectionId.About,
            )
        }
    }
}

/** Logs and reports, with "On" or "Off" as its value (S526); none while the setting cannot be read. */
@Composable
private fun LogsRow(logOn: Boolean?, openSection: SettingsSectionId?, onIntent: (SettingsListIntent) -> Unit) {
    val logs = currentSettingsStrings().logs
    val value = logOn?.let { if (it) logs.rowOn else logs.rowOff }
    IconAppListRow(
        content = AppSettingsRowContent(logs.title, AppIcons.CrashReport, value),
        onClick = { onIntent(SettingsListIntent.OpenLogs) },
        selected = openSection == SettingsSectionId.Logs,
    )
}

private const val HAPTICS_KEY = "haptics"

@Preview
@Composable
private fun SettingsListScreenPreview(
    @PreviewParameter(SettingsListPreviewProvider::class) preview: ThemedPreviewParameter<SettingsListState>,
) {
    AppPreview(preview.config) {
        SettingsListScreen(state = preview.value, onIntent = {})
    }
}
