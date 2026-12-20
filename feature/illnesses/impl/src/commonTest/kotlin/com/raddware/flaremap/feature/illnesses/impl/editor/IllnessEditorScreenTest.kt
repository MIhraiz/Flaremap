package com.raddware.flaremap.feature.illnesses.impl.editor

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.ProgressBarRangeInfo.Companion.Indeterminate
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.v2.runComposeUiTest
import com.raddware.flaremap.core.data.illnesses.MetricDetails
import com.raddware.flaremap.core.data.illnesses.MetricDirection
import com.raddware.flaremap.core.data.illnesses.MetricType
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.feature.illnesses.impl.EnglishIllnessesStrings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val SWITCH_TAG = "AppMetricRow.switch"
private val IsInProgress = SemanticsMatcher.expectValue(SemanticsProperties.ProgressBarRangeInfo, Indeterminate)
private const val MOVE_UP = "Move up"
private const val MOVE_DOWN = "Move down"

/** The editor draws each phase and sends its intents (UI-06, UI-11, UI-12, UI-16, A11Y-03), in English. */
class IllnessEditorScreenTest {
    private val strings = EnglishIllnessesStrings
    private val editor = strings.editor
    private val form = IllnessForm(
        name = "Eczema",
        accent = Accent.Blue,
        shape = IdentityShape.Arch,
        metrics = listOf(
            draft("m1", "Itch", required = true),
            draft("m2", "Rash", required = false),
            draft("m3", "Sleep", required = false),
        ),
    )
    private val editing =
        IllnessEditorState(phase = ScreenPhase.Content(), illnessId = "i1", form = form, loaded = form)
    private val adding = IllnessEditorState(phase = ScreenPhase.Content())
    private val archived = editing.copy(archived = true)
    private val intents = mutableListOf<IllnessEditorIntent>()

    private fun draft(key: String, name: String, required: Boolean) =
        DraftMetric(key, key, MetricDetails(MetricType.Scale, name, required, MetricDirection.Lower, unit = null))

    /**
     * Shows [initial] with the form's field intents applied to it, as a Store would, and every intent recorded; the
     * State shown is returned, for a test to change.
     */
    private fun ComposeUiTest.show(initial: IllnessEditorState): MutableState<IllnessEditorState> {
        val shown = mutableStateOf(initial)
        var state by shown
        setContent {
            AppTheme(darkTheme = false) {
                IllnessEditorScreen(
                    state = state,
                    onIntent = { intent ->
                        intents += intent
                        state = when (intent) {
                            is IllnessEditorIntent.NameChanged ->
                                IllnessEditorReducer.reduce(
                                    state,
                                    IllnessEditorPartial.NameChanged(intent.name, intent.revision),
                                )

                            is IllnessEditorIntent.InputPending ->
                                IllnessEditorReducer.reduce(state, IllnessEditorPartial.InputPending(intent.isPending))

                            is IllnessEditorIntent.AccentChosen ->
                                IllnessEditorReducer.reduce(state, IllnessEditorPartial.AccentChosen(intent.accent))

                            is IllnessEditorIntent.ShapeChosen ->
                                IllnessEditorReducer.reduce(state, IllnessEditorPartial.ShapeChosen(intent.shape))

                            else -> state
                        }
                    },
                )
            }
        }
        waitForIdle()
        return shown
    }

