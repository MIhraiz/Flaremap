package com.raddware.flaremap.feature.settings.impl.logs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import com.raddware.flaremap.core.designsystem.AppButton
import com.raddware.flaremap.core.designsystem.AppDialog
import com.raddware.flaremap.core.designsystem.AppIcons
import com.raddware.flaremap.core.designsystem.AppListRow
import com.raddware.flaremap.core.designsystem.AppPreview
import com.raddware.flaremap.core.designsystem.AppText
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.designsystem.AppTopBar
import com.raddware.flaremap.core.designsystem.AppTopBarBack
import com.raddware.flaremap.core.designsystem.DestructiveAppButton
import com.raddware.flaremap.core.designsystem.LineAppSwitchRow
import com.raddware.flaremap.core.designsystem.ThemedPreviewParameter
import com.raddware.flaremap.core.ui.ErrorState
import com.raddware.flaremap.core.ui.ErrorStateAction
import com.raddware.flaremap.core.ui.ScreenStateLayout
import com.raddware.flaremap.core.ui.ScreenStateSlots
import com.raddware.flaremap.core.ui.specificErrorSlot
import com.raddware.flaremap.feature.settings.impl.SettingsStrings
import com.raddware.flaremap.feature.settings.impl.currentSettingsStrings

/**
 * Logs and reports (follow-ups design, F2): the top bar with Back, then the phase through `ScreenStateLayout` (UI-06).
 * Content is the log's switch, "Report a problem", "Delete log" and that the app sends nothing itself. The delete
 * dialog (UI-11) and the report's preview are drawn over it. [LogsState.notices] is sent as a toast by the entry.
 */
@Composable
internal fun LogsScreen(state: LogsState, onIntent: (LogsIntent) -> Unit, modifier: Modifier = Modifier) {
    val strings = currentSettingsStrings()
    val retry = { onIntent(LogsIntent.Retry) }
    Column(modifier = modifier.fillMaxSize()) {
        AppTopBar(title = strings.logs.title, back = AppTopBarBack(strings.back) { onIntent(LogsIntent.Back) })
        ScreenStateLayout(
            phase = state.phase,
            onRetry = retry,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            slots = ScreenStateSlots(
                error = specificErrorSlot<LogsFailure> { failure ->
                    when (failure) {
                        LogsFailure.DidNotLoad -> ErrorState(
                            message = strings.didNotLoad,
                            action = ErrorStateAction(strings.tryAgain, onClick = retry, icon = AppIcons.Retry),
                        )
                    }
                },
            ),
        ) {
            LogsContent(state, onIntent)
        }
    }
    if (state.deleteAsked) DeleteLogDialog(strings, onIntent)
    state.preview?.let { LogPreviewModal(it, state.canShare, onIntent) }
}

/** The rows. They keep clear of the side system bars and scroll above the bottom one. */
@Composable
private fun LogsContent(state: LogsState, onIntent: (LogsIntent) -> Unit) {
    val logs = currentSettingsStrings().logs
    val spacing = AppTheme.spacing
    val sideBars = WindowInsets.systemBars.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
    Column(
        modifier = Modifier.fillMaxSize().windowInsetsPadding(sideBars).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(spacing.rowGap),
    ) {
        LineAppSwitchRow(
            label = logs.keepLog,
            line = if (state.shownLogOn) logs.keepLogOn else logs.keepLogOff,
            checked = state.shownLogOn,
            onCheckedChange = { onIntent(LogsIntent.SetLogging(it)) },
        )
        AppListRow(logs.reportProblem, { onIntent(LogsIntent.OpenReport) }, line = logs.reportProblemLine)
        AppListRow(logs.deleteLog, { onIntent(LogsIntent.AskDelete) }, line = logs.deleteLogLine)
        AppText(
            text = logs.footer,
            modifier = Modifier.padding(horizontal = spacing.x4, vertical = spacing.x2),
            style = AppTheme.typography.bodySmall,
            color = AppTheme.colors.onSurfaceVariant,
        )
    }
}

/** Asks before the log goes: the tonal answer keeps it, the `error` one deletes it (UI-11). */
@Composable
private fun DeleteLogDialog(strings: SettingsStrings, onIntent: (LogsIntent) -> Unit) {
    val dismiss = { onIntent(LogsIntent.DismissDelete) }
    AppDialog(title = strings.logs.deleteTitle, closeLabel = strings.close, onDismissRequest = dismiss) {
        AppText(strings.logs.deleteBody)
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = AppTheme.spacing.x4),
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.x2, Alignment.End),
        ) {
            AppButton(text = strings.logs.cancel, onClick = dismiss)
            DestructiveAppButton(text = strings.logs.deleteLog, onClick = { onIntent(LogsIntent.ConfirmDelete) })
        }
    }
}

@Preview
@Composable
private fun LogsScreenPreview(
    @PreviewParameter(LogsPreviewProvider::class) preview: ThemedPreviewParameter<LogsState>,
) {
    AppPreview(preview.config) {
        LogsScreen(state = preview.value, onIntent = {})
    }
}
