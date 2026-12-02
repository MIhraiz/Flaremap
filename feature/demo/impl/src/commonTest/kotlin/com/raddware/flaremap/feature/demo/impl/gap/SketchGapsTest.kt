package com.raddware.flaremap.feature.demo.impl.gap

import com.raddware.flaremap.core.mvi.ScreenPhase
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.seconds

/** The six gaps as the sketch shows them: each test asserts the faulty behaviour (plan, section 13). */
class SketchGapsTest {
    @Test
    fun theStoreStartsInContentWithNothingRun() = runTest {
        val lab = gapLab(GapMode.Sketch)
        advanceUntilIdle()

        val report = lab.report.value
        assertEquals(ScreenPhase.Content(), report.phase)
        assertNull(report.stop)
        assertEquals(UndoStatus.NotOffered, report.undo)
    }

    @Test
    fun case1AProcessorThrowStopsTheStoreAndEveryLaterCaseDoesNothing() = runTest {
        val lab = gapLab(GapMode.Sketch)
        advanceUntilIdle()

        lab.run(GapCase.ProcessorThrows)
        advanceUntilIdle()

        val stop = StoreStop("IllegalStateException", GapCase.ProcessorThrows, onPurpose = false)
        assertEquals(stop, lab.report.value.stop)
        assertEquals(0, lab.report.value.stillWorking)

        lab.run(GapCase.ReducerThrows)
        lab.run(GapCase.SaveForm)
        lab.run(GapCase.SameTwice)
        advanceUntilIdle()

        val report = lab.report.value
        assertEquals(0, report.count)
        assertNull(report.saved)
        assertEquals(0, report.subscriptions)
        assertEquals(GapCase.ProcessorThrows, report.stop?.during)
    }

    @Test
    fun case2AReducerThrowStopsUpdatingAndTheNextIntentIsNotCounted() = runTest {
        val lab = gapLab(GapMode.Sketch)
        advanceUntilIdle()

        lab.run(GapCase.ReducerThrows)
        advanceUntilIdle()

        val report = lab.report.value
        assertEquals(1, report.count)
        assertEquals(StoreStop("IllegalStateException", GapCase.ReducerThrows, onPurpose = false), report.stop)
        assertEquals(0, report.reducerFailuresReported)
    }

    @Test
    fun case2FailFastChangesNothingForTheSketch() = runTest {
        val lab = gapLab(GapMode.Sketch, failFast = true)
        advanceUntilIdle()

        lab.run(GapCase.ReducerThrows)
        advanceUntilIdle()

        assertEquals(1, lab.report.value.count)
        assertEquals(false, lab.report.value.stop?.onPurpose)
    }

    @Test
    fun case3TheSaveWritesTheStaleSnapshotCarriedInTheIntent() = runTest {
        val lab = gapLab(GapMode.Sketch)
        advanceUntilIdle()

        lab.run(GapCase.SaveForm)
        advanceUntilIdle()

        assertEquals(FIRST_DRAFT, lab.report.value.saved)
        assertEquals(SECOND_DRAFT, lab.report.value.form)
    }

    @Test
    fun case3ASecondPressIsStaleToo() = runTest {
        val lab = gapLab(GapMode.Sketch)
        advanceUntilIdle()

        lab.run(GapCase.SaveForm)
        advanceUntilIdle()
        lab.run(GapCase.SaveForm)
        advanceUntilIdle()

        assertEquals(SECOND_DRAFT, lab.report.value.saved)
        assertEquals(FIRST_DRAFT, lab.report.value.form)
    }

    @Test
    fun case4LeavingCancelsTheWriteBeforeItFinishes() = runTest {
        val lab = gapLab(GapMode.Sketch)
        advanceUntilIdle()

        lab.run(GapCase.SaveThenLeave)
        advanceTimeBy(1.seconds)
        runCurrent()
        assertEquals(WriteStatus.Running, lab.report.value.write)

        lab.leave()
        advanceUntilIdle()

        assertEquals(WriteStatus.Cancelled, lab.report.value.write)
        assertEquals(true, lab.report.value.leftDuringWrite)
    }

    @Test
    fun case5TheSameIntentTwiceSubscribesTwiceAndTheSlowerEarlierValueWins() = runTest {
        val lab = gapLab(GapMode.Sketch)
        advanceUntilIdle()

        lab.run(GapCase.SameTwice)
        advanceUntilIdle()

        val report = lab.report.value
        assertEquals(2, report.subscriptions)
        assertEquals(SLOW_VALUE, report.value)
        assertEquals(FAST_VALUE, report.rightValue)
    }

    @Test
    fun case6ATickSentWhileTheCollectorRunsIsDeliveredOnce() = runTest {
        val lab = gapLab(GapMode.Sketch)
        advanceUntilIdle()

        lab.sendTick()
        advanceUntilIdle()

        assertEquals(1, lab.report.value.ticks)
    }

    @Test
    fun case6TheUndoOfferSentAsAnEffectNeverArrivesAfterTheStoreIsRecreated() = runTest {
        val lab = gapLab(GapMode.Sketch)
        advanceUntilIdle()

        lab.run(GapCase.UndoOffer)
        advanceUntilIdle()

        assertEquals(UndoStatus.NeverArrived, lab.report.value.undo)
        assertEquals(0, lab.report.value.ticks)

        lab.acknowledgeUndo()
        advanceUntilIdle()

        assertEquals(UndoStatus.NeverArrived, lab.report.value.undo)
    }
}
