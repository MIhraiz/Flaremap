package com.raddware.flaremap.feature.demo.impl.gap

import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.core.testing.TestAppDispatchers
import com.raddware.flaremap.feature.demo.impl.candidate.ApplicationScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.job
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

/** The six gaps with the candidate's proposed fixes: each test asserts the fixed behaviour (plan, section 13). */
class CandidateGapsTest {
    @Test
    fun theStoreStartsInContentWithNothingRun() = runTest {
        val lab = gapLab(GapMode.Candidate)
        advanceUntilIdle()

        val report = lab.report.value
        assertEquals(ScreenPhase.Content(), report.phase)
        assertNull(report.stop)
        assertEquals(UndoStatus.NotOffered, report.undo)
    }

    @Test
    fun case1AProcessorThrowIsReportedAndTheStoreKeepsWorking() = runTest {
        val lab = gapLab(GapMode.Candidate)
        advanceUntilIdle()

        lab.run(GapCase.ProcessorThrows)
        advanceUntilIdle()

        val report = lab.report.value
        assertNull(report.stop)
        assertEquals(1, report.processorFailuresReported)
        assertEquals(1, report.processorFailuresInState)
        assertEquals(1, report.stillWorking)

        lab.run(GapCase.ProcessorThrows)
        advanceUntilIdle()

        assertEquals(2, lab.report.value.processorFailuresReported)
        assertEquals(2, lab.report.value.stillWorking)
    }

    @Test
    fun case2WithFailFastOffAReducerThrowKeepsTheOldStateIsReportedAndTheNextIntentCounts() = runTest {
        val lab = gapLab(GapMode.Candidate, failFast = false)
        advanceUntilIdle()

        lab.run(GapCase.ReducerThrows)
        advanceUntilIdle()

        val report = lab.report.value
        assertNull(report.stop)
        assertEquals(1, report.reducerFailuresReported)
        assertEquals(2, report.count)
    }

    @Test
    fun case2WithFailFastOnAReducerThrowStopsTheStoreOnPurpose() = runTest {
        val lab = gapLab(GapMode.Candidate, failFast = true)
        advanceUntilIdle()

        lab.run(GapCase.ReducerThrows)
        advanceUntilIdle()

        val report = lab.report.value
        assertEquals(StoreStop("IllegalStateException", GapCase.ReducerThrows, onPurpose = true), report.stop)
        assertEquals(0, report.reducerFailuresReported)
        assertEquals(1, report.count)
    }

    @Test
    fun case1WithFailFastOnAProcessorThrowIsStillReportedNotFatal() = runTest {
        val lab = gapLab(GapMode.Candidate, failFast = true)
        advanceUntilIdle()

        lab.run(GapCase.ProcessorThrows)
        advanceUntilIdle()

        assertNull(lab.report.value.stop)
        assertEquals(1, lab.report.value.processorFailuresReported)
    }

    @Test
    fun case3TheSaveReadsTheCurrentForm() = runTest {
        val lab = gapLab(GapMode.Candidate)
        advanceUntilIdle()

        lab.run(GapCase.SaveForm)
        advanceUntilIdle()

        assertEquals(SECOND_DRAFT, lab.report.value.saved)
        assertEquals(SECOND_DRAFT, lab.report.value.form)
    }

    @Test
    fun case3ASecondPressSavesTheCurrentFormToo() = runTest {
        val lab = gapLab(GapMode.Candidate)
        advanceUntilIdle()

        lab.run(GapCase.SaveForm)
        advanceUntilIdle()
        lab.run(GapCase.SaveForm)
        advanceUntilIdle()

        assertEquals(FIRST_DRAFT, lab.report.value.saved)
        assertEquals(FIRST_DRAFT, lab.report.value.form)
    }

    @Test
    fun case4TheWriteFinishesAfterLeaving() = runTest {
        val lab = gapLab(GapMode.Candidate)
        advanceUntilIdle()

        lab.run(GapCase.SaveThenLeave)
        advanceTimeBy(1.seconds)
        runCurrent()
        assertEquals(WriteStatus.Running, lab.report.value.write)

        lab.leave()
        advanceUntilIdle()

        assertEquals(WriteStatus.Finished, lab.report.value.write)
        assertEquals(true, lab.report.value.leftDuringWrite)
    }

    @Test
    fun case5TheSameIntentTwiceSubscribesOnceAndTheLastSubmittedValueWins() = runTest {
        val lab = gapLab(GapMode.Candidate)
        advanceUntilIdle()

        lab.run(GapCase.SameTwice)
        advanceUntilIdle()

        val report = lab.report.value
        assertEquals(1, report.subscriptions)
        assertEquals(FAST_VALUE, report.value)
        assertEquals(FAST_VALUE, report.rightValue)

        lab.run(GapCase.SameTwice)
        advanceUntilIdle()

        assertEquals(1, lab.report.value.subscriptions)
        assertEquals(FAST_VALUE, lab.report.value.value)
    }

    @Test
    fun case6TheUndoOfferIsHeldInStateAcrossRecreationUntilAcknowledged() = runTest {
        val lab = gapLab(GapMode.Candidate)
        advanceUntilIdle()

        lab.run(GapCase.UndoOffer)
        advanceUntilIdle()

        assertEquals(UndoStatus.HeldUntilAcknowledged, lab.report.value.undo)
        // The tick was still in the old Store's channel: harmless, and lost with it (plan, section 13).
        assertEquals(0, lab.report.value.ticks)

        lab.acknowledgeUndo()
        advanceUntilIdle()

        assertEquals(UndoStatus.Acknowledged, lab.report.value.undo)
    }

    @Test
    fun case6ATickSentWhileTheCollectorRunsIsDeliveredOnce() = runTest {
        val lab = gapLab(GapMode.Candidate)
        advanceUntilIdle()

        lab.sendTick()
        advanceUntilIdle()

        assertEquals(1, lab.report.value.ticks)
    }

    @Test
    fun closingTheLabEndsEveryCoroutineItStartedUnderItsHost() = runTest {
        val end = backgroundScope.coroutineContext.job
        val dispatchers = TestAppDispatchers(testScheduler)
        val host = CoroutineScope(SupervisorJob(end) + dispatchers.main)
        val applicationScope = ApplicationScope(CoroutineScope(SupervisorJob(end) + dispatchers.io))
        val lab = GapLab(GapSetup(GapMode.Candidate, failFast = false), host, applicationScope)
        lab.run(GapCase.SameTwice)
        advanceUntilIdle()
        assertTrue(host.coroutineContext.job.children.any())

        lab.close()
        advanceUntilIdle()

        assertTrue(host.coroutineContext.job.children.none())
    }
}
