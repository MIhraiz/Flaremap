package com.raddware.flaremap.feature.settings.impl.logs

import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.feature.settings.impl.NoticeEntry
import com.raddware.flaremap.feature.settings.impl.appearance.UnsentToast
import kotlin.test.Test
import kotlin.test.assertEquals

/** Every partial over each phase, kept switch position and preview (MVI-06). The Store's tests: `LogsProcessorTest`. */
class LogsReducerTest {
    private val report = reportOf("line")

    /** Equal to [report], but a later preview's: what answers for one does not touch the other. */
    private val other = reportOf("line")
    private val loading = LogsState(canShare = true)
    private val phases = listOf(
        loading,
        loading.copy(phase = ScreenPhase.Content()),
        loading.copy(phase = ScreenPhase.Error(LogsFailure.DidNotLoad)),
    )
    private val previews = listOf(
        null,
        LogPreview.Loading,
        LogPreview.Empty,
        LogPreview.Unreadable,
        LogPreview.Ready(report),
        LogPreview.Ready(report, ReportBanner.NoMailApp),
        LogPreview.Ready(report, withCrash = true),
    )
    private val notice = NoticeEntry<LogsNotice>(0, LogsNotice.RefreshFailed)
    private val states = phases.flatMap { phase ->
        previews.flatMap { preview ->
            listOf(
                phase.copy(preview = preview),
                phase.copy(
                    preview = preview,
                    kept = false,
                    keptToast = UnsentToast,
                    deleteAsked = true,
                    notices = listOf(notice),
                    noticeCount = 1,
                ),
            )
        }
    }

    private fun check(partial: LogsPartial, expected: (LogsState) -> LogsState) {
        for (state in states) assertEquals(expected(state), LogsReducer.reduce(state, partial), "$state")
    }

    private fun LogsState.adding(added: LogsNotice) =
        copy(notices = notices + NoticeEntry(noticeCount, added), noticeCount = noticeCount + 1)

    @Test
    fun loadingAndLoaded() {
        check(LogsPartial.Loading) {
            if (it.phase is ScreenPhase.Content) it else it.copy(phase = ScreenPhase.Loading)
        }
        check(LogsPartial.Loaded(logOn = false)) { it.copy(phase = ScreenPhase.Content(), logOn = false) }
    }

    /** MVI-02: in Content a failure is a notice, elsewhere the error. */
    @Test
    fun failed() {
        check(LogsPartial.Failed(ScreenError.Unexpected)) {
            if (it.phase is ScreenPhase.Content) {
                it.adding(LogsNotice.RefreshFailed)
            } else {
                it.copy(phase = ScreenPhase.Error(ScreenError.Unexpected))
            }
        }
    }

    @Test
    fun theSavesOfTheSwitch() {
        check(LogsPartial.Saved) { it.copy(kept = null, keptToast = null) }
        check(LogsPartial.SaveFailed(on = true, UnsentToast)) { it.copy(kept = true, keptToast = UnsentToast) }
        check(LogsPartial.SaveThrew(on = true)) {
            it.copy(kept = null, keptToast = null).adding(LogsNotice.DidNotSave(on = true))
        }
        check(LogsPartial.KeptReleased(on = false, UnsentToast)) {
            if (it.kept == false) it.copy(kept = null, keptToast = null) else it
        }
        // The end of another position's toast releases nothing.
        check(LogsPartial.KeptReleased(on = true, UnsentToast)) { it }
    }

    @Test
    fun theDeleteDialog() {
        check(LogsPartial.DeleteAsked) { it.copy(deleteAsked = true) }
        check(LogsPartial.DeleteClosed) { it.copy(deleteAsked = false) }
        check(LogsPartial.DeleteThrew) { it.adding(LogsNotice.DidNotDelete) }
    }

    @Test
    fun thePreviewOpensAndCloses() {
        check(LogsPartial.PreviewOpened) { it.copy(preview = LogPreview.Loading) }
        check(LogsPartial.PreviewClosed) { it.copy(preview = null) }
        check(LogsPartial.PreviewBuilt(LogPreview.Empty)) {
            if (it.preview == null) it else it.copy(preview = LogPreview.Empty)
        }
    }

    @Test
    fun whatASendingAnswersCountsOnlyForTheOpenReport() {
        check(LogsPartial.ReportSent(report)) {
            if (it.preview is LogPreview.Ready) it.copy(preview = null) else it
        }
        check(LogsPartial.ReportSent(other)) { it }
        val banner = ReportBanner.NotSaved(sharing = false)
        // The banner joins the open report, which keeps whether it holds the crash record.
        check(LogsPartial.ReportFailed(report, banner)) {
            val ready = it.preview as? LogPreview.Ready
            if (ready != null) it.copy(preview = LogPreview.Ready(report, banner, ready.withCrash)) else it
        }
        check(LogsPartial.ReportFailed(other, banner)) { it }
        check(LogsPartial.BannerCleared) {
            val ready = it.preview as? LogPreview.Ready
            if (ready != null) it.copy(preview = LogPreview.Ready(report, withCrash = ready.withCrash)) else it
        }
    }

    @Test
    fun theNoticesAreCleared() {
        check(LogsPartial.NoticeCleared(0)) { it.copy(notices = emptyList()) }
        check(LogsPartial.NoticeCleared(1)) { it }
        check(LogsPartial.RefreshNoticesCleared) { it.copy(notices = emptyList()) }
    }
}
