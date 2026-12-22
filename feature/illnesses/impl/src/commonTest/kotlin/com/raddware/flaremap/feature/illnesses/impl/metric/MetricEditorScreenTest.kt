package com.raddware.flaremap.feature.illnesses.impl.metric

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.v2.runComposeUiTest
import com.raddware.flaremap.core.data.illnesses.MetricDirection
import com.raddware.flaremap.core.data.illnesses.MetricType
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.feature.illnesses.impl.EnglishIllnessesStrings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private val IsHeading = SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)
private val IsRadio = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton)

/** The metric editor draws each state and sends its intents (UI-06, UI-11, UI-12, UI-16, A11Y-03), in English. */
@OptIn(ExperimentalTestApi::class)
class MetricEditorScreenTest {
    private val strings = EnglishIllnessesStrings
    private val editor = strings.editor
    private val metric = strings.metricEditor
    private val count = MetricForm(MetricType.Count, "Inhaler", unit = "puffs")
    private val editing = MetricEditorState(
        phase = ScreenPhase.Content(),
        form = count,
        loaded = count,
        stored = count.details,
        otherNames = listOf("Itch"),
    )
    private val adding = MetricEditorState(phase = ScreenPhase.Content(), isNew = true, otherNames = listOf("Itch"))
    private val intents = mutableListOf<MetricEditorIntent>()
    private var state by mutableStateOf(editing)

    /** Shows [initial] with the fields' intents applied to it, as a Store would, and every intent recorded. */
    private fun ComposeUiTest.show(initial: MetricEditorState) {
        state = initial
        setContent {
            AppTheme(darkTheme = false) {
                MetricEditorScreen(
                    state = state,
                    onIntent = { intent ->
                        intents += intent
                        partialOf(intent)?.let { state = MetricEditorReducer.reduce(state, it) }
                    },
                )
            }
        }
        waitForIdle()
    }

    private fun partialOf(intent: MetricEditorIntent): MetricEditorPartial? = when (intent) {
        is MetricEditorIntent.NameChanged -> MetricEditorPartial.NameChanged(intent.name)
        is MetricEditorIntent.TypeChosen -> MetricEditorPartial.TypeChosen(intent.type)
        is MetricEditorIntent.DirectionChosen -> MetricEditorPartial.DirectionChosen(intent.direction)
        is MetricEditorIntent.UnitChanged -> MetricEditorPartial.UnitChanged(intent.unit)
        is MetricEditorIntent.RequiredChanged -> MetricEditorPartial.RequiredChanged(intent.required)
        is MetricEditorIntent.InputPending -> MetricEditorPartial.InputPending(intent.isPending)
        else -> null
    }

    private fun ComposeUiTest.field(label: String) = onNode(hasSetTextAction() and hasText(label))

    private fun ComposeUiTest.radio(label: String) = onNode(IsRadio and hasText(label))

    private fun typeName(type: MetricType) = editor.metricLine(type, MetricDirection.None, unit = null)

    @Test
    fun theTitleSaysWhetherTheMetricIsNew() = runComposeUiTest {
        show(adding)
        onNodeWithText(metric.newTitle).assertIsDisplayed()
        state = editing
        waitForIdle()
        onNodeWithText(metric.editTitle).assertIsDisplayed()
    }

    /**
     * Whether the metric is new is not known until it loads, and never when the request is lost. The title is still
     * there as the heading a screen reader finds; Material names the sheet and the dialog themselves (A11Y-03).
     */
    @Test
    fun withNothingLoadedTheTitleSaysNeitherNewNorEdit() = runComposeUiTest {
        assertTrue(metric.loadingTitle.isNotBlank())
        show(MetricEditorState())
        for (phase in listOf(ScreenPhase.Loading, ScreenPhase.Error(MetricEditorFailure.RequestLost))) {
            state = MetricEditorState(phase = phase)
            waitForIdle()

            onNodeWithText(metric.loadingTitle).assert(IsHeading)
            onNodeWithText(metric.newTitle).assertDoesNotExist()
            onNodeWithText(metric.editTitle).assertDoesNotExist()
        }
    }

    @Test
    fun theFieldsShowTheMetric() = runComposeUiTest {
        show(editing)

        field(editor.nameLabel).assertTextContains("Inhaler")
        field(metric.unitLabel).assertTextContains("puffs")
        radio(typeName(MetricType.Count)).assertIsSelected()
        radio(metric.lowerIsBetter).assertIsSelected()
        onNodeWithText(metric.requiredInCheckIn).assertIsOn()
    }

    @Test
    fun theEightTypesAreOfferedAndEachSendsItself() = runComposeUiTest {
        show(adding)

        for (type in MetricType.entries) {
            radio(typeName(type)).performScrollTo().performClick()
            radio(typeName(type)).assertIsSelected()
        }

        assertEquals(
            MetricType.entries.map { MetricEditorIntent.TypeChosen(it) },
            intents.filterIsInstance<MetricEditorIntent.TypeChosen>(),
        )
    }

