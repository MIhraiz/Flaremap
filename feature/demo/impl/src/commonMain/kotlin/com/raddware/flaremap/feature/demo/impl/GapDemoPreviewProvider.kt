package com.raddware.flaremap.feature.demo.impl

import com.raddware.flaremap.core.designsystem.ThemedPreviewParameterProvider
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.feature.demo.impl.gap.FAST_VALUE
import com.raddware.flaremap.feature.demo.impl.gap.FIRST_DRAFT
import com.raddware.flaremap.feature.demo.impl.gap.GapCase
import com.raddware.flaremap.feature.demo.impl.gap.GapMode
import com.raddware.flaremap.feature.demo.impl.gap.GapSetup
import com.raddware.flaremap.feature.demo.impl.gap.SECOND_DRAFT
import com.raddware.flaremap.feature.demo.impl.gap.SLOW_VALUE

/**
 * The frames of the design (brief 18): fresh first, then the sketch stopped, each sketch result, the candidate and
 * fail fast.
 */
internal class GapDemoPreviewProvider : ThemedPreviewParameterProvider<GapDemoState>() {
    override val parameters: Set<GapDemoState> = setOf(
        previewState(
            GapMode.Sketch,
            failFast = false,
            enabled = true,
            List(GapCase.entries.size) { CaseStatus.NotRun },
        ),
        previewState(
            GapMode.Sketch,
            failFast = false,
            enabled = false,
            listOf(CaseStatus.StoreStopped("IllegalStateException")) + List(GapCase.entries.size - 1) {
                CaseStatus.NoResponse
            },
        ),
        previewState(
            GapMode.Sketch,
            failFast = false,
            enabled = true,
            listOf(
                CaseStatus.FailureReportedStillWorking,
                CaseStatus.StoppedUpdating,
                CaseStatus.SavedStale(FIRST_DRAFT),
                CaseStatus.LeftBeforeFinish,
                CaseStatus.Subscriptions(subscriptions = 2, value = SLOW_VALUE, isRight = false),
                CaseStatus.UndoNeverArrived(ticks = 0),
            ),
        ),
        previewState(
            GapMode.Candidate,
            failFast = false,
            enabled = true,
            listOf(
                CaseStatus.FailureReportedStillWorking,
                CaseStatus.KeptOldState(count = 2),
                CaseStatus.SavedCurrent(SECOND_DRAFT),
                CaseStatus.FinishedAfterLeaving,
                CaseStatus.Subscriptions(subscriptions = 1, value = FAST_VALUE, isRight = true),
                CaseStatus.UndoHeld(ticks = 0),
            ),
        ),
        previewState(
            GapMode.Candidate,
            failFast = true,
            enabled = false,
            listOf(CaseStatus.FailureReportedStillWorking, CaseStatus.StoppedOnPurpose) +
                List(GapCase.entries.size - 2) { CaseStatus.NoResponse },
        ),
    )
}

private fun previewState(mode: GapMode, failFast: Boolean, enabled: Boolean, statuses: List<CaseStatus>) = GapDemoState(
    phase = ScreenPhase.Content(),
    setup = GapSetup(mode, failFast),
    cards = GapCase.entries.zip(statuses) { case, status ->
        GapCard(case, status, runs = if (status == CaseStatus.NotRun) 0 else 1, enabled = enabled)
    },
)
