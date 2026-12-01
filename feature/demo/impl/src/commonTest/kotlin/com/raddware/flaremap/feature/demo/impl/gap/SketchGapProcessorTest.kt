package com.raddware.flaremap.feature.demo.impl.gap

import com.raddware.flaremap.feature.demo.impl.sketch.Output
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class SketchGapProcessorTest {
    private val values = DemoValueRepository()
    private val writes = SketchWriteRepository()
    private val processor = SketchGapProcessor(DemoDraftRepository(), writes, values)

    private suspend fun outputs(intent: GapIntent) = processor.process(intent).toList()

    @Test
    fun simpleIntentsEmitTheirOnePartial() = runTest {
        assertEquals(listOf(Output.Partial(GapPartial.Started)), outputs(GapIntent.Start))
        assertEquals(listOf(Output.Partial(GapPartial.StillWorking)), outputs(GapIntent.CheckStillWorking))
        assertEquals(listOf(Output.Partial(GapPartial.Counted)), outputs(GapIntent.Count))
        assertEquals(listOf(Output.Partial(GapPartial.Unreducible)), outputs(GapIntent.ThrowInReducer))
        assertEquals(
            listOf(Output.Partial(GapPartial.FormEdited(SECOND_DRAFT))),
            outputs(GapIntent.EditForm(SECOND_DRAFT)),
        )
    }

    @Test
    fun throwInProcessorThrows() = runTest {
        assertFailsWith<IllegalStateException> { outputs(GapIntent.ThrowInProcessor) }
    }

    @Test
    fun saveFormSavesTheSnapshotAfterOpeningTheDraft() = runTest {
        assertEquals(
            listOf(Output.Partial(GapPartial.FormSaved(FIRST_DRAFT))),
            outputs(GapIntent.SaveForm(snapshot = FIRST_DRAFT)),
        )
        assertEquals(DRAFT_OPEN_TIME.inWholeMilliseconds, currentTime)
    }

    @Test
    fun writeRunsTheWriteInTheCaller() = runTest {
        assertEquals(emptyList(), outputs(GapIntent.Write))
        assertEquals(WriteStatus.Finished, writes.status.value)
        assertEquals(WRITE_TIME.inWholeMilliseconds, currentTime)
    }

    @Test
    fun setValueAppliesTheValueAfterItsWrite() = runTest {
        assertEquals(listOf(Output.Partial(GapPartial.ValueSet(SLOW_VALUE))), outputs(GapIntent.SetValue(SLOW_VALUE)))
        assertEquals((VALUE_WRITE_STEP * SLOW_VALUE).inWholeMilliseconds, currentTime)
    }

    @Test
    fun observeSubscribesUntilCancelled() = runTest { assertObserveSubscribes() }

    @Test
    fun offerUndoSendsTheOfferAsAnEffectThenTheTickThenCountsIt() = runTest {
        assertEquals(
            listOf(
                Output.Effect(GapEffect.UndoOffer),
                Output.Effect(GapEffect.Tick),
                Output.Partial(GapPartial.OfferSent),
            ),
            outputs(GapIntent.OfferUndo),
        )
        assertEquals(emptyList(), outputs(GapIntent.AcknowledgeUndo))
    }

    private fun TestScope.assertObserveSubscribes() {
        val job = backgroundScope.launch { processor.process(GapIntent.Observe).toList() }
        runCurrent()
        assertEquals(1, values.subscribers.value)
        job.cancel()
        runCurrent()
        assertEquals(0, values.subscribers.value)
    }
}