    /** Direction only for scale, count and duration; a unit only for a count (Q7). */
    @Test
    fun theSettingsShownAreTheTypes() = runComposeUiTest {
        show(adding)
        for (type in MetricType.entries) {
            state = adding.copy(form = MetricForm(type))
            waitForIdle()

            val directed = type in listOf(MetricType.Scale, MetricType.Count, MetricType.Duration)
            onNodeWithText(metric.inChartsLabel).run { if (directed) assertExists() else assertDoesNotExist() }
            field(metric.unitLabel).run { if (type == MetricType.Count) assertExists() else assertDoesNotExist() }
        }
    }

    @Test
    fun theDirectionAndTheSwitchSendTheirIntents() = runComposeUiTest {
        show(editing)

        radio(metric.higherIsBetter).performScrollTo().performClick()
        radio(metric.higherIsBetter).assertIsSelected()
        onNodeWithText(metric.requiredInCheckIn).performScrollTo().performClick()
        onNodeWithText(metric.requiredInCheckIn).assertIsOff()

        assertEquals(
            listOf(
                MetricEditorIntent.DirectionChosen(MetricDirection.Higher),
                MetricEditorIntent.RequiredChanged(false),
            ),
            intents.toList(),
        )
    }

    /** UI-12: Save waits for the typing of either field to reach State. */
    @Test
    fun saveWaitsForANameAndForBothFieldsTyping() = runComposeUiTest {
        mainClock.autoAdvance = false
        show(adding.copy(form = MetricForm(MetricType.Count)))
        onNodeWithText(editor.save).assertIsNotEnabled()

        field(editor.nameLabel).performTextReplacement("Inhaler")
        mainClock.advanceTimeByFrame()
        onNodeWithText(editor.save).assertIsNotEnabled()
        mainClock.advanceTimeBy(400)
        waitForIdle()
        onNodeWithText(editor.save).assertIsEnabled()

        field(metric.unitLabel).performTextReplacement("puffs")
        mainClock.advanceTimeByFrame()
        onNodeWithText(editor.save).assertIsNotEnabled()
        mainClock.advanceTimeBy(400)
        waitForIdle()
        onNodeWithText(editor.save).assertIsEnabled().performClick()

        assertEquals(MetricEditorIntent.Save, intents.last())
        assertEquals("puffs", state.form.unit)
    }

    /** Owner, 2026-12-19 (S856): opened on such a name, so no typing is pending, and Save is on once it is free. */
    @Test
    fun aNameAnotherMetricHasIsSaidUnderTheFieldAndSaveWaits() = runComposeUiTest {
        show(editing.copy(form = count.copy(name = "itch")))

        onNodeWithText(metric.nameTaken, substring = true).assertExists()
        onNodeWithText(editor.save).assertIsNotEnabled()

        field(editor.nameLabel).performTextReplacement("Puffer")
        waitUntil { state.form.name == "Puffer" }
        waitForIdle()

        onNodeWithText(metric.nameTaken, substring = true).assertDoesNotExist()
        onNodeWithText(editor.save).assertIsEnabled()
    }

    /** Owner, 2026-12-19 (S852). */
    @Test
    fun theEarlierEntriesLineFollowsTheChange() = runComposeUiTest {
        show(editing)
        onNodeWithText(metric.earlierEntriesKeepUnit).assertDoesNotExist()
        onNodeWithText(metric.earlierEntriesKeepType).assertDoesNotExist()

        state = editing.copy(form = count.copy(unit = "doses"))
        waitForIdle()
        onNodeWithText(metric.earlierEntriesKeepUnit).assertExists()
        onNodeWithText(metric.earlierEntriesKeepType).assertDoesNotExist()

        state = editing.copy(form = count.copy(type = MetricType.Photo))
        waitForIdle()
        onNodeWithText(metric.earlierEntriesKeepType).assertExists()
        onNodeWithText(metric.earlierEntriesKeepUnit).assertDoesNotExist()
    }

    @Test
    fun removeIsOfferedOnlyForAMetricTheDraftHas() = runComposeUiTest {
        show(adding)
        onNodeWithText(metric.removeMetric).assertDoesNotExist()

        state = editing
        waitForIdle()
        onNodeWithText(metric.removeMetric).performScrollTo().performClick()

        assertEquals(listOf<MetricEditorIntent>(MetricEditorIntent.AskRemove), intents.toList())
    }

    @Test
    fun theRemoveQuestionNamesTheMetricAndEachAnswerSendsItsIntent() = runComposeUiTest {
        show(editing.copy(question = MetricEditorQuestion.Remove("Inhaler", saved = true)))

        onNodeWithText(metric.removeTitle("Inhaler")).assertIsDisplayed()
        onNodeWithText(metric.removeBody).assertIsDisplayed()
        onNodeWithText(editor.cancel).performClick()
        onNodeWithText(metric.remove).performClick()

        assertEquals(
            listOf<MetricEditorIntent>(MetricEditorIntent.DismissQuestion, MetricEditorIntent.ConfirmRemove),
            intents.toList(),
        )
    }

