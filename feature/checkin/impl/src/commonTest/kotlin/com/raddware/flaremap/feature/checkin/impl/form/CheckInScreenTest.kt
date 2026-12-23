package com.raddware.flaremap.feature.checkin.impl.form

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.height
import com.raddware.flaremap.core.data.checkin.ReadingValue
import com.raddware.flaremap.core.data.illnesses.MetricType
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.feature.checkin.impl.EnglishCheckInStrings
import kotlin.test.Test
import kotlin.test.assertEquals

private const val PAUSE = 400L
private val IsSelected = SemanticsMatcher.expectValue(SemanticsProperties.Selected, true)
private val IsBusy =
    SemanticsMatcher.expectValue(SemanticsProperties.ProgressBarRangeInfo, ProgressBarRangeInfo.Indeterminate)

/** The check-in draws each State and sends its intents (UI-06, UI-11, UI-12, UI-16, A11Y-03), in English. */
class CheckInScreenTest {
    private val strings = EnglishCheckInStrings
    private val inputs = strings.inputs
    private val shown = reduce(CheckInState(), CheckInPartial.Loaded(SAM, listOf(ECZEMA, IBS)))
    private val intents = mutableListOf<CheckInIntent>()

    /**
     * Shows [initial] with the form's intents applied to it, as a Store would, and every intent recorded; the State
     * shown is returned, for a test to read or change.
     */
    private fun ComposeUiTest.show(initial: CheckInState): MutableState<CheckInState> {
        val current = mutableStateOf(initial)
        var state by current
        setContent {
            AppTheme(darkTheme = false) {
                CheckInScreen(
                    state = state,
                    onIntent = { intent ->
                        intents += intent
                        intent.partial()?.let { state = CheckInReducer.reduce(state, it) }
                    },
                )
            }
        }
        waitForIdle()
        return current
    }

    private fun CheckInIntent.partial(): CheckInPartial? = when (this) {
        is CheckInIntent.ToggleIllness -> CheckInPartial.IllnessToggled(illnessId)
        is CheckInIntent.ChangeValue -> CheckInPartial.ValueChanged(metricId, value)
        is CheckInIntent.ChangeNote -> CheckInPartial.NoteChanged(metricId, text, revision)
        is CheckInIntent.InputPending -> CheckInPartial.InputPending(metricId, isPending)
        is CheckInIntent.InputInvalid -> CheckInPartial.InputInvalid(metricId, isInvalid)
        is CheckInIntent.RepeatLast -> CheckInPartial.LastRepeated(illnessId)
        else -> null
    }

    private fun ComposeUiTest.note() = onNode(hasSetTextAction())

    private fun ComposeUiTest.save() = onNodeWithText(strings.save)

    /** Eczema with one metric of [type] and no last entry. */
    private fun asking(type: MetricType, unit: String? = null, value: ReadingValue? = null): CheckInState {
        val metric = CheckInMetric("m", "Metric", type, unit)
        val last = value?.let { mapOf("m" to it) }.orEmpty()
        val eczema = ECZEMA.copy(metrics = listOf(metric), last = last)
        return reduce(CheckInState(), CheckInPartial.Loaded(SAM, listOf(eczema)))
    }

    // The form

    @Test
    fun theTitleAsksAboutThePersonAndIsNeutralUntilTheyAreKnown() = runComposeUiTest {
        val state = show(CheckInState())
        onNodeWithText(strings.title).assertIsDisplayed()

        state.value = shown
        onNodeWithText(strings.howIs("Sam")).assertIsDisplayed()

        state.value = shown.copy(person = SAM.copy(isMe = true))
        onNodeWithText(strings.howAreYou).assertIsDisplayed()
    }

    @Test
    fun itOpensOnTheSelectedIllnessWithItsLastValuesAndNothingToRepeat() = runComposeUiTest {
        show(shown)

        onNode(hasText("Eczema") and IsSelected).assertIsDisplayed()
        onNode(hasText("IBS") and !IsSelected).assertIsDisplayed()
        onAllNodesWithText(strings.fromLastEntry).assertCountEquals(1)
        onNodeWithText(strings.sameAsLastTime).assertDoesNotExist()
        onNodeWithText("Stool").assertDoesNotExist()
        save().assertIsEnabled()
    }

    @Test
    fun aChipSelectsAnotherIllnessAndShowsItsMetrics() = runComposeUiTest {
        val state = show(shown)

        onNodeWithText("IBS").performClick()

        assertEquals(setOf("eczema", "ibs"), state.value.form.illnessIds)
        onNodeWithText("Stool").assertExists()
        onNode(hasText("Eczema") and IsSelected).performClick()
        onNode(hasText("IBS") and IsSelected).performClick()
        save().assertIsNotEnabled()
    }

