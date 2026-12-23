package com.raddware.flaremap.feature.settings.impl.logs

import com.raddware.flaremap.core.logging.ProblemReport
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.core.toast.ToastHandle
import com.raddware.flaremap.feature.settings.impl.NoticeEntry

/**
 * Logs and reports (follow-ups design, F2; ADR 0008, amended for this screen): the switch that keeps the local log,
 * the problem report's preview and "Delete log".
 *
 * [canShare] is whether the platform has a share sheet, fixed for the process; without one it is the desktop. [kept]
 * is the switch position of a failed save, kept while its Error toast [keptToast] is open (S520). [deleteAsked] is the
 * dialog before the log is deleted. [preview] is the report's preview, `null` while it is closed. It is held here, in
 * memory only, never in saved state. [notices] are messages shown while the screen stays, cleared only by an intent
 * (ADR 0010, decision 2; MVI-10).
 */
internal data class LogsState(
    val canShare: Boolean,
    val phase: ScreenPhase = ScreenPhase.Loading,
    val logOn: Boolean = true,
    val kept: Boolean? = null,
    val keptToast: ToastHandle? = null,
    val deleteAsked: Boolean = false,
    val preview: LogPreview? = null,
    val notices: List<NoticeEntry<LogsNotice>> = emptyList(),
    val noticeCount: Int = 0,
) {
    /** The switch position shown: the kept one of a failed save, else the stored one. */
    val shownLogOn: Boolean get() = kept ?: logOn
}

/** What the open preview shows. */
internal sealed interface LogPreview {
    /** The log is being read. */
    data object Loading : LogPreview

    /** The log is empty and no crash is recorded. */
    data object Empty : LogPreview

    data object Unreadable : LogPreview

    /**
     * [report] was built once, when the preview opened, and is what is sent; [banner] says why it did not leave.
     * [withCrash]: it holds the pending crash record, which goes once the report is in a mail app or share sheet.
     */
    data class Ready(val report: ProblemReport, val banner: ReportBanner? = null, val withCrash: Boolean = false) :
        LogPreview
}

/** Why the report did not leave, and for [NotSaved] what "Try again" does. */
internal sealed interface ReportBanner {
    /** The report file was not written when the email was opened, or with [sharing], when it was shared. */
    data class NotSaved(val sharing: Boolean) : ReportBanner

    data object NoMailApp : ReportBanner
}

/** What the screen tells the user while it stays. */
internal sealed interface LogsNotice {
    /** The setting stopped loading while it is shown, and it stays (MVI-02). */
    data object RefreshFailed : LogsNotice

    /** Saving the position [on] threw: the Error toast offers "Try again". Nothing is kept for it. */
    data class DidNotSave(val on: Boolean) : LogsNotice

    /** Deleting the log threw: the Error toast offers "Try again". */
    data object DidNotDelete : LogsNotice
}

/** The screen's own failures (UI-16), each worded by its error slot. */
internal sealed interface LogsFailure : ScreenError.Specific {
    /** The setting did not load, or its stored text is not one the app writes: nothing is shown. */
    data object DidNotLoad : LogsFailure
}

internal sealed interface LogsIntent {
    /** A start intent: observes the setting. */
    data object Load : LogsIntent

    /** Clears the refresh notice, then loads again. */
    data object Retry : LogsIntent

    /** Saves the switch's position; also the failure toast's "Try again". */
    data class SetLogging(val on: Boolean) : LogsIntent

    /** The "Delete log" row. */
    data object AskDelete : LogsIntent

    data object DismissDelete : LogsIntent

    /** The dialog's "Delete log"; also the failure toast's "Try again". */
    data object ConfirmDelete : LogsIntent

    /** "Report a problem", and "Try again" on a log that could not be read. */
    data object OpenReport : LogsIntent

    data object CloseReport : LogsIntent

    /** "Open email", and "Try again" on a report that was not saved. */
    data object OpenEmail : LogsIntent

    /** "Share report", and "Try again" on a shared report that was not saved. */
    data object ShareReport : LogsIntent

    data object DismissBanner : LogsIntent

    /** The screen has put the address on the clipboard, or with [copied] false, could not. */
    data class AddressCopied(val copied: Boolean) : LogsIntent

    /** Removes the notice numbered [id], one the screen has sent: the other notices stay. */
    data class DismissNotice(val id: Int) : LogsIntent

    /** The top bar's Back. */
    data object Back : LogsIntent
}

internal sealed interface LogsPartial {
    data object Loading : LogsPartial

    data class Loaded(val logOn: Boolean) : LogsPartial

    /** The setting did not load; with it shown the Reducer makes it the refresh notice instead (MVI-02). */
    data class Failed(val error: ScreenError) : LogsPartial

    data object Saved : LogsPartial

    /** The position [on] was not stored; its failure sent [toast], and the switch keeps it while it is open. */
    data class SaveFailed(val on: Boolean, val toast: ToastHandle) : LogsPartial

    data class SaveThrew(val on: Boolean) : LogsPartial

    /** The [toast] of the failure of position [on] has ended, unless "Try again" ended it: the stored one shows. */
    data class KeptReleased(val on: Boolean, val toast: ToastHandle) : LogsPartial

    data object DeleteAsked : LogsPartial

    data object DeleteClosed : LogsPartial

    data object DeleteThrew : LogsPartial

    data object PreviewOpened : LogsPartial

    /** The report was read and built; it counts only while the preview is open. */
    data class PreviewBuilt(val preview: LogPreview) : LogsPartial

    data object PreviewClosed : LogsPartial

    /** A mail app has [report]: its preview closes. */
    data class ReportSent(val report: ProblemReport) : LogsPartial

    /** [report] did not leave: its preview shows [banner]. */
    data class ReportFailed(val report: ProblemReport, val banner: ReportBanner) : LogsPartial

    data object BannerCleared : LogsPartial

    data class NoticeCleared(val id: Int) : LogsPartial

    /** Removes every refresh notice: "Try again" on the load failure makes them stale. */
    data object RefreshNoticesCleared : LogsPartial
}
