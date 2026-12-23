package com.raddware.flaremap.feature.illnesses.impl.metric

import com.raddware.flaremap.core.data.illnesses.MetricDetails
import com.raddware.flaremap.core.data.illnesses.MetricDirection
import com.raddware.flaremap.core.data.illnesses.MetricType
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.core.mvi.StoreLogic
import com.raddware.flaremap.core.navigation.EditorDraft
import com.raddware.flaremap.core.testing.SequentialIdGenerator
import com.raddware.flaremap.core.testing.StoreHarness
import com.raddware.flaremap.feature.illnesses.impl.FakeIllnessesNavigation
import com.raddware.flaremap.feature.illnesses.impl.FakeIllnessesNavigation.Call
import com.raddware.flaremap.feature.illnesses.impl.editor.MetricAnswer
import com.raddware.flaremap.feature.illnesses.impl.editor.MetricHandBack
import com.raddware.flaremap.feature.illnesses.impl.editor.MetricRequest
import com.raddware.flaremap.feature.illnesses.impl.editor.MetricResult
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

private typealias Harness = StoreHarness<MetricEditorState, MetricEditorIntent, MetricEditorPartial, Nothing>

private const val EDITOR = "editor-1"
private val PUFFS = MetricDetails(MetricType.Count, "Inhaler", required = false, MetricDirection.Higher, unit = "puffs")
private val EDIT = MetricRequest(EDITOR, "m1", PUFFS, stored = PUFFS.copy(unit = null), otherNames = listOf("Itch"))
private val NEW = MetricRequest(EDITOR, metricKey = null, details = null, otherNames = listOf("Itch"))

/** The metric editor's Processor, Reducer and policy on a real Store, with the real hand-back (S802). */
class MetricEditorProcessorTest {
    private val handBack = MetricHandBack(SequentialIdGenerator("request-"))
    private val navigation = FakeIllnessesNavigation()

    private fun TestScope.harness(requestKey: String): Harness = StoreHarness(
        this,
        MetricEditorState(),
        StoreLogic(
            MetricEditorProcessor(requestKey, handBack, navigation),
            MetricEditorReducer,
            ::metricEditorPolicy,
        ),
        startIntents = listOf<MetricEditorIntent>(MetricEditorIntent.Load),
    ).also { advanceUntilIdle() }

    private fun TestScope.send(harness: Harness, vararg intents: MetricEditorIntent) {
        intents.forEach(harness::dispatch)
        advanceUntilIdle()
    }

    private suspend fun results() = handBack.results(EDITOR).first()

    // Loading

    @Test
    fun aDraftMetricFillsTheFormWithWhatIsStoredAndTheOtherNames() = runTest {
        val harness = harness(handBack.open(EDIT))

        val form = MetricForm(MetricType.Count, "Inhaler", required = false, MetricDirection.Higher, "puffs")
        assertEquals(
            MetricEditorState(
                phase = ScreenPhase.Content(),
                form = form,
                loaded = form,
                stored = PUFFS.copy(unit = null),
                otherNames = listOf("Itch"),
            ),
            harness.state,
        )
    }

    @Test
    fun aNewMetricFillsTheFormWithTheDefaults() = runTest {
        val harness = harness(handBack.open(NEW))

        assertEquals(
            MetricEditorState(phase = ScreenPhase.Content(), isNew = true, otherNames = listOf("Itch")),
            harness.state,
        )
    }

    /** A type with no direction leaves "Lower is better" for a switch to one that has it. */
    @Test
    fun aMetricWithNoDirectionFillsTheFirstOne() = runTest {
        val photo = MetricDetails(MetricType.Photo, "Rash", required = true, MetricDirection.None, unit = null)
        val harness = harness(handBack.open(EDIT.copy(details = photo)))

        assertEquals(MetricForm(MetricType.Photo, "Rash"), harness.state.form)
    }

    /** Owner, 2026-12-19 (S855). */
    @Test
    fun aRequestThatIsGoneIsTheEditorsOwnFailureAndOkLeaves() = runTest {
        val harness = harness("gone")

        assertEquals(ScreenPhase.Error(MetricEditorFailure.RequestLost), harness.state.phase)
        send(harness, MetricEditorIntent.Leave)
        assertEquals(listOf<Call>(Call.CloseMetric), navigation.calls)
        assertEquals(listOf("gone"), navigation.closedMetrics, "its own request")
    }

    // Saving

    @Test
    fun saveHandsTheMetricBackAsTheFieldsHoldItAndLeaves() = runTest {
        val request = handBack.open(EDIT)
        val harness = harness(request)

        send(
            harness,
            MetricEditorIntent.NameChanged(" Puffs "),
            MetricEditorIntent.TypeChosen(MetricType.Duration),
            MetricEditorIntent.DirectionChosen(MetricDirection.Lower),
            MetricEditorIntent.UnitChanged("doses"),
            MetricEditorIntent.RequiredChanged(true),
        )
        send(harness, MetricEditorIntent.Save)

        val edited = MetricDetails(MetricType.Duration, "Puffs", required = true, MetricDirection.Lower, unit = null)
        assertEquals(listOf(MetricResult(request, "m1", MetricAnswer.Edited(edited))), results())
        assertEquals(listOf<Call>(Call.CloseMetric), navigation.calls)
    }

    @Test
    fun saveWithNothingChangedHandsTheSameMetricBack() = runTest {
        val request = handBack.open(EDIT)
        val harness = harness(request)

        send(harness, MetricEditorIntent.Save)

        assertEquals(listOf(MetricResult(request, "m1", MetricAnswer.Edited(PUFFS))), results())
    }

