package com.raddware.flaremap.feature.demo.impl.gap

import com.raddware.flaremap.core.mvi.ScreenPhase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** Every partial in each phase the demo uses (MVI-06). */
class GapReducerTest {
    private val reducer = GapReducer()

    private val loading = GapState()
    private val content = GapState(phase = ScreenPhase.Content(), count = 4, offersMade = 1, undoOffered = true)

    private val table: List<Pair<GapPartial, (GapState) -> GapState>> = listOf(
        GapPartial.Started to { it.copy(phase = ScreenPhase.Content()) },
        GapPartial.ProcessorFailed to { it.copy(processorFailures = it.processorFailures + 1) },
        GapPartial.StillWorking to { it.copy(stillWorking = it.stillWorking + 1) },
        GapPartial.Counted to { it.copy(count = it.count + 1) },
        GapPartial.FormEdited(SECOND_DRAFT) to { it.copy(form = SECOND_DRAFT) },
        GapPartial.FormSaved(FIRST_DRAFT) to { it.copy(saved = FIRST_DRAFT, saves = it.saves + 1) },
        GapPartial.ValueSet(SLOW_VALUE) to { it.copy(value = SLOW_VALUE, valuesApplied = it.valuesApplied + 1) },
        GapPartial.UndoOffered to { it.copy(undoOffered = true, offersMade = it.offersMade + 1) },
        GapPartial.OfferSent to { it.copy(offersMade = it.offersMade + 1) },
        GapPartial.UndoAcknowledged to { it.copy(undoOffered = false) },
    )

    @Test
    fun eachPartialChangesOnlyItsFieldsInLoadingAndInContent() {
        listOf(loading, content).forEach { state ->
            table.forEach { (partial, expected) ->
                assertEquals(expected(state), reducer.reduce(state, partial), "$partial in ${state.phase}")
            }
        }
    }

    @Test
    fun startedMovesLoadingToContentAndKeepsContentAsItIs() {
        assertEquals(ScreenPhase.Content(), reducer.reduce(loading, GapPartial.Started).phase)
        assertEquals(content, reducer.reduce(content, GapPartial.Started))
    }

    @Test
    fun acknowledgingWithoutAnOfferIsANoOp() {
        assertEquals(loading, reducer.reduce(loading, GapPartial.UndoAcknowledged))
    }

    @Test
    fun theUnreduciblePartialThrowsOnPurposeForGap2() {
        listOf(loading, content).forEach { state ->
            assertFailsWith<IllegalStateException> { reducer.reduce(state, GapPartial.Unreducible) }
        }
    }
}
