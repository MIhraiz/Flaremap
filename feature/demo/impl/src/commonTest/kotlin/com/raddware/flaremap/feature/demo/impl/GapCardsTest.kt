package com.raddware.flaremap.feature.demo.impl

import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.feature.demo.impl.gap.FAST_VALUE
import com.raddware.flaremap.feature.demo.impl.gap.FIRST_DRAFT
import com.raddware.flaremap.feature.demo.impl.gap.GapCase
import com.raddware.flaremap.feature.demo.impl.gap.GapMode
import com.raddware.flaremap.feature.demo.impl.gap.GapReport
import com.raddware.flaremap.feature.demo.impl.gap.SECOND_DRAFT
import com.raddware.flaremap.feature.demo.impl.gap.SLOW_VALUE
import com.raddware.flaremap.feature.demo.impl.gap.StoreStop
import com.raddware.flaremap.feature.demo.impl.gap.UndoStatus
import com.raddware.flaremap.feature.demo.impl.gap.WriteStatus
import kotlin.test.Test
import kotlin.test.assertEquals

/** Each case's line from the lab's report: not run, under way, sketch, candidate, fail fast and stopped. */
class GapCardsTest {
    private val fresh = GapReport(
        mode = GapMode.Sketch,
        failFast = false,
        phase = ScreenPhase.Content(),
        stop = null,
        processorFailuresReported = 0,
        processorFailuresInState = 0,
        stillWorking = 0,
        reducerFailuresReported = 0,
        count = 0,
        form = FIRST_DRAFT,
        saved = null,
        savePending = false,
        write = WriteStatus.NotStarted,
        leftDuringWrite = null,
        subscriptions = 0,
        value = 0,
        rightValue = null,
        valuesPending = false,
        undo = UndoStatus.NotOffered,
        ticks = 0,
        runs = emptyMap(),
    )

    private fun ran(vararg cases: GapCase) = fresh.copy(runs = cases.associateWith { 1 })

    private fun status(report: GapReport, case: GapCase) = gapCards(report).single { it.case == case }.status

    @Test
    fun aFreshReportHasEveryCaseNotRunEnabledAndCountedZero() {
        val cards = gapCards(fresh)

        assertEquals(GapCase.entries, cards.map { it.case })
        cards.forEach {
            assertEquals(CaseStatus.NotRun, it.status)
            assertEquals(0, it.runs)
            assertEquals(true, it.enabled)
        }
    }

    @Test
    fun theCounterIsTheNumberOfPresses() {
        val report = fresh.copy(runs = mapOf(GapCase.SameTwice to 3))

        assertEquals(3, gapCards(report).single { it.case == GapCase.SameTwice }.runs)
    }

    @Test
    fun aStopShowsItsCauseOnItsOwnCardAndNoResponseWithDisabledButtonsOnTheOthers() {
        val stopped = ran(GapCase.ProcessorThrows, GapCase.SaveForm)
            .copy(stop = StoreStop("IllegalStateException", GapCase.ProcessorThrows, onPurpose = false))
        val cards = gapCards(stopped)

        assertEquals(CaseStatus.StoreStopped("IllegalStateException"), cards[0].status)
        cards.drop(1).forEach { assertEquals(CaseStatus.NoResponse, it.status) }
        cards.forEach { assertEquals(false, it.enabled) }
    }

    @Test
    fun case1() {
        assertEquals(CaseStatus.Running, status(ran(GapCase.ProcessorThrows), GapCase.ProcessorThrows))
        assertEquals(
            CaseStatus.FailureReportedStillWorking,
            status(
                ran(GapCase.ProcessorThrows).copy(processorFailuresReported = 1, stillWorking = 1),
                GapCase.ProcessorThrows,
            ),
        )
    }

