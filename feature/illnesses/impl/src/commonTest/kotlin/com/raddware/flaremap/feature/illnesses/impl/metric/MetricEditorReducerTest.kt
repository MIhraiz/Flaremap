package com.raddware.flaremap.feature.illnesses.impl.metric

import com.raddware.flaremap.core.data.illnesses.MetricDirection
import com.raddware.flaremap.core.data.illnesses.MetricType
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase
import kotlin.test.Test
import kotlin.test.assertEquals

/** The metric editor's State changes, each from one partial (MVI-05). */
class MetricEditorReducerTest {
    private val itch = MetricForm(name = "Itch", direction = MetricDirection.Higher)
    private val loaded =
        MetricEditorPartial.Loaded(itch, isNew = false, stored = itch.details, otherNames = listOf("Sleep"))
    private val shown = reduce(MetricEditorState(), loaded)

    private fun reduce(state: MetricEditorState, vararg partials: MetricEditorPartial) =
        partials.fold(state) { current, partial -> MetricEditorReducer.reduce(current, partial) }

    @Test
    fun theFirstLoadFillsTheForm() {
        assertEquals(
            MetricEditorState(
                phase = ScreenPhase.Content(),
                isNew = false,
                form = itch,
                loaded = itch,
                stored = itch.details,
                otherNames = listOf("Sleep"),
            ),
            shown,
        )
    }

    @Test
    fun aLaterLoadOrFailureNeverTouchesTheForm() {
        val typed = reduce(shown, MetricEditorPartial.NameChanged("Itching"))

        assertEquals(typed, reduce(typed, loaded))
        assertEquals(typed, reduce(typed, MetricEditorPartial.Failed(MetricEditorFailure.RequestLost)))
    }

    @Test
    fun aFailedLoadIsTheErrorPhase() {
        for (error in listOf(MetricEditorFailure.RequestLost, ScreenError.Unexpected)) {
            assertEquals(
                MetricEditorState(phase = ScreenPhase.Error(error)),
                reduce(MetricEditorState(), MetricEditorPartial.Failed(error)),
            )
        }
    }

    @Test
    fun eachFieldChangesOnlyItself() {
        val changes = mapOf(
            MetricEditorPartial.NameChanged("Itching") to itch.copy(name = "Itching"),
            MetricEditorPartial.TypeChosen(MetricType.Count) to itch.copy(type = MetricType.Count),
            MetricEditorPartial.DirectionChosen(MetricDirection.Lower) to itch.copy(direction = MetricDirection.Lower),
            MetricEditorPartial.UnitChanged("puffs") to itch.copy(unit = "puffs"),
            MetricEditorPartial.RequiredChanged(false) to itch.copy(required = false),
        )
        for ((partial, form) in changes) {
            assertEquals(shown.copy(form = form), reduce(shown, partial), "$partial")
        }
    }

    /** MVI-06: each field's change, in each State that shows no form or has given its answer. */
    @Test
    fun noFieldChangesWhileLoadingOnAnErrorOrOnceFinished() {
        val states = listOf(
            MetricEditorState(),
            MetricEditorState(phase = ScreenPhase.Error(MetricEditorFailure.RequestLost)),
            reduce(shown, MetricEditorPartial.Finished),
        )
        val changes = listOf(
            MetricEditorPartial.NameChanged("Itching"),
            MetricEditorPartial.TypeChosen(MetricType.Count),
            MetricEditorPartial.DirectionChosen(MetricDirection.Higher),
            MetricEditorPartial.DirectionChosen(MetricDirection.Lower),
            MetricEditorPartial.UnitChanged("puffs"),
            MetricEditorPartial.RequiredChanged(false),
        )
        for (state in states) {
            for (change in changes) assertEquals(state, reduce(state, change), "$change on ${state.phase}")
        }
    }

    /** MVI-06: a field's report of pending typing, in every phase, the answered one included, changes that alone. */
    @Test
    fun pendingTypingIsRecordedInEveryPhaseAndChangesNothingElse() {
        val states = listOf(
            MetricEditorState(),
            MetricEditorState(phase = ScreenPhase.Error(MetricEditorFailure.RequestLost)),
            shown,
            reduce(shown, MetricEditorPartial.Asked(MetricEditorQuestion.Discard)),
            reduce(shown, MetricEditorPartial.Finished),
        )
        for (state in states) {
            for (pending in listOf(true, false)) {
                val before = state.copy(hasPendingInput = !pending)
                val after = reduce(before, MetricEditorPartial.InputPending(pending))
                assertEquals(before.copy(hasPendingInput = pending), after)
            }
        }
    }

    /** "Try again" after a failed load fills the form as a first load does. */
    @Test
    fun aLoadAfterAFailureFillsTheForm() {
        assertEquals(shown, reduce(MetricEditorState(), MetricEditorPartial.Failed(ScreenError.Unexpected), loaded))
    }

    /** Switching to a type without them and back finds the direction and the unit as they were (S861). */
    @Test
    fun theDirectionAndTheUnitAreKeptAcrossASwitchOfType() {
        val count = reduce(
            shown,
            MetricEditorPartial.TypeChosen(MetricType.Count),
            MetricEditorPartial.UnitChanged("puffs"),
        )

        val back = reduce(
            count,
            MetricEditorPartial.TypeChosen(MetricType.Photo),
            MetricEditorPartial.TypeChosen(MetricType.Count),
        )

        assertEquals(count, back)
    }

    @Test
    fun aQuestionIsAskedAndDismissedWithTheFormKept() {
        val asked = reduce(shown, MetricEditorPartial.Asked(MetricEditorQuestion.Discard))

        assertEquals(shown.copy(question = MetricEditorQuestion.Discard), asked)
        assertEquals(shown, reduce(asked, MetricEditorPartial.QuestionDismissed))
    }

    @Test
    fun onceFinishedTheQuestionIsGoneAndNothingChangesTheForm() {
        val finished = reduce(
            shown,
            MetricEditorPartial.Asked(MetricEditorQuestion.Remove("Itch", saved = true)),
            MetricEditorPartial.Finished,
        )

        assertEquals(shown.copy(finished = true), finished)
        assertEquals(finished, reduce(finished, MetricEditorPartial.NameChanged("Late")))
    }
}
