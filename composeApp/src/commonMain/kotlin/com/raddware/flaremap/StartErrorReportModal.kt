package com.raddware.flaremap

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipboardManager
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextDirection
import com.raddware.flaremap.core.designsystem.AppBottomSheet
import com.raddware.flaremap.core.designsystem.AppCodeBlock
import com.raddware.flaremap.core.designsystem.AppCopyButton
import com.raddware.flaremap.core.designsystem.AppCopyButtonLabels
import com.raddware.flaremap.core.designsystem.AppCopyState
import com.raddware.flaremap.core.designsystem.AppDialog
import com.raddware.flaremap.core.designsystem.AppIcon
import com.raddware.flaremap.core.designsystem.AppIconSize
import com.raddware.flaremap.core.designsystem.AppIcons
import com.raddware.flaremap.core.designsystem.AppNote
import com.raddware.flaremap.core.designsystem.AppText
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.designsystem.AppWindowSize
import com.raddware.flaremap.core.designsystem.PrimaryAppButton
import com.raddware.flaremap.core.logging.ProblemReport

/**
 * "Report a problem" (start-error draft, section 5): the whole email before anything is opened, in a sheet on a phone
 * and a dialog on a wider window. What is shown is what is sent.
 */
@Composable
internal fun StartErrorReportModal(
    report: StartErrorReport,
    onIntent: (StartErrorIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val texts = LocalAppStrings.current.shell.startError.report
    val close = { onIntent(StartErrorIntent.CloseReport) }
    // Read here: the sheet and the dialog are their own windows, which give their content the platform's clipboard
    // again.
    val clipboard = LocalClipboardManager.current
    val copy = { onIntent(StartErrorIntent.ReportCopied(clipboard.put(report.email.body))) }
    if (AppTheme.windowSize == AppWindowSize.Compact) {
        AppBottomSheet(texts.title, texts.close, close, modifier) { ReportContent(report, copy, onIntent) }
    } else {
        AppDialog(texts.title, texts.close, close, modifier.padding(AppTheme.spacing.x6)) {
            ReportContent(report, copy, onIntent)
        }
    }
}

@Composable
private fun ColumnScope.ReportContent(
    report: StartErrorReport,
    onCopy: () -> Unit,
    onIntent: (StartErrorIntent) -> Unit,
) {
    val texts = LocalAppStrings.current.shell.startError.report
    Column(
        modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.x3),
    ) {
        AppText(texts.text, color = AppTheme.colors.onSurfaceVariant)
        EmailText(report.email, texts)
    }
    if (report.hasNoMailApp) {
        AppNote(
            text = texts.noMailApp(report.email.to),
            modifier = Modifier
                .padding(top = AppTheme.spacing.x3)
                .semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
    StartErrorModalActions { size ->
        if (report.hasNoMailApp) {
            PrimaryAppButton(
                text = report.copy.label(texts),
                onClick = onCopy,
                modifier = size.semantics { liveRegion = LiveRegionMode.Polite },
            )
        } else {
            PrimaryAppButton(texts.openEmail, { onIntent(StartErrorIntent.OpenEmail) }, size)
            AppCopyButton(
                labels = AppCopyButtonLabels(texts.copy, texts.copied, texts.copyFailed),
                state = report.copy.shown,
                onClick = onCopy,
                modifier = size,
            )
        }
    }
}

/** The address, the subject and the message, then what is not in them. */
@Composable
private fun ColumnScope.EmailText(email: ProblemReport, texts: ShellStrings.ProblemEmail) {
    Field(texts.to, email.to)
    Field(texts.subject, email.subject)
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.x1)) {
        Label(texts.message)
        AppCodeBlock(email.body, texts.message, Modifier.fillMaxWidth())
    }
    Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.x2)) {
        AppIcon(
            icon = AppIcons.Info,
            contentDescription = null,
            tint = AppTheme.colors.onSurfaceVariant,
            size = AppIconSize.Small,
        )
        AppText(texts.isMasked, Modifier.weight(1f), color = AppTheme.colors.onSurfaceVariant)
    }
}

/** The email is in English, so its lines read from left to right in either language. */
@Composable
private fun Field(label: String, value: String) {
    Column(Modifier.semantics(mergeDescendants = true) {}) {
        Label(label)
        AppText(value, style = AppTheme.typography.bodyMedium.copy(textDirection = TextDirection.Ltr))
    }
}

@Composable
private fun Label(text: String) {
    AppText(text, style = AppTheme.typography.bodySmall, color = AppTheme.colors.onSurfaceVariant)
}

private fun ReportCopy.label(texts: ShellStrings.ProblemEmail): String = when (this) {
    ReportCopy.Ready -> texts.copy
    ReportCopy.Copied -> texts.copied
    ReportCopy.Failed -> texts.copyFailed
}

private val ReportCopy.shown: AppCopyState
    get() = when (this) {
        ReportCopy.Ready -> AppCopyState.Ready
        ReportCopy.Copied -> AppCopyState.Copied
        ReportCopy.Failed -> AppCopyState.Failed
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
