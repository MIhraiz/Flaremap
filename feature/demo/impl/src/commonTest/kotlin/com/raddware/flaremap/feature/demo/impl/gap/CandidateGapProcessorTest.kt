package com.raddware.flaremap.feature.demo.impl.gap

import com.raddware.flaremap.core.testing.TestAppDispatchers
import com.raddware.flaremap.feature.demo.impl.candidate.ApplicationScope
import com.raddware.flaremap.feature.demo.impl.candidate.IntentPolicy
import com.raddware.flaremap.feature.demo.impl.sketch.Output
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class CandidateGapProcessorTest {
    private val values = DemoValueRepository()
    private val drafts = DemoDraftRepository()

    private fun processor(writes: DemoWriteRepository = SketchWriteRepository()) =
        CandidateGapProcessor(drafts, writes, values)

    @Test
    fun simpleIntentsEmitTheirOnePartial() = runTest {
        val processor = processor()
        val state = { GapState() }
        assertEquals(listOf(Output.Partial(GapPartial.Started)), processor.process(GapIntent.Start, state).toList())
        assertEquals(
            listOf(Output.Partial(GapPartial.Counted)),
            processor.process(GapIntent.Count, state).toList(),
        )
        assertEquals(
            listOf(Output.Partial(GapPartial.UndoAcknowledged)),
            processor.process(GapIntent.AcknowledgeUndo, state).toList(),
        )
    }

    @Test
    fun throwInProcessorThrowsAndItsFailureOutputIsTheFailedPartial() = runTest {
        val processor = processor()
        assertFailsWith<IllegalStateException> { processor.process(GapIntent.ThrowInProcessor) { GapState() }.toList() }
        assertEquals(
            Output.Partial(GapPartial.ProcessorFailed),
            processor.failureOutput(GapIntent.ThrowInProcessor, IllegalStateException()),
        )
    }

    @Test
    fun saveFormIgnoresTheSnapshotAndReadsStateAfterOpeningTheDraft() = runTest {
        var form = FIRST_DRAFT
        val outputs = mutableListOf<Output<GapPartial, GapEffect>>()
        foreground().launch {
            processor().process(GapIntent.SaveForm(snapshot = FIRST_DRAFT)) { GapState(form = form) }
                .collect { outputs += it }
        }
        runCurrent()
        form = SECOND_DRAFT
        advanceUntilIdle()

        val expected: List<Output<GapPartial, GapEffect>> = listOf(Output.Partial(GapPartial.FormSaved(SECOND_DRAFT)))
        assertEquals(expected, outputs)
    }

    @Test
    fun writeFinishesOnTheApplicationScopeWhenTheCallerIsCancelled() = runTest {
        val applicationScope = ApplicationScope(
            CoroutineScope(SupervisorJob(backgroundScope.coroutineContext.job) + StandardTestDispatcher(testScheduler)),
        )
        val writes = CandidateWriteRepository(applicationScope)
        val caller = backgroundScope.launch { processor(writes).process(GapIntent.Write) { GapState() }.toList() }
        runCurrent()
        caller.cancel()
        advanceUntilIdle()

        assertEquals(WriteStatus.Finished, writes.status.value)
    }

    @Test
    fun offerUndoSendsTheTickThenHoldsTheOfferInState() = runTest {
        assertEquals(
            listOf(Output.Effect(GapEffect.Tick), Output.Partial(GapPartial.UndoOffered)),
            processor().process(GapIntent.OfferUndo) { GapState() }.toList(),
        )
    }

    @Test
    fun observeSubscribesUntilCancelled() = runTest {
        val job = backgroundScope.launch { processor().process(GapIntent.Observe) { GapState() }.toList() }
        runCurrent()
        assertEquals(1, values.subscribers.value)
        job.cancel()
        runCurrent()
        assertEquals(0, values.subscribers.value)
    }

    @Test
    fun thePolicyRunsObserveOnceAndValuesInOrderAndTheRestConcurrently() {
        assertEquals(IntentPolicy.Once("observe"), gapPolicy(GapIntent.Observe))
        assertEquals(IntentPolicy.Ordered("value"), gapPolicy(GapIntent.SetValue(FAST_VALUE)))
        listOf(GapIntent.Start, GapIntent.Count, GapIntent.Write, GapIntent.OfferUndo).forEach {
            assertEquals(IntentPolicy.Concurrent, gapPolicy(it))
        }
    }
}

/** A scope that ends with the test but whose work `advanceUntilIdle` waits for, unlike `backgroundScope`'s. */
private fun TestScope.foreground(): CoroutineScope =
    CoroutineScope(SupervisorJob(backgroundScope.coroutineContext.job) + TestAppDispatchers(testScheduler).main)