    @Test
    fun case2() {
        val stop = StoreStop("IllegalStateException", GapCase.ReducerThrows, onPurpose = false)
        assertEquals(
            CaseStatus.StoppedUpdating,
            status(ran(GapCase.ReducerThrows).copy(stop = stop), GapCase.ReducerThrows),
        )
        assertEquals(
            CaseStatus.StoppedOnPurpose,
            status(ran(GapCase.ReducerThrows).copy(stop = stop.copy(onPurpose = true)), GapCase.ReducerThrows),
        )
        assertEquals(
            CaseStatus.KeptOldState(count = 2),
            status(ran(GapCase.ReducerThrows).copy(reducerFailuresReported = 1, count = 2), GapCase.ReducerThrows),
        )
    }

    @Test
    fun case3ComparesTheSavedTextWithTheFormOnlyOnceTheSaveFinished() {
        val saved = ran(GapCase.SaveForm).copy(saved = FIRST_DRAFT, form = SECOND_DRAFT)

        assertEquals(CaseStatus.SavedStale(FIRST_DRAFT), status(saved, GapCase.SaveForm))
        assertEquals(
            CaseStatus.SavedCurrent(SECOND_DRAFT),
            status(saved.copy(saved = SECOND_DRAFT), GapCase.SaveForm),
        )
        assertEquals(CaseStatus.Running, status(saved.copy(savePending = true), GapCase.SaveForm))
        assertEquals(CaseStatus.Running, status(ran(GapCase.SaveForm), GapCase.SaveForm))
    }

    @Test
    fun case4FollowsTheWriteAndWhetherTheUserLeftDuringIt() {
        fun write(status: WriteStatus, left: Boolean?) =
            status(fresh.copy(write = status, leftDuringWrite = left), GapCase.SaveThenLeave)

        assertEquals(CaseStatus.NotRun, write(WriteStatus.NotStarted, left = null))
        assertEquals(CaseStatus.WritingPressLeave, write(WriteStatus.Running, left = null))
        assertEquals(CaseStatus.WritingAfterLeaving, write(WriteStatus.Running, left = true))
        assertEquals(CaseStatus.LeftBeforeFinish, write(WriteStatus.Cancelled, left = true))
        assertEquals(CaseStatus.FinishedAfterLeaving, write(WriteStatus.Finished, left = true))
        assertEquals(CaseStatus.FinishedBeforeLeaving, write(WriteStatus.Finished, left = false))
        assertEquals(CaseStatus.FinishedBeforeLeaving, write(WriteStatus.Finished, left = null))
    }

    @Test
    fun case5ReadsRightOrWrongOnlyOnceBothValuesAreApplied() {
        val done = ran(GapCase.SameTwice).copy(subscriptions = 2, value = SLOW_VALUE, rightValue = FAST_VALUE)

        assertEquals(
            CaseStatus.Subscriptions(subscriptions = 2, value = SLOW_VALUE, isRight = false),
            status(done, GapCase.SameTwice),
        )
        assertEquals(
            CaseStatus.Subscriptions(subscriptions = 1, value = FAST_VALUE, isRight = true),
            status(done.copy(subscriptions = 1, value = FAST_VALUE), GapCase.SameTwice),
        )
        assertEquals(CaseStatus.Running, status(done.copy(valuesPending = true), GapCase.SameTwice))
    }

    @Test
    fun case6() {
        fun undo(status: UndoStatus, ticks: Int = 0) =
            status(fresh.copy(undo = status, ticks = ticks), GapCase.UndoOffer)

        assertEquals(CaseStatus.NotRun, undo(UndoStatus.NotOffered))
        assertEquals(CaseStatus.TicksOnly(ticks = 1), undo(UndoStatus.NotOffered, ticks = 1))
        assertEquals(CaseStatus.UndoNeverArrived(ticks = 0), undo(UndoStatus.NeverArrived))
        assertEquals(CaseStatus.UndoArrived(ticks = 1), undo(UndoStatus.ArrivedAsEffect, ticks = 1))
        assertEquals(CaseStatus.UndoHeld(ticks = 0), undo(UndoStatus.HeldUntilAcknowledged))
        assertEquals(CaseStatus.UndoAcknowledged(ticks = 0), undo(UndoStatus.Acknowledged))
    }
}