    @Test
    fun saveWithABlankOrTakenNameDoesNothing() = runTest {
        val harness = harness(handBack.open(NEW))

        send(harness, MetricEditorIntent.Save)
        send(harness, MetricEditorIntent.NameChanged("itch"))
        send(harness, MetricEditorIntent.Save)

        assertEquals(emptyList(), results())
        assertEquals(emptyList(), navigation.calls)
        assertEquals(null, harness.state.question)
    }

    /** The draft takes the answer at once, so the request is gone while the editor leaves: nothing more is said. */
    @Test
    fun aSecondSaveAfterTheAnswerWasTakenSaysNothing() = runTest {
        val request = handBack.open(EDIT)
        val harness = harness(request)

        send(harness, MetricEditorIntent.Save)
        handBack.consume(request)
        send(harness, MetricEditorIntent.Save)

        assertEquals(null, harness.state.question)
        assertEquals(listOf<Call>(Call.CloseMetric), navigation.calls)
    }

    /** Integrator's choice, 2026-12-19 (S857): a refused hand-back says so and keeps the editor until OK. */
    @Test
    fun anAnswerTheDraftCannotTakeSaysTheRequestIsLostAndLeavesOnOk() = runTest {
        val harness = harness(handBack.open(EDIT))
        handBack.clear(EDITOR)

        send(harness, MetricEditorIntent.NameChanged("Puffs"))
        send(harness, MetricEditorIntent.Save)

        assertEquals(MetricEditorQuestion.RequestLost, harness.state.question)
        assertEquals(ScreenPhase.Content(), harness.state.phase)
        assertEquals(emptyList(), navigation.calls)
        send(harness, MetricEditorIntent.Leave)
        assertEquals(listOf<Call>(Call.CloseMetric), navigation.calls)
    }

    // Removing

    /** Owner, 2026-12-19 (S851): only after the question. It names the metric as it was opened (S864). */
    @Test
    fun removeAsksByNameThenHandsTheRemovalBackAndLeaves() = runTest {
        val request = handBack.open(EDIT)
        val harness = harness(request)

        send(harness, MetricEditorIntent.ConfirmRemove)
        assertEquals(emptyList(), results())
        send(harness, MetricEditorIntent.NameChanged("Puffs"))
        send(harness, MetricEditorIntent.AskRemove)
        assertEquals(MetricEditorQuestion.Remove("Inhaler", saved = true), harness.state.question)
        send(harness, MetricEditorIntent.ConfirmRemove)

        assertEquals(listOf(MetricResult(request, "m1", MetricAnswer.Removed)), results())
        assertEquals(listOf<Call>(Call.CloseMetric), navigation.calls)
    }

    /** Owner, 2026-12-19 (S851): a template's metric, in the draft but never saved, is asked about too. */
    @Test
    fun removingAMetricNeverSavedAsksAsOneWithNoEntries() = runTest {
        val harness = harness(handBack.open(EDIT.copy(stored = null)))

        send(harness, MetricEditorIntent.AskRemove)

        assertEquals(MetricEditorQuestion.Remove("Inhaler", saved = false), harness.state.question)
    }

    @Test
    fun aNewMetricHasNothingToRemove() = runTest {
        val harness = harness(handBack.open(NEW))

        send(harness, MetricEditorIntent.AskRemove)

        assertEquals(null, harness.state.question)
    }

    @Test
    fun dismissingTheRemoveQuestionKeepsTheMetric() = runTest {
        val harness = harness(handBack.open(EDIT))

        send(harness, MetricEditorIntent.AskRemove)
        send(harness, MetricEditorIntent.DismissQuestion)

        assertEquals(null, harness.state.question)
        assertEquals(emptyList(), results())
        assertEquals(emptyList(), navigation.calls)
    }

    // Leaving

    @Test
    fun backLeavesAnUnchangedEditorWithoutAnAnswer() = runTest {
        val harness = harness(handBack.open(EDIT))

        send(harness, MetricEditorIntent.Back())

        assertEquals(listOf<Call>(Call.CloseMetric), navigation.calls)
        assertEquals(emptyList(), results())
    }

    @Test
    fun backWithChangesOrPendingTypingAsksAndDiscardLeavesWithoutAnAnswer() = runTest {
        val harness = harness(handBack.open(EDIT))

        send(harness, MetricEditorIntent.Back(pendingInput = true))
        assertEquals(MetricEditorQuestion.Discard, harness.state.question)
        send(harness, MetricEditorIntent.DismissQuestion)
        send(harness, MetricEditorIntent.NameChanged("Puffs"))
        send(harness, MetricEditorIntent.Back())
        assertEquals(MetricEditorQuestion.Discard, harness.state.question)
        assertEquals(emptyList(), navigation.calls)

        send(harness, MetricEditorIntent.Leave)

        assertEquals(listOf<Call>(Call.CloseMetric), navigation.calls)
        assertEquals(emptyList(), results())
        // Left under another screen it waits: nothing more is taken, so nothing is lost unasked, and it asks no more.
        assertEquals(EditorDraft.Unchanged, harness.state.draft)
        send(harness, MetricEditorIntent.NameChanged("Itch"))
        send(harness, MetricEditorIntent.Save)
        assertEquals("Puffs", harness.state.form.name)
        assertEquals(emptyList(), results())
    }
}
