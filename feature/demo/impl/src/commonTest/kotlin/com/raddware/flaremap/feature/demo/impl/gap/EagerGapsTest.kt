package com.raddware.flaremap.feature.demo.impl.gap

import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** The cases whose outcome depends on ordering, on an eager dispatcher as the demo screen's ViewModel scope is. */
class EagerGapsTest {
    private fun TestScope.runCase(lab: GapLab, case: GapCase): GapReport {
        advanceUntilIdle()
        lab.run(case)
        advanceUntilIdle()
        return lab.report.value
    }

    @Test
    fun sketchCasesFailAsOnTheQueuedDispatcher() = runTest {
        assertEquals(
            GapCase.ProcessorThrows,
            runCase(eagerGapLab(GapMode.Sketch), GapCase.ProcessorThrows).stop?.during,
        )
        assertEquals(1, runCase(eagerGapLab(GapMode.Sketch), GapCase.ReducerThrows).count)
        assertEquals(FIRST_DRAFT, runCase(eagerGapLab(GapMode.Sketch), GapCase.SaveForm).saved)
        runCase(eagerGapLab(GapMode.Sketch), GapCase.SameTwice).let {
            assertEquals(2, it.subscriptions)
            assertEquals(SLOW_VALUE, it.value)
        }
        runCase(eagerGapLab(GapMode.Sketch), GapCase.UndoOffer).let {
            assertEquals(UndoStatus.NeverArrived, it.undo)
            assertEquals(0, it.ticks)
        }
    }

    @Test
    fun candidateCasesPassAsOnTheQueuedDispatcher() = runTest {
        runCase(eagerGapLab(GapMode.Candidate), GapCase.ProcessorThrows).let {
            assertNull(it.stop)
            assertEquals(1, it.stillWorking)
        }
        assertEquals(2, runCase(eagerGapLab(GapMode.Candidate), GapCase.ReducerThrows).count)
        assertEquals(1, runCase(eagerGapLab(GapMode.Candidate, failFast = true), GapCase.ReducerThrows).count)
        assertEquals(SECOND_DRAFT, runCase(eagerGapLab(GapMode.Candidate), GapCase.SaveForm).saved)
        runCase(eagerGapLab(GapMode.Candidate), GapCase.SameTwice).let {
            assertEquals(1, it.subscriptions)
            assertEquals(FAST_VALUE, it.value)
        }
        runCase(eagerGapLab(GapMode.Candidate), GapCase.UndoOffer).let {
            assertEquals(UndoStatus.HeldUntilAcknowledged, it.undo)
            assertEquals(0, it.ticks)
        }
    }
}
