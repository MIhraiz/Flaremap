package com.raddware.flaremap.feature.settings.impl.logs

import com.raddware.flaremap.core.designsystem.ThemedPreviewParameterProvider
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.logging.ProblemReport
import com.raddware.flaremap.core.logging.REPORT_ADDRESS
import com.raddware.flaremap.core.logging.REPORT_FILE_NAME
import com.raddware.flaremap.core.logging.ReportFile
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase

/**
 * The screen's frames (UI-07): the log on first (the primary state), then off, the delete dialog, the preview in each
 * of its states and banners, on a phone and on the desktop, loading, and both failures.
 */
internal class LogsPreviewProvider : ThemedPreviewParameterProvider<LogsState>() {
    override fun parameters(language: AppLanguage): Set<LogsState> {
        val content = LogsState(canShare = true, phase = ScreenPhase.Content())
        val report = ProblemReport(
            to = REPORT_ADDRESS,
            subject = "Flaremap problem report",
            body = "Flaremap problem report\nThe log is attached: $REPORT_FILE_NAME",
            attachment = ReportFile(REPORT_FILE_NAME, "Flaremap report\n\nLast crash\nNone\n\nLog\nsample line"),
        )
        val ready = LogPreview.Ready(report)
        return setOf(
            content,
            content.copy(logOn = false),
            content.copy(deleteAsked = true),
            content.copy(preview = ready),
            content.copy(canShare = false, preview = ready),
            content.copy(preview = ready.copy(banner = ReportBanner.NotSaved(sharing = false))),
            content.copy(preview = ready.copy(banner = ReportBanner.NoMailApp)),
            content.copy(canShare = false, preview = ready.copy(banner = ReportBanner.NoMailApp)),
            content.copy(preview = LogPreview.Loading),
            content.copy(preview = LogPreview.Empty),
            content.copy(preview = LogPreview.Unreadable),
            content.copy(phase = ScreenPhase.Loading),
            content.copy(phase = ScreenPhase.Error(LogsFailure.DidNotLoad)),
            content.copy(phase = ScreenPhase.Error(ScreenError.Unexpected)),
        )
    }
}
