package com.raddware.flaremap.feature.demo.impl

import com.raddware.flaremap.feature.demo.impl.gap.GapCase
import com.raddware.flaremap.feature.demo.impl.gap.GapReport
import com.raddware.flaremap.feature.demo.impl.gap.UndoStatus
import com.raddware.flaremap.feature.demo.impl.gap.WriteStatus

/**
 * Each case's card from what the lab observed. Every line comes from observed facts, never from the mode alone, and a
 * case whose work is still under way reads "Running" rather than a result it has not reached yet.
 */
internal fun gapCards(report: GapReport): List<GapCard> = GapCase.entries.map { case ->
    GapCard(case = case, status = statusOf(case, report), runs = report.runs[case] ?: 0, enabled = report.stop == null)
}

private fun statusOf(case: GapCase, report: GapReport): CaseStatus {
    val stop = report.stop
    val runs = report.runs[case] ?: 0
    return when {
        stop != null && stop.during == case && case == GapCase.ProcessorThrows ->
            CaseStatus.StoreStopped(stop.exceptionType.orEmpty())

        stop != null && stop.during == case && case == GapCase.ReducerThrows ->
            if (stop.onPurpose) CaseStatus.StoppedOnPurpose else CaseStatus.StoppedUpdating

        stop != null -> CaseStatus.NoResponse

        case == GapCase.SaveThenLeave -> writeStatus(report)

        case == GapCase.UndoOffer -> undoStatus(report)

        runs == 0 -> CaseStatus.NotRun

        else -> resultOf(case, report)
    }
}

private fun resultOf(case: GapCase, report: GapReport): CaseStatus = when (case) {
    GapCase.ProcessorThrows -> if (report.processorFailuresReported > 0 && report.stillWorking > 0) {
        CaseStatus.FailureReportedStillWorking
    } else {
        CaseStatus.Running
    }

    GapCase.ReducerThrows -> if (report.reducerFailuresReported > 0) {
        CaseStatus.KeptOldState(report.count)
    } else {
        CaseStatus.Running
    }

    GapCase.SaveForm -> saveStatus(report)

    GapCase.SameTwice -> if (report.valuesPending) {
        CaseStatus.Running
    } else {
        CaseStatus.Subscriptions(report.subscriptions, report.value, isRight = report.value == report.rightValue)
    }

    GapCase.SaveThenLeave -> writeStatus(report)

    GapCase.UndoOffer -> undoStatus(report)
}

private fun saveStatus(report: GapReport): CaseStatus {
    val saved = report.saved
    return when {
        saved == null || report.savePending -> CaseStatus.Running
        saved == report.form -> CaseStatus.SavedCurrent(saved)
        else -> CaseStatus.SavedStale(saved)
    }
}

private fun writeStatus(report: GapReport): CaseStatus {
    val left = report.leftDuringWrite == true
    return when (report.write) {
        WriteStatus.NotStarted -> CaseStatus.NotRun
        WriteStatus.Running -> if (left) CaseStatus.WritingAfterLeaving else CaseStatus.WritingPressLeave
        WriteStatus.Cancelled -> CaseStatus.LeftBeforeFinish
        WriteStatus.Finished -> if (left) CaseStatus.FinishedAfterLeaving else CaseStatus.FinishedBeforeLeaving
    }
}

private fun undoStatus(report: GapReport): CaseStatus = when (report.undo) {
    UndoStatus.NotOffered -> if (report.ticks > 0) CaseStatus.TicksOnly(report.ticks) else CaseStatus.NotRun
    UndoStatus.NeverArrived -> CaseStatus.UndoNeverArrived(report.ticks)
    UndoStatus.ArrivedAsEffect -> CaseStatus.UndoArrived(report.ticks)
    UndoStatus.HeldUntilAcknowledged -> CaseStatus.UndoHeld(report.ticks)
    UndoStatus.Acknowledged -> CaseStatus.UndoAcknowledged(report.ticks)
}