    private fun ComposeUiTest.nameField() = onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.EditableText))

    private fun selected(text: String) = SemanticsMatcher.expectValue(SemanticsProperties.Selected, true) and
        hasText(text)

    private fun ComposeUiTest.handleActions(name: String) = onNodeWithContentDescription(editor.reorder(name))
        .fetchSemanticsNode().config.getOrNull(SemanticsActions.CustomActions).orEmpty()

    @Test
    fun titlesFollowTheIllness() = runComposeUiTest {
        show(adding)
        onNodeWithText(editor.newTitle).assertIsDisplayed()
        show(editing)
        onNodeWithText(editor.editTitle).assertIsDisplayed()
    }

    @Test
    fun theArchivedTitleShowsForAnArchivedIllness() = runComposeUiTest {
        show(archived)
        onNodeWithText(editor.archivedTitle).assertIsDisplayed()
    }

    /** Owner, 2026-12-19 (S998): at most 720dp wide, at the start, also where the window is wider. */
    @Test
    fun theFieldsAndSaveAreAtMost720Wide() = runComposeUiTest {
        show(editing)
        val root = onRoot().getUnclippedBoundsInRoot()
        assertTrue((root.right - root.left).value > 900f, "A window wide enough to show it: $root")

        for (node in listOf(nameField(), onNodeWithText(editor.save))) {
            val bounds = node.getUnclippedBoundsInRoot()
            assertEquals(720f, (bounds.right - bounds.left).value, 0.5f)
            assertTrue(bounds.left.value < 33f, "At the start: $bounds")
        }
    }

    /** Owner, 2026-12-19 (S850): a full screen; the fields scroll and Save stays at the bottom. */
    @Test
    fun theFormFillsTheScreenAndScrollsOverSave() = runComposeUiTest {
        show(editing)
        val root = onRoot().getUnclippedBoundsInRoot()
        val save = onNodeWithText(editor.save).getUnclippedBoundsInRoot()
        val heading = onNodeWithText(editor.metricsHeading).getUnclippedBoundsInRoot()
        assertTrue(root.bottom - save.bottom < save.bottom - save.top, "Save at the bottom: $save in $root")

        onNodeWithText(editor.archiveIllness).performScrollTo()

        assertEquals(save, onNodeWithText(editor.save).getUnclippedBoundsInRoot(), "Save does not scroll")
        val scrolled = onNodeWithText(editor.metricsHeading).getUnclippedBoundsInRoot()
        assertTrue(scrolled.top < heading.top, "the fields do")
        val archive = onNodeWithText(editor.archiveIllness).getUnclippedBoundsInRoot()
        assertTrue(archive.bottom <= save.top, "the last field comes into view over Save")
        onNodeWithText(editor.editTitle).assertIsDisplayed()
    }

    @Test
    fun closeSendsBack() = runComposeUiTest {
        show(editing)
        onNodeWithContentDescription(strings.close).performClick()
        assertEquals(listOf<IllnessEditorIntent>(IllnessEditorIntent.Back()), intents.toList())
    }

    /** The name says at once that it holds typing State does not have, and takes it back once State has it (S999). */
    @Test
    fun theFieldsSendTheirIntents() = runComposeUiTest {
        mainClock.autoAdvance = false
        show(editing)

        nameField().assertTextContains("Eczema")
        nameField().performTextReplacement("Asthma")
        mainClock.advanceTimeBy(400)
        mainClock.autoAdvance = true
        waitForIdle()
        onNodeWithText(editor.accentName(Accent.Rose)).performClick()
        onNodeWithText(editor.shapeName(IdentityShape.Diamond)).performClick()

        assertEquals(
            listOf(
                IllnessEditorIntent.InputPending(isPending = true),
                IllnessEditorIntent.NameChanged("Asthma"),
                IllnessEditorIntent.InputPending(isPending = false),
                IllnessEditorIntent.AccentChosen(Accent.Rose),
                IllnessEditorIntent.ShapeChosen(IdentityShape.Diamond),
            ),
            intents.toList(),
        )
        onNode(selected(editor.accentName(Accent.Rose))).assertExists()
        onNode(selected(editor.shapeName(IdentityShape.Diamond))).assertExists()
    }

    @Test
    fun saveIsOffWithABlankNameAndOnceTypedTextReachesState() = runComposeUiTest {
        mainClock.autoAdvance = false
        show(adding)
        onNodeWithText(editor.save).assertIsNotEnabled()

        nameField().performTextReplacement("Eczema")
        waitForIdle()
        onNodeWithText(editor.save).assertIsNotEnabled()
        mainClock.advanceTimeBy(400)
        waitForIdle()

        onNodeWithText(editor.save).assertIsEnabled().performClick()
        assertEquals(IllnessEditorIntent.Save, intents.last())
    }

    @Test
    fun whileSavingSaveIsTheBusyButtonAndTheFormIsDisabled() = runComposeUiTest {
        mainClock.autoAdvance = false
        show(editing.copy(work = IllnessEditorWork.Saving))

        onNode(hasText(editor.saving) and IsInProgress).assertIsNotEnabled()
        onNodeWithText(editor.save).assertDoesNotExist()
        nameField().assertIsNotEnabled().assertTextContains("Eczema")
        onNodeWithText(editor.accentName(Accent.Rose)).assertIsNotEnabled()
        onNodeWithText(editor.shapeName(IdentityShape.Diamond)).assertIsNotEnabled()
        onNodeWithText(editor.addMetric).assertIsNotEnabled()
        onNodeWithText(editor.archiveIllness).assertIsNotEnabled()
    }

    @Test
    fun theNameIsFilledAgainWhenTheFormIsPutBack() = runComposeUiTest {
        mainClock.autoAdvance = false
        val state = show(editing)

        nameField().performTextReplacement("Asthma")
        mainClock.advanceTimeBy(400)
        assertEquals("Asthma", state.value.form.name)
        state.value = IllnessEditorReducer.reduce(state.value, IllnessEditorPartial.Reverted)
        mainClock.advanceTimeByFrame()

        nameField().assertTextContains("Eczema")
        onNodeWithText(editor.save).assertIsEnabled()
    }

    /** UI-12: typing still in the field when the form is put back leaves with it and does not reach State. */
    @Test
    fun typingLeftInTheFieldWhenTheFormIsPutBackDoesNotReachState() = runComposeUiTest {
        mainClock.autoAdvance = false
        val state = show(editing)

        nameField().performTextReplacement("Asthma")
        state.value = IllnessEditorReducer.reduce(state.value, IllnessEditorPartial.Reverted)
        mainClock.advanceTimeBy(400)

        val lastName = intents.last { it !is IllnessEditorIntent.InputPending }
        assertEquals(IllnessEditorIntent.NameChanged("Asthma", revision = 0), lastName, "sent as it left")
        assertEquals("Eczema", state.value.form.name)
        nameField().assertTextContains("Eczema")
        nameField().performTextReplacement("Hives")
        mainClock.advanceTimeBy(400)
        assertEquals("Hives", state.value.form.name, "typing in the form put back is applied")
    }

    @Test
    fun anArchivedAndRestoredIllnessShowsTheNameStateHolds() = runComposeUiTest {
        mainClock.autoAdvance = false
        val state = show(editing)

        state.value = state.value.copy(archived = true, form = form.copy(name = "Atopic eczema"))
        mainClock.advanceTimeBy(400)
        nameField().assertIsNotEnabled().assertTextContains("Atopic eczema")
        state.value = state.value.copy(archived = false)
        mainClock.advanceTimeBy(400)

        nameField().assertIsEnabled().assertTextContains("Atopic eczema")
        onNodeWithText(editor.save).assertIsEnabled()
        assertEquals(emptyList(), intents.toList(), "nothing typed is sent")
    }

    @Test
    fun theMetricsAreShownInOrderWithTheirLines() = runComposeUiTest {
        show(editing)

        onNodeWithText(editor.metricsHeading).assertIsDisplayed()
        listOf("Itch", "Rash", "Sleep").forEach { onNodeWithText(it).assertIsDisplayed() }
        onNodeWithText("Itch", useUnmergedTree = true).assertExists()
        onNodeWithText(editor.noMetrics).assertDoesNotExist()
    }

    @Test
    fun withNoMetricsTheLineSaysSo() = runComposeUiTest {
        show(adding)
        onNodeWithText(editor.noMetrics).assertIsDisplayed()
    }

    @Test
    fun theFirstRowCannotMoveUpAndTheLastCannotMoveDown() = runComposeUiTest {
        show(editing)

        assertEquals(listOf(MOVE_DOWN), handleActions("Itch").map { it.label })
        assertEquals(listOf(MOVE_UP, MOVE_DOWN), handleActions("Rash").map { it.label })
        assertEquals(listOf(MOVE_UP), handleActions("Sleep").map { it.label })
    }

    @Test
    fun theSpokenMovesSendMoveMetricWithTheRowsKey() = runComposeUiTest {
        show(editing)

        handleActions("Rash").single { it.label == MOVE_DOWN }.action()
        handleActions("Rash").single { it.label == MOVE_UP }.action()

        assertEquals(
            listOf<IllnessEditorIntent>(
                IllnessEditorIntent.MoveMetric("m2", MetricMove.Down),
                IllnessEditorIntent.MoveMetric("m2", MetricMove.Up),
            ),
            intents.toList(),
        )
    }

    @Test
    fun aTapOnARowOpensItsMetric() = runComposeUiTest {
        show(editing)
        onNodeWithText("Rash").performClick()
        assertEquals(listOf<IllnessEditorIntent>(IllnessEditorIntent.OpenMetric("m2")), intents.toList())
    }

    @Test
    fun theRequiredSwitchSendsRequiredChanged() = runComposeUiTest {
        show(editing)

        onNodeWithContentDescription(editor.requiredInCheckIn("Itch"), useUnmergedTree = true).performClick()

        assertEquals(listOf<IllnessEditorIntent>(IllnessEditorIntent.RequiredChanged("m1", false)), intents.toList())
    }

    @Test
    fun addMetricAndArchiveSendTheirIntents() = runComposeUiTest {
        show(editing)

        onNodeWithText(editor.addMetric).performClick()
        onNodeWithText(editor.archiveIllness).performScrollTo().performClick()

        assertEquals(
            listOf(IllnessEditorIntent.AddMetric, IllnessEditorIntent.AskArchive(pendingInput = false)),
            intents.toList(),
        )
    }

    /** UI-12: typing not yet in State goes with the archive request, so the discard question comes first. */
    @Test
    fun archiveSaysWhenTypingIsNotYetInState() = runComposeUiTest {
        mainClock.autoAdvance = false
        show(editing)

        nameField().performTextReplacement("Asthma")
        // Its click action, as a scroll would need the clock this test holds still.
        onNodeWithText(editor.archiveIllness).performSemanticsAction(SemanticsActions.OnClick)

        assertEquals(IllnessEditorIntent.AskArchive(pendingInput = true), intents.last())
    }

    @Test
    fun aNewIllnessHasNoArchiveAndNoThreshold() = runComposeUiTest {
        show(adding)

        onNodeWithText(editor.archiveIllness).assertDoesNotExist()
        onNodeWithText(editor.flareThreshold).assertDoesNotExist()
        onNodeWithText(editor.goodDay).assertIsDisplayed()
    }

    @Test
    fun aSavedIllnessHasTheThresholdRowWithItsLine() = runComposeUiTest {
        show(editing)

        onNodeWithText(editor.suggestedAtOrHigher(7), substring = true).assertIsDisplayed()
        onNodeWithText(editor.flareThreshold).performScrollTo().performClick()

        assertEquals(listOf<IllnessEditorIntent>(IllnessEditorIntent.OpenThreshold), intents.toList())
    }

    @Test
    fun anArchivedIllnessIsItsFormDisabledWithRestore() = runComposeUiTest {
        show(archived)

        onNodeWithText(editor.archivedLine).assertIsDisplayed()
        nameField().assertIsNotEnabled().assertTextContains("Eczema")
        onNode(selected(editor.accentName(Accent.Blue))).assertIsNotEnabled()
        onNodeWithText(editor.accentName(Accent.Rose)).assertIsNotEnabled().performClick()
        onNode(selected(editor.shapeName(IdentityShape.Arch))).assertIsNotEnabled()
        onNodeWithText(editor.shapeName(IdentityShape.Diamond)).assertIsNotEnabled().performClick()
        onNodeWithText(editor.save).assertDoesNotExist()
        onNodeWithText(editor.addMetric).assertDoesNotExist()
        onNodeWithText(editor.archiveIllness).assertDoesNotExist()
        onNodeWithText(editor.flareThreshold).assertDoesNotExist()
        onNodeWithText(editor.goodDay).assertIsDisplayed()
        onNodeWithText(editor.restore).assertIsEnabled().performClick()
        assertEquals(listOf<IllnessEditorIntent>(IllnessEditorIntent.Restore), intents.toList())
    }

    @Test
    fun anArchivedIllnesssRowsOfferNoActions() = runComposeUiTest {
        show(archived)

        listOf("Itch", "Rash", "Sleep").forEach { name ->
            assertTrue(handleActions(name).isEmpty(), name)
            onNodeWithText(name).assertIsNotEnabled()
        }
        onNodeWithContentDescription(editor.requiredInCheckIn("Itch"), useUnmergedTree = true).assertIsNotEnabled()
        onAllNodesWithTag(SWITCH_TAG, useUnmergedTree = true).assertCountEquals(3)
    }

    @Test
    fun eachErrorBannerHasItsOwnWordsAndDismissClearsIt() = runComposeUiTest {
        val words = mapOf(
            IllnessEditorError.SaveFailed to editor.saveFailed,
            IllnessEditorError.NameMissing to editor.nameMissing,
            IllnessEditorError.MetricNameTaken("Itch") to editor.metricNameRepeated("Itch"),
            IllnessEditorError.ArchiveFailed to editor.archiveFailed,
            IllnessEditorError.RestoreFailed to editor.restoreFailed,
            IllnessEditorError.RefreshFailed to editor.illnessDidNotUpdate,
        )
        var shown by mutableStateOf<IllnessEditorError?>(null)
        setContent {
            AppTheme(darkTheme = false) {
                IllnessEditorScreen(editing.copy(error = shown), onIntent = { intents += it })
            }
        }
        for ((error, text) in words) {
            shown = error
            waitForIdle()
            onNodeWithText(text).assertIsDisplayed()
        }
        onNodeWithContentDescription(editor.dismiss).performClick()

        assertEquals(listOf<IllnessEditorIntent>(IllnessEditorIntent.DismissError), intents.toList())
    }

    @Test
    fun theArchiveQuestionNamesTheIllnessAndEachAnswerSendsItsIntent() = runComposeUiTest {
        show(editing.copy(confirm = IllnessEditorConfirm.Archive("Eczema")))

        onNodeWithText(editor.archiveTitle("Eczema")).assertIsDisplayed()
        onNodeWithText(editor.archiveBody).assertIsDisplayed()
        onNodeWithText(editor.cancel).performClick()
        onNodeWithText(editor.archive).performClick()

        assertEquals(
            listOf<IllnessEditorIntent>(IllnessEditorIntent.DismissConfirm, IllnessEditorIntent.ConfirmArchive),
            intents.toList(),
        )
    }

    @Test
    fun theDiscardQuestionKeepsEditingOrDiscards() = runComposeUiTest {
        show(editing.copy(confirm = IllnessEditorConfirm.Discard()))

        onNodeWithText(editor.discardTitle).assertIsDisplayed()
        onNodeWithText(editor.discardBody).assertIsDisplayed()
        onNodeWithText(editor.keepEditing).performClick()
        onNodeWithText(editor.discard).performClick()

        assertEquals(
            listOf<IllnessEditorIntent>(IllnessEditorIntent.DismissConfirm, IllnessEditorIntent.ConfirmDiscard),
            intents.toList(),
        )
    }

    @Test
    fun aFailedLoadIsWordedAndTryAgainLoads() = runComposeUiTest {
        show(IllnessEditorState(phase = ScreenPhase.Error(IllnessEditorFailure.DidNotLoad), illnessId = "i1"))

        onNodeWithText(editor.illnessDidNotLoad).assertIsDisplayed()
        onNodeWithText(editor.save).assertDoesNotExist()
        onNodeWithText(strings.tryAgain).performClick()

        assertEquals(listOf<IllnessEditorIntent>(IllnessEditorIntent.Load), intents.toList())
    }

    @Test
    fun aRemovedIllnessAndAGoneTemplateAreWordedAndCloseGoesBack() = runComposeUiTest {
        show(IllnessEditorState(phase = ScreenPhase.Error(IllnessEditorFailure.Removed), illnessId = "i1"))
        onNodeWithText(strings.illnessRemoved).assertIsDisplayed()
        onNodeWithText(strings.close).performClick()

        show(IllnessEditorState(phase = ScreenPhase.Error(IllnessEditorFailure.TemplateGone)))
        onNodeWithText(editor.templateGone).assertIsDisplayed()
        onNodeWithText(strings.close).performClick()

        assertEquals(
            listOf<IllnessEditorIntent>(IllnessEditorIntent.Back(), IllnessEditorIntent.Back()),
            intents.toList(),
        )
    }

    @Test
    fun anUnknownFailureAndLoadingShowNoForm() = runComposeUiTest {
        show(IllnessEditorState(phase = ScreenPhase.Error(ScreenError.Unexpected), illnessId = "i1"))
        onNodeWithText(editor.illnessDidNotLoad).assertDoesNotExist()
        onNodeWithText(editor.save).assertDoesNotExist()

        show(IllnessEditorState(illnessId = "i1"))
        onNodeWithText(editor.save).assertDoesNotExist()
    }
}
