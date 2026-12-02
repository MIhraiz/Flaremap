package com.raddware.flaremap.feature.demo.impl

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.core.testing.TestAppDispatchers
import com.raddware.flaremap.feature.demo.impl.candidate.ApplicationScope
import com.raddware.flaremap.feature.demo.impl.gap.GapCase
import com.raddware.flaremap.feature.demo.impl.gap.GapMode
import com.raddware.flaremap.feature.demo.impl.gap.GapSetup
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.job
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds

class GapDemoViewModelTest {
    private fun TestScope.viewModel(): GapDemoViewModel {
        val dispatchers = TestAppDispatchers(testScheduler)
        val applicationScope = ApplicationScope(
            CoroutineScope(SupervisorJob(backgroundScope.coroutineContext.job) + dispatchers.io),
        )
        return GapDemoViewModel(dispatchers, applicationScope)
    }

    private fun GapDemoViewModel.status(case: GapCase) = state.value.cards.single { it.case == case }.status

    @Test
    fun startsInContentWithTheSketchAndEveryCaseNotRun() = runTest {
        val viewModel = viewModel()
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals(ScreenPhase.Content(), state.phase)
        assertEquals(GapSetup(GapMode.Sketch, failFast = false), state.setup)
        assertEquals(GapCase.entries, state.cards.map { it.case })
        state.cards.forEach { assertEquals(CaseStatus.NotRun, it.status) }
    }

    @Test
    fun aCaseRunsOnTheLabAndItsLineFollows() = runTest {
        val viewModel = viewModel()
        advanceUntilIdle()

        viewModel.onIntent(GapDemoIntent.Run(GapCase.ProcessorThrows))
        advanceUntilIdle()

        assertEquals(CaseStatus.StoreStopped("IllegalStateException"), viewModel.status(GapCase.ProcessorThrows))
        assertEquals(1, viewModel.state.value.cards.first().runs)
    }

    @Test
    fun theCandidateSwitchRebuildsTheLabStaysInContentAndClosesTheOldOne() = runTest {
        val viewModel = viewModel()
        advanceUntilIdle()
        viewModel.onIntent(GapDemoIntent.Run(GapCase.SameTwice))
        advanceUntilIdle()
        val children = viewModel.viewModelScope.coroutineContext.job.children.count()

        viewModel.onIntent(GapDemoIntent.SetCandidate(isOn = true))
        assertEquals(ScreenPhase.Content(), viewModel.state.value.phase)
        advanceUntilIdle()

        assertEquals(GapSetup(GapMode.Candidate, failFast = false), viewModel.state.value.setup)
        assertEquals(CaseStatus.NotRun, viewModel.status(GapCase.SameTwice))
        assertEquals(children, viewModel.viewModelScope.coroutineContext.job.children.count())

        viewModel.onIntent(GapDemoIntent.Run(GapCase.ProcessorThrows))
        advanceUntilIdle()
        assertEquals(CaseStatus.FailureReportedStillWorking, viewModel.status(GapCase.ProcessorThrows))
    }

    @Test
    fun failFastStopsTheCandidateOnPurposeAndRestartReopensIt() = runTest {
        val viewModel = viewModel()
        viewModel.onIntent(GapDemoIntent.SetCandidate(isOn = true))
        viewModel.onIntent(GapDemoIntent.SetFailFast(isOn = true))
        advanceUntilIdle()

        viewModel.onIntent(GapDemoIntent.Run(GapCase.ReducerThrows))
        advanceUntilIdle()
        assertEquals(CaseStatus.StoppedOnPurpose, viewModel.status(GapCase.ReducerThrows))

        viewModel.onIntent(GapDemoIntent.Restart)
        advanceUntilIdle()
        assertEquals(CaseStatus.NotRun, viewModel.status(GapCase.ReducerThrows))
        assertEquals(GapSetup(GapMode.Candidate, failFast = true), viewModel.state.value.setup)
    }

    @Test
    fun leaveSendTickAndAcknowledgeReachTheLab() = runTest {
        val viewModel = viewModel()
        viewModel.onIntent(GapDemoIntent.SetCandidate(isOn = true))
        advanceUntilIdle()

        viewModel.onIntent(GapDemoIntent.Run(GapCase.SaveThenLeave))
        advanceTimeBy(1.seconds)
        runCurrent()
        assertEquals(CaseStatus.WritingPressLeave, viewModel.status(GapCase.SaveThenLeave))
        viewModel.onIntent(GapDemoIntent.Leave)
        advanceUntilIdle()
        assertEquals(CaseStatus.FinishedAfterLeaving, viewModel.status(GapCase.SaveThenLeave))

        viewModel.onIntent(GapDemoIntent.SendTick)
        advanceUntilIdle()
        assertEquals(CaseStatus.TicksOnly(ticks = 1), viewModel.status(GapCase.UndoOffer))

        viewModel.onIntent(GapDemoIntent.Run(GapCase.UndoOffer))
        advanceUntilIdle()
        assertEquals(CaseStatus.UndoHeld(ticks = 1), viewModel.status(GapCase.UndoOffer))

        viewModel.onIntent(GapDemoIntent.AcknowledgeUndo)
        advanceUntilIdle()
        assertEquals(CaseStatus.UndoAcknowledged(ticks = 1), viewModel.status(GapCase.UndoOffer))
    }

    @Test
    fun clearingTheViewModelEndsTheLabAndItsStore() = runTest {
        val dispatchers = TestAppDispatchers(testScheduler)
        val applicationScope = ApplicationScope(
            CoroutineScope(SupervisorJob(backgroundScope.coroutineContext.job) + dispatchers.io),
        )
        val store = ViewModelStore()
        val viewModel = ViewModelProvider.create(
            store,
            viewModelFactory { initializer { GapDemoViewModel(dispatchers, applicationScope) } },
        )[GapDemoViewModel::class]
        advanceUntilIdle()
        // The sketch's write runs in its Store, so it lives exactly as long as the lab does.
        viewModel.onIntent(GapDemoIntent.Run(GapCase.SaveThenLeave))
        runCurrent()
        val before = currentTime

        store.clear()
        advanceUntilIdle()

        assertEquals(before, currentTime)
    }
}