    /** 06-b1: only once a value differs from the last entry; it puts the illness back, a note's field included. */
    @Test
    fun sameAsLastTimeShowsAfterAChangeAndPutsEverythingBack() = runComposeUiTest {
        val eczema = ECZEMA.copy(last = ECZEMA.last + ("notes" to ReadingValue.Text("dry")))
        val state = show(reduce(CheckInState(), CheckInPartial.Loaded(SAM, listOf(eczema))))
        note().performScrollTo().performTextReplacement("wet")
        mainClock.advanceTimeBy(PAUSE)
        waitForIdle()
        assertEquals(ReadingValue.Text("wet"), state.value.form.values["notes"])

        onNodeWithText(strings.sameAsLastTime).performScrollTo().performClick()
        waitForIdle()

        assertEquals(state.value.loaded, state.value.form)
        note().assertTextContains("dry")
        onNodeWithText(strings.sameAsLastTime).assertDoesNotExist()
    }

    // The inputs

    @Test
    fun severitySendsItsNumberAndClearTakesItBackToNoValue() = runComposeUiTest {
        val state = show(asking(MetricType.Scale))
        onNodeWithContentDescription(inputs.clearMetric("Metric")).assertDoesNotExist()

        onNodeWithText(inputs.none).performScrollTo().performClick()
        assertEquals(numberValue(0), state.value.form.values["m"])
        onNodeWithContentDescription(inputs.higher).performScrollTo().performClick()
        assertEquals(numberValue(1), state.value.form.values["m"])
        onNodeWithContentDescription(inputs.severity(1), substring = true).assertExists()

        onNodeWithContentDescription(inputs.clearMetric("Metric")).performScrollTo().performClick()
        assertEquals(emptyMap(), state.value.form.values)
    }

    @Test
    fun yesAndNoAreAnswers() = runComposeUiTest {
        val state = show(asking(MetricType.YesNo))

        onNodeWithText(inputs.no).performClick()
        assertEquals(answerValue(false), state.value.form.values["m"])
        onNodeWithText(inputs.yes).performClick()
        assertEquals(answerValue(true), state.value.form.values["m"])
    }

    @Test
    fun aCountStepsAndIsReadWithItsUnit() = runComposeUiTest {
        val state = show(asking(MetricType.Count, unit = "glasses", value = numberValue(2)))

        onNodeWithContentDescription(inputs.more).performClick()

        assertEquals(numberValue(3), state.value.form.values["m"])
        onNodeWithContentDescription(inputs.count(3, "glasses")).assertExists()
        onNodeWithText("glasses", useUnmergedTree = true).assertExists()
    }

    /** "Other" shows a value that is no chip's; a tap on it changes nothing until its fields are built (F7). */
    @Test
    fun aDurationIsAChipOrShownOnTheLastOne() = runComposeUiTest {
        val state = show(asking(MetricType.Duration, value = numberValue(75)))
        onNode(hasText(inputs.duration(75)) and IsSelected).assertExists()

        onNodeWithText(inputs.duration(75)).performClick()
        assertEquals(numberValue(75), state.value.form.values["m"])
        onNodeWithText(inputs.duration(120)).performClick()

        assertEquals(numberValue(120), state.value.form.values["m"])
        onNodeWithText(inputs.otherDuration).assertExists()
    }

    @Test
    fun aBristolTypeIsANumber() = runComposeUiTest {
        val state = show(asking(MetricType.Bristol))

        onNodeWithContentDescription(inputs.bristolType(4)).performClick()

        assertEquals(numberValue(4), state.value.form.values["m"])
    }

    // Notes (UI-12)

    @Test
    fun saveWaitsForANotesTypingAndABackCountsItAsAChange() = runComposeUiTest {
        mainClock.autoAdvance = false
        val state = show(asking(MetricType.Note))

        note().performTextReplacement("dry")
        mainClock.advanceTimeByFrame()
        save().assertIsNotEnabled()
        onNodeWithContentDescription(strings.close).performClick()
        assertEquals(CheckInIntent.Back(pendingInput = true), intents.last())
        assertEquals(emptyMap(), state.value.form.values)

        mainClock.advanceTimeBy(PAUSE)
        mainClock.advanceTimeByFrame()
        assertEquals(ReadingValue.Text("dry"), state.value.form.values["m"])
        assertEquals(emptySet(), state.value.pendingMetrics)
        save().assertIsEnabled().performClick()
        assertEquals<CheckInIntent>(CheckInIntent.Save, intents.last())
    }

