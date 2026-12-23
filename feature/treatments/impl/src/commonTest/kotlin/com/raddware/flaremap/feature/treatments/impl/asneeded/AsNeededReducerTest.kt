package com.raddware.flaremap.feature.treatments.impl.asneeded

import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase
import kotlin.test.Test
import kotlin.test.assertEquals

/** Every partial of the as-needed log over every phase (MVI-06). */
class AsNeededReducerTest {
    private val loading = AsNeededState()
    private val content = AsNeededState(ScreenPhase.Content(), name = "Pill", reason = "Itch")
    private val didNotLoad = loading.copy(phase = ScreenPhase.Error(AsNeededFailure.DidNotLoad))
    private val removed = content.copy(phase = ScreenPhase.Error(AsNeededFailure.Removed))
    private val saving = content.copy(saving = true)
    private val asked = content.copy(confirmDiscard = true)
    private val failed = content.copy(error = AsNeededError.SaveFailed)
    private val left = content.copy(hasLeft = true)
    private val nothingShown = listOf(loading, didNotLoad, removed)
    private val shown = listOf(content, saving, asked, failed)
    private val staying = nothingShown + shown
    private val editable = listOf(content, asked, failed)
    private val tooLong = "x".repeat(201)

    private fun reduce(state: AsNeededState, partial: AsNeededPartial) = AsNeededReducer.reduce(state, partial)

    /** Reduces [partial] over every log that has not left: [expected] of the states in [changed], else no change. */
    private fun assertChanges(
        partial: AsNeededPartial,
        changed: List<AsNeededState>,
        expected: (AsNeededState) -> AsNeededState,
    ) {
        for (state in staying) {
            assertEquals(if (state in changed) expected(state) else state, reduce(state, partial), "$partial on $state")
        }
    }

    @Test
    fun loadingAndAFailureNeverTakeTheFormAway() {
        assertChanges(AsNeededPartial.Loading, nothingShown) { it.copy(phase = ScreenPhase.Loading) }
        assertChanges(AsNeededPartial.Failed(ScreenError.Unexpected), nothingShown) {
            it.copy(phase = ScreenPhase.Error(ScreenError.Unexpected))
        }
    }

    @Test
    fun aLoadedNameShowsTheFormInEveryPhaseAndKeepsWhatWasTyped() {
        assertChanges(AsNeededPartial.Loaded("Tablet"), staying) {
            it.copy(phase = ScreenPhase.Content(), name = "Tablet")
        }
    }

    @Test
    fun aRemovedTreatmentReplacesTheFormInEveryPhaseAndEndsTheSaveAndTheQuestion() {
        assertChanges(AsNeededPartial.Removed, staying) {
            it.copy(phase = ScreenPhase.Error(AsNeededFailure.Removed), saving = false, confirmDiscard = false)
        }
    }

    @Test
    fun theReasonChangesOnlyOnAShownFormWithNoSaveRunning() {
        assertChanges(AsNeededPartial.ReasonChanged("Rash"), editable) { it.copy(reason = "Rash") }
    }

    @Test
    fun theTooLongErrorGoesOnlyOnceTheReasonFits() {
        val refused = content.copy(reason = tooLong, error = AsNeededError.ReasonTooLong)

        assertEquals(AsNeededError.ReasonTooLong, reduce(refused, AsNeededPartial.ReasonChanged(tooLong + "x")).error)
        assertEquals(null, reduce(refused, AsNeededPartial.ReasonChanged("Itch")).error)
    }

    @Test
    fun aSaveStartsAndIsRefusedOnlyOnAShownForm() {
        assertChanges(AsNeededPartial.Saving, shown) { it.copy(saving = true, error = null, confirmDiscard = false) }
        assertChanges(AsNeededPartial.Rejected(AsNeededError.NotInUse), shown) {
            it.copy(saving = false, error = AsNeededError.NotInUse)
        }
    }

    @Test
    fun theDiscardQuestionOpensOnlyOnAShownFormAndClosesAnywhere() {
        assertChanges(AsNeededPartial.DiscardAsked, editable) { it.copy(confirmDiscard = true) }
        assertChanges(AsNeededPartial.DiscardDismissed, staying) { it.copy(confirmDiscard = false) }
    }

    @Test
    fun leavingEndsTheSaveAndTheQuestionInEveryPhase() {
        assertChanges(AsNeededPartial.Left, staying) {
            it.copy(hasLeft = true, saving = false, confirmDiscard = false)
        }
    }

    @Test
    fun aLogThatHasLeftChangesNoMore() {
        val partials = listOf(
            AsNeededPartial.Loading,
            AsNeededPartial.Loaded("Tablet"),
            AsNeededPartial.Failed(ScreenError.Unexpected),
            AsNeededPartial.Removed,
            AsNeededPartial.ReasonChanged("Rash"),
            AsNeededPartial.Saving,
            AsNeededPartial.Rejected(AsNeededError.SaveFailed),
            AsNeededPartial.DiscardAsked,
            AsNeededPartial.DiscardDismissed,
            AsNeededPartial.Left,
        )
        for (partial in partials) assertEquals(left, reduce(left, partial), "$partial")
        assertEquals(AsNeededBack.Wait, left.backAction(pendingInput = true))
    }
}