    /** Owner, 2026-12-19 (S851). */
    @Test
    fun theRemoveQuestionForAMetricNeverSavedSaysNothingOfEntries() = runComposeUiTest {
        show(editing.copy(stored = null, question = MetricEditorQuestion.Remove("Inhaler", saved = false)))

        onNodeWithText(metric.removeTitle("Inhaler")).assertIsDisplayed()
        onNodeWithText(metric.removeBody).assertDoesNotExist()
        onNodeWithText(metric.remove).performClick()

        assertEquals(listOf<MetricEditorIntent>(MetricEditorIntent.ConfirmRemove), intents.toList())
    }

    @Test
    fun theDiscardQuestionKeepsEditingOrLeaves() = runComposeUiTest {
        show(editing.copy(question = MetricEditorQuestion.Discard))

        onNodeWithText(editor.discardTitle).assertIsDisplayed()
        onNodeWithText(metric.discardBody).assertIsDisplayed()
        onNodeWithText(editor.keepEditing).performClick()
        onNodeWithText(editor.discard).performClick()

        assertEquals(
            listOf<MetricEditorIntent>(MetricEditorIntent.DismissQuestion, MetricEditorIntent.Leave),
            intents.toList(),
        )
    }

    /** The dialog of S855 (owner, 2026-12-19) with nothing loaded, and over a form whose answer was refused (S857). */
    @Test
    fun aLostRequestIsADialogWhoseOkLeaves() = runComposeUiTest {
        val lost = MetricEditorState(phase = ScreenPhase.Error(MetricEditorFailure.RequestLost))
        show(lost)
        for (shown in listOf(lost, editing.copy(question = MetricEditorQuestion.RequestLost))) {
            intents.clear()
            state = shown
            waitForIdle()

            onNodeWithText(metric.requestLostTitle).assertIsDisplayed()
            onNodeWithText(metric.requestLostBody).assertIsDisplayed()
            onNodeWithText(metric.ok).performClick()

            assertEquals(listOf<MetricEditorIntent>(MetricEditorIntent.Leave), intents.toList())
        }
    }

    @Test
    fun closeSendsBackAndSaysWhetherTypingIsPending() = runComposeUiTest {
        mainClock.autoAdvance = false
        show(editing)

        onNodeWithContentDescription(strings.close).performClick()
        field(metric.unitLabel).performTextReplacement("doses")
        waitForIdle()
        onNodeWithContentDescription(strings.close).performClick()

        assertEquals(
            listOf(MetricEditorIntent.Back(), MetricEditorIntent.Back(pendingInput = true)),
            intents.filterIsInstance<MetricEditorIntent.Back>(),
        )
    }

    /** Each field tells the editor it holds typing, and when that has reached State (owner, 2026-12-22, S1041). */
    @Test
    fun eachFieldReportsItsTypingUntilItHasReachedState() = runComposeUiTest {
        mainClock.autoAdvance = false
        show(editing)

        for (label in listOf(editor.nameLabel, metric.unitLabel)) {
            intents.clear()
            field(label).performTextReplacement("Doses")
            mainClock.advanceTimeByFrame()
            assertEquals(true, state.hasPendingInput, label)
            mainClock.advanceTimeBy(400)
            waitForIdle()

            val reports = intents.filterIsInstance<MetricEditorIntent.InputPending>().map { it.isPending }
            assertEquals(listOf(true, false), reports)
            assertEquals(false, state.hasPendingInput, label)
        }
    }

    /** The unit field goes with a type that has no unit: its typing is sent and nothing is pending any more. */
    @Test
    fun aUnitFieldThatGoesWithinThePauseSendsItsTextAndReportsNothingPending() = runComposeUiTest {
        mainClock.autoAdvance = false
        show(editing)

        field(metric.unitLabel).performTextReplacement("doses")
        mainClock.advanceTimeByFrame()
        radio(typeName(MetricType.Scale)).performClick()
        mainClock.advanceTimeByFrame()
        waitForIdle()

        field(metric.unitLabel).assertDoesNotExist()
        assertEquals("doses", state.form.unit)
        assertEquals(false, state.hasPendingInput)
    }

    /** Once the draft has taken the answer, Save is not offered again, even while the sheet is still there. */
    @Test
    fun anAnsweredEditorOffersNoSave() = runComposeUiTest {
        show(editing.copy(form = count.copy(name = "Puffs"), finished = true))

        onNodeWithText(editor.save).assertIsNotEnabled()
    }

    @Test
    fun withNothingLoadedThereIsNoSave() = runComposeUiTest {
        show(MetricEditorState())
        onNodeWithText(editor.save).assertDoesNotExist()
        state = MetricEditorState(phase = ScreenPhase.Error(ScreenError.Unexpected))
        waitForIdle()
        onNodeWithText(editor.save).assertDoesNotExist()
        onNodeWithText(metric.requestLostTitle).assertDoesNotExist()
    }
}
