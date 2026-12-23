package com.raddware.flaremap.feature.settings.impl.logs

import com.raddware.flaremap.core.logging.ProblemReport
import com.raddware.flaremap.core.mvi.Reducer
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.feature.settings.impl.NoticeEntry

/**
 * The screen's only State writer (MVI-05). A failure with the setting shown keeps it in `Content` and is the refresh
 * notice (MVI-02). A failed save keeps the switch position until the log setting is saved or the toast of its latest
 * failure ends (S520). What a report's reading or sending answers after its preview closed changes nothing.
 */
internal object LogsReducer : Reducer<LogsState, LogsPartial> {
    override fun reduce(state: LogsState, partial: LogsPartial): LogsState = when (partial) {
        LogsPartial.Loading ->
            if (state.phase is ScreenPhase.Content) state else state.copy(phase = ScreenPhase.Loading)

        is LogsPartial.Loaded -> state.copy(phase = ScreenPhase.Content(), logOn = partial.logOn)

        is LogsPartial.Failed ->
            if (state.phase is ScreenPhase.Content) {
                state.raising(LogsNotice.RefreshFailed)
            } else {
                state.copy(phase = ScreenPhase.Error(partial.error))
            }

        LogsPartial.Saved -> state.copy(kept = null, keptToast = null)

        is LogsPartial.SaveFailed -> state.copy(kept = partial.on, keptToast = partial.toast)

        is LogsPartial.SaveThrew ->
            state.copy(kept = null, keptToast = null).raising(LogsNotice.DidNotSave(partial.on))

        is LogsPartial.KeptReleased ->
            if (state.kept == partial.on && state.keptToast === partial.toast) {
                state.copy(kept = null, keptToast = null)
            } else {
                state
            }

        LogsPartial.DeleteAsked -> state.copy(deleteAsked = true)

        LogsPartial.DeleteClosed -> state.copy(deleteAsked = false)

        LogsPartial.DeleteThrew -> state.raising(LogsNotice.DidNotDelete)

        LogsPartial.PreviewOpened -> state.copy(preview = LogPreview.Loading)

        is LogsPartial.PreviewBuilt ->
            if (state.preview == null) state else state.copy(preview = partial.preview)

        LogsPartial.PreviewClosed -> state.copy(preview = null)

        is LogsPartial.ReportSent ->
            if (state.shows(partial.report)) state.copy(preview = null) else state

        is LogsPartial.ReportFailed -> {
            val ready = state.preview as? LogPreview.Ready
            if (ready != null && ready.report === partial.report) {
                state.copy(preview = ready.copy(banner = partial.banner))
            } else {
                state
            }
        }

        LogsPartial.BannerCleared -> {
            val ready = state.preview as? LogPreview.Ready
            if (ready == null) state else state.copy(preview = ready.copy(banner = null))
        }

        is LogsPartial.NoticeCleared -> state.copy(notices = state.notices.filterNot { it.id == partial.id })

        LogsPartial.RefreshNoticesCleared ->
            state.copy(notices = state.notices.filterNot { it.notice == LogsNotice.RefreshFailed })
    }
}

/** Whether the open preview is the one of [report]. */
private fun LogsState.shows(report: ProblemReport): Boolean = (preview as? LogPreview.Ready)?.report === report

/** [notice] after the others, with the next sequence number (MVI-10). */
private fun LogsState.raising(notice: LogsNotice) =
    copy(notices = notices + NoticeEntry(noticeCount, notice), noticeCount = noticeCount + 1)