    /** S1136: "Clear" empties the field too, typing still on its way included, and that typing never comes back. */
    @Test
    fun clearEmptiesANotesFieldAndDropsTypingOnItsWay() = runComposeUiTest {
        val state = show(asking(MetricType.Note, value = ReadingValue.Text("dry")))
        mainClock.autoAdvance = false
        note().performTextReplacement("dry skin")
        mainClock.advanceTimeByFrame()

        onNodeWithContentDescription(inputs.clearMetric("Metric")).performClick()
        mainClock.advanceTimeBy(PAUSE)
        mainClock.advanceTimeByFrame()

        assertEquals(emptyMap(), state.value.form.values)
        assertEquals(emptySet(), state.value.pendingMetrics)
        note().assertTextContains("")
        onNodeWithText("dry", substring = true).assertDoesNotExist()
    }

    // Saving and its errors

    @Test
    fun whileItSavesSaveIsBusyAndTheFormIsOff() = runComposeUiTest {
        show(asking(MetricType.YesNo).copy(step = CheckInStep.Saving))

        onNode(hasText(strings.saving) and IsBusy).assertIsNotEnabled()
        onNode(hasText("Eczema") and IsSelected).assertIsNotEnabled()
        onNodeWithText(inputs.yes).assertIsNotEnabled()
        save().assertDoesNotExist()
    }

    /** A sheet's action is 56dp high (`DESIGN_SYSTEM.md` section 6), and stays so while it is busy. */
    @Test
    fun saveIsAsHighAsASheetsAction() = runComposeUiTest {
        val state = show(shown)
        assertEquals(56f, save().getUnclippedBoundsInRoot().height.value)

        state.value = shown.copy(step = CheckInStep.Saving)
        assertEquals(56f, onNode(hasText(strings.saving) and IsBusy).getUnclippedBoundsInRoot().height.value)
    }

    /** UI-16: each failure has its words; only illnesses that stopped loading have something to try again here. */
    @Test
    fun eachErrorIsItsOwnBanner() = runComposeUiTest {
        val state = show(shown)
        val words = mapOf(
            CheckInError.SaveFailed to strings.saveFailed,
            CheckInError.EntryTaken("IBS") to strings.entryTaken("IBS"),
            CheckInError.RefreshFailed to strings.didNotUpdate,
        )
        for ((error, text) in words) {
            state.value = shown.copy(error = error)
            waitForIdle()
            onNodeWithText(text, substring = true).assertIsDisplayed()
            onAllNodesWithText(strings.tryAgain)
                .assertCountEquals(if (error == CheckInError.RefreshFailed) 1 else 0)
            onNodeWithContentDescription(strings.dismiss).performClick()
            assertEquals<CheckInIntent>(CheckInIntent.DismissError, intents.last())
        }
        onNodeWithText(strings.tryAgain).performClick()
        assertEquals<CheckInIntent>(CheckInIntent.Load, intents.last())
    }

    /** Save is under a long form, so its failure comes into view from wherever the form was scrolled to. */
    @Test
    fun aBannerScrollsIntoView() = runComposeUiTest {
        val state = show(reduce(shown, CheckInPartial.IllnessToggled("ibs")))
        onNodeWithContentDescription(inputs.bristolType(7)).performScrollTo()
        onNodeWithText("Itch").assertIsNotDisplayed()

        state.value = state.value.copy(error = CheckInError.SaveFailed)
        waitForIdle()

        onNodeWithText(strings.saveFailed, substring = true).assertIsDisplayed()
    }

    // Nothing to show, and leaving

    @Test
    fun withNoIllnessItOffersToAddOneAndHasNoSave() = runComposeUiTest {
        show(CheckInState(phase = ScreenPhase.Empty, person = SAM))
        onNodeWithText(strings.howIs("Sam")).assertIsDisplayed()
        onNodeWithText(strings.empty).assertIsDisplayed()
        save().assertDoesNotExist()

        onNodeWithText(strings.addIllness).performClick()

        assertEquals(listOf<CheckInIntent>(CheckInIntent.AddIllness), intents)
    }

    @Test
    fun itsOwnFailuresAreInItsOwnWords() = runComposeUiTest {
        val state = show(CheckInState(phase = ScreenPhase.Error(CheckInFailure.DidNotLoad), person = SAM))
        onNodeWithText(strings.didNotLoad).assertIsDisplayed()

        state.value = CheckInState(phase = ScreenPhase.Error(CheckInFailure.PersonGone), person = SAM)

        onNodeWithText(strings.personRemoved).assertIsDisplayed()
    }

    @Test
    fun theDiscardQuestionSendsItsAnswers() = runComposeUiTest {
        show(shown.copy(question = CheckInQuestion.Discard))
        onNodeWithText(strings.discardBody).assertIsDisplayed()

        onNodeWithText(strings.keepEditing).performClick()
        onNodeWithText(strings.discard).performClick()

        assertEquals(listOf(CheckInIntent.DismissQuestion, CheckInIntent.ConfirmDiscard), intents)
    }
}
