package com.raddware.flaremap.feature.demo.impl

import androidx.compose.runtime.Composable
import flaremap.feature.demo.impl.generated.resources.Res
import flaremap.feature.demo.impl.generated.resources.gap_status_finished_after_leaving
import flaremap.feature.demo.impl.generated.resources.gap_status_finished_before_leaving
import flaremap.feature.demo.impl.generated.resources.gap_status_kept_old_state
import flaremap.feature.demo.impl.generated.resources.gap_status_left_before_finish
import flaremap.feature.demo.impl.generated.resources.gap_status_no_response
import flaremap.feature.demo.impl.generated.resources.gap_status_not_run
import flaremap.feature.demo.impl.generated.resources.gap_status_running
import flaremap.feature.demo.impl.generated.resources.gap_status_saved_current
import flaremap.feature.demo.impl.generated.resources.gap_status_saved_stale
import flaremap.feature.demo.impl.generated.resources.gap_status_still_working
import flaremap.feature.demo.impl.generated.resources.gap_status_stopped_on_purpose
import flaremap.feature.demo.impl.generated.resources.gap_status_stopped_updating
import flaremap.feature.demo.impl.generated.resources.gap_status_store_stopped
import flaremap.feature.demo.impl.generated.resources.gap_status_subscriptions_right
import flaremap.feature.demo.impl.generated.resources.gap_status_subscriptions_wrong
import flaremap.feature.demo.impl.generated.resources.gap_status_ticks_only
import flaremap.feature.demo.impl.generated.resources.gap_status_undo_acknowledged
import flaremap.feature.demo.impl.generated.resources.gap_status_undo_arrived
import flaremap.feature.demo.impl.generated.resources.gap_status_undo_held
import flaremap.feature.demo.impl.generated.resources.gap_status_undo_never_arrived
import flaremap.feature.demo.impl.generated.resources.gap_status_writing_after_leaving
import flaremap.feature.demo.impl.generated.resources.gap_status_writing_press_leave
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** A card's status line in the current language (UI-03); numbers are Kotlin's, so always Western digits. */
@Composable
internal fun caseStatusText(status: CaseStatus): String = when (status) {
    is CaseStatus.General -> generalText(status)
    is CaseStatus.Failure -> failureText(status)
    is CaseStatus.Writing -> writingText(status)
    is CaseStatus.Outcome -> outcomeText(status)
}

@Composable
private fun generalText(status: CaseStatus.General): String = when (status) {
    CaseStatus.NotRun -> stringResource(Res.string.gap_status_not_run)
    CaseStatus.Running -> stringResource(Res.string.gap_status_running)
    CaseStatus.NoResponse -> stringResource(Res.string.gap_status_no_response)
}

@Composable
private fun failureText(status: CaseStatus.Failure): String = when (status) {
    is CaseStatus.StoreStopped -> stringResource(Res.string.gap_status_store_stopped, status.exceptionType)
    CaseStatus.FailureReportedStillWorking -> stringResource(Res.string.gap_status_still_working)
    CaseStatus.StoppedUpdating -> stringResource(Res.string.gap_status_stopped_updating)
    CaseStatus.StoppedOnPurpose -> stringResource(Res.string.gap_status_stopped_on_purpose)
    is CaseStatus.KeptOldState -> stringResource(Res.string.gap_status_kept_old_state, status.count)
}

@Composable
private fun writingText(status: CaseStatus.Writing): String = when (status) {
    is CaseStatus.SavedStale -> stringResource(Res.string.gap_status_saved_stale, status.text)
    is CaseStatus.SavedCurrent -> stringResource(Res.string.gap_status_saved_current, status.text)
    CaseStatus.WritingPressLeave -> stringResource(Res.string.gap_status_writing_press_leave)
    CaseStatus.WritingAfterLeaving -> stringResource(Res.string.gap_status_writing_after_leaving)
    CaseStatus.LeftBeforeFinish -> stringResource(Res.string.gap_status_left_before_finish)
    CaseStatus.FinishedAfterLeaving -> stringResource(Res.string.gap_status_finished_after_leaving)
    CaseStatus.FinishedBeforeLeaving -> stringResource(Res.string.gap_status_finished_before_leaving)
}

@Composable
private fun outcomeText(status: CaseStatus.Outcome): String = when (status) {
    is CaseStatus.Subscriptions -> pluralStringResource(
        if (status.isRight) Res.plurals.gap_status_subscriptions_right else Res.plurals.gap_status_subscriptions_wrong,
        status.subscriptions,
        status.subscriptions,
        status.value,
    )

    is CaseStatus.UndoNeverArrived -> stringResource(Res.string.gap_status_undo_never_arrived, status.ticks)

    is CaseStatus.UndoArrived -> stringResource(Res.string.gap_status_undo_arrived, status.ticks)

    is CaseStatus.UndoHeld -> stringResource(Res.string.gap_status_undo_held, status.ticks)

    is CaseStatus.UndoAcknowledged -> stringResource(Res.string.gap_status_undo_acknowledged, status.ticks)

    is CaseStatus.TicksOnly -> stringResource(Res.string.gap_status_ticks_only, status.ticks)
}
