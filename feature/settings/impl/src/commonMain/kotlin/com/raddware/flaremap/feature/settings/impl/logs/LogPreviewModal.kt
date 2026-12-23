package com.raddware.flaremap.feature.settings.impl.logs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipboardManager
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import com.raddware.flaremap.core.designsystem.AppBanner
import com.raddware.flaremap.core.designsystem.AppBannerDismiss
import com.raddware.flaremap.core.designsystem.AppBottomSheet
import com.raddware.flaremap.core.designsystem.AppButton
import com.raddware.flaremap.core.designsystem.AppCodeBlock
import com.raddware.flaremap.core.designsystem.AppDialog
import com.raddware.flaremap.core.designsystem.AppIcons
import com.raddware.flaremap.core.designsystem.AppText
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.designsystem.AppWindowSize
import com.raddware.flaremap.core.designsystem.OnCardAppButton
import com.raddware.flaremap.core.designsystem.PrimaryAppButton
import com.raddware.flaremap.core.logging.ProblemReport
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.core.ui.EmptyState
import com.raddware.flaremap.core.ui.EmptyStateAction
import com.raddware.flaremap.core.ui.ErrorState
import com.raddware.flaremap.core.ui.ErrorStateAction
import com.raddware.flaremap.core.ui.ScreenStateLayout
import com.raddware.flaremap.feature.settings.impl.SettingsStrings
import com.raddware.flaremap.feature.settings.impl.currentSettingsStrings

/** The report's preview: a bottom sheet on a compact window, else a dialog (follow-ups design, F2). */
@Composable
internal fun LogPreviewModal(preview: LogPreview, canShare: Boolean, onIntent: (LogsIntent) -> Unit) {
    val strings = currentSettingsStrings()
    val close = { onIntent(LogsIntent.CloseReport) }
    // Read here: the sheet and the dialog are their own windows, which give their content the platform's clipboard
    // again.
    val clipboard = LocalClipboardManager.current
    val copy = { text: String -> clipboard.put(text) }
    if (AppTheme.windowSize == AppWindowSize.Compact) {
        AppBottomSheet(title = strings.logs.reportProblem, closeLabel = strings.close, onDismissRequest = close) {
            PreviewContent(preview, canShare, copy, onIntent)
        }
    } else {
        AppDialog(title = strings.logs.reportProblem, closeLabel = strings.close, onDismissRequest = close) {
            PreviewContent(preview, canShare, copy, onIntent)
        }
    }
}

@Composable
private fun PreviewContent(
    preview: LogPreview,
    canShare: Boolean,
    copy: (String) -> Boolean,
    onIntent: (LogsIntent) -> Unit,
) {
    val strings = currentSettingsStrings()
    Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.x3),
    ) {
        when (preview) {
            LogPreview.Empty -> EmptyState(
                message = strings.logs.empty,
                modifier = Modifier.fillMaxWidth(),
                action = EmptyStateAction(strings.close, onClick = { onIntent(LogsIntent.CloseReport) }),
            )

            LogPreview.Unreadable -> {
                ErrorState(
                    message = strings.logs.unreadable,
                    action = ErrorStateAction(
                        strings.tryAgain,
                        onClick = { onIntent(LogsIntent.OpenReport) },
                        icon = AppIcons.Retry,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                AppButton(strings.logs.cancel, { onIntent(LogsIntent.CloseReport) }, Modifier.fillMaxWidth())
            }

            LogPreview.Loading -> {
                SmallLine(strings.logs.previewLine)
                ScreenStateLayout(
                    phase = ScreenPhase.Loading,
                    onRetry = {},
                    modifier = Modifier.fillMaxWidth().padding(vertical = AppTheme.spacing.x12),
                ) {}
                SendingControls(canShare, ready = false, onIntent)
            }

            is LogPreview.Ready -> {
                SmallLine(strings.logs.previewLine)
                ReportText(preview.report, strings.logs)
                preview.banner?.let { Banner(it, canShare, { copy(preview.report.to) }, onIntent) }
                SendingControls(canShare, ready = true, onIntent)
            }
        }
    }
}

/** Everything that is sent: the address, the subject, the message and the attached file. */
@Composable
private fun ColumnScope.ReportText(report: ProblemReport, strings: SettingsStrings.Logs) {
    Field(strings.to, report.to)
    Field(strings.subject, report.subject)
    Label(strings.message)
    AppCodeBlock(report.body, strings.message, Modifier.fillMaxWidth())
    report.attachment?.let { attachment ->
        Field(strings.attachedFile, attachment.name)
        val lines = remember(attachment) { attachment.text.lines() }
        AppCodeBlock(lines, attachment.name, Modifier.fillMaxWidth())
    }
}

/** What "Open email" does, then "Cancel" and "Open email", which waits until the report is [ready]. */
@Composable
private fun ColumnScope.SendingControls(canShare: Boolean, ready: Boolean, onIntent: (LogsIntent) -> Unit) {
    val strings = currentSettingsStrings().logs
    SmallLine(if (canShare) strings.opensMail else strings.savesThenMail)
    Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.x2)) {
        AppButton(strings.cancel, { onIntent(LogsIntent.CloseReport) }, Modifier.weight(1f))
        PrimaryAppButton(strings.openEmail, { onIntent(LogsIntent.OpenEmail) }, Modifier.weight(1f), enabled = ready)
    }
}

/** Why the report did not leave, over its actions. */
@Composable
private fun Banner(
    banner: ReportBanner,
    canShare: Boolean,
    copyAddress: () -> Boolean,
    onIntent: (LogsIntent) -> Unit,
) {
    val strings = currentSettingsStrings()
    val logs = strings.logs
    val dismiss = AppBannerDismiss(logs.dismiss) { onIntent(LogsIntent.DismissBanner) }
    when (banner) {
        is ReportBanner.NotSaved -> AppBanner(
            title = logs.reportNotSaved,
            dismiss = dismiss,
            modifier = Modifier.fillMaxWidth(),
            action = {
                val again = if (banner.sharing) LogsIntent.ShareReport else LogsIntent.OpenEmail
                OnCardAppButton(strings.tryAgain, { onIntent(again) })
            },
        )

        ReportBanner.NoMailApp -> AppBanner(
            title = logs.noMailApp,
            dismiss = dismiss,
            modifier = Modifier.fillMaxWidth(),
            line = if (canShare) logs.noMailAppPhone else logs.noMailAppDesktop,
            action = {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.x2)) {
                    OnCardAppButton(
                        logs.copyAddress,
                        { onIntent(LogsIntent.AddressCopied(copyAddress())) },
                    )
                    if (canShare) {
                        OnCardAppButton(logs.shareReport, { onIntent(LogsIntent.ShareReport) })
                    }
                }
            },
        )
    }
}

/**
 * Puts [text] on this clipboard; false if the clipboard refused it or there is none. `ClipboardManager` as the crash
 * record's Copy uses it, until common code can build a text `ClipEntry` (`UNVERIFIED.md`).
 */
private fun ClipboardManager.put(text: String): Boolean = try {
    setText(AnnotatedString(text))
    true
} catch (_: IllegalStateException) {
    false
} catch (_: UnsupportedOperationException) {
    false
}

@Composable
private fun Field(label: String, value: String) {
    Column {
        Label(label)
        AppText(value)
    }
}

@Composable
private fun Label(text: String) {
    AppText(text = text, style = AppTheme.typography.labelLarge, color = AppTheme.colors.onSurfaceVariant)
}

@Composable
private fun SmallLine(text: String) {
    AppText(text = text, style = AppTheme.typography.bodySmall, color = AppTheme.colors.onSurfaceVariant)
}
