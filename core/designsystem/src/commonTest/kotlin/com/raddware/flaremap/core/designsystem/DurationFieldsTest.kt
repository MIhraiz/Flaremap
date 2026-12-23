package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.LocalSaveableStateRegistry
import androidx.compose.runtime.saveable.SaveableStateRegistry
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.raddware.flaremap.core.designsystem.AppDurationValue.Chosen
import com.raddware.flaremap.core.designsystem.AppDurationValue.Entering
import com.raddware.flaremap.core.designsystem.AppDurationValue.None
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

private val Fields = AppDurationFieldTexts(
    hours = "Hours",
    minutes = "Minutes",
    hoursError = "Hours go from 0 to 23",
    minutesError = "Minutes go from 0 to 59",
    tooShortError = "Enter 1 minute or more",
    placeholder = "0",
)
private val Header = AppMetricHeaderTexts(name = "Duration", clear = "Clear", clearDescription = "Clear Duration")
private const val OUTSIDE = "outside"
private const val ANSWER_FRAMES = 6
private val IsRadio = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton)
private val IsWrong = SemanticsMatcher.keyIsDefined(SemanticsProperties.Error)
private val Chips = AppDurationTexts("Duration", "Other", { "$it min" })
private val Inputs = AppDurationInputTexts(Chips, Fields)

/** A form that keeps the duration as one value and applies each event with `after` at once, as a Reducer would. */
private class Form(start: AppDurationValue = None) {
    var value by mutableStateOf(start)

    fun on(event: AppDurationEvent) {
        value = value.after(event)
    }
}

/** Saves what `rememberSaveable` holds, drops the content and shows it again from the saved state, as a recreation. */
private class Recreation {
    private var registry by mutableStateOf(SaveableStateRegistry(null) { true })
    private var shown by mutableStateOf(true)

    @Composable
    fun Host(content: @Composable () -> Unit) {
        CompositionLocalProvider(LocalSaveableStateRegistry provides registry) { if (shown) content() }
    }

    fun recreate(test: ComposeUiTest) {
        val saved = registry.performSave()
        shown = false
        test.waitForIdle()
        registry = SaveableStateRegistry(saved) { true }
        shown = true
        test.waitForIdle()
    }
}

private fun hours(text: String) = AppDurationEvent.HoursTyped(text)

private fun SemanticsNodeInteraction.assertTwelveWithTheCursorAfterIt() {
    assert(SemanticsMatcher.expectValue(SemanticsProperties.EditableText, AnnotatedString("12")))
    assert(SemanticsMatcher.expectValue(SemanticsProperties.TextSelectionRange, TextRange(2)))
}

/** The fields open in a form that never answers; what they report is collected. */
private fun ComposeUiTest.showSilentForm(): List<AppDurationEvent> {
    val reported = mutableListOf<AppDurationEvent>()
    setContent { Themed { AppDurationChips(None.after(AppDurationEvent.OtherChosen), { reported += it }, Inputs) } }
    waitForIdle()
    return reported
}

private const val BELOW = "below"

/** The duration input with a clickable control right under it, which moves up when the fields close. */
@Composable
private fun InputAbove(form: Form, onClick: () -> Unit) {
    Column {
        AppDurationChips(form.value, form::on, Inputs)
        Box(Modifier.size(48.dp).testTag(BELOW).clickable(onClick = onClick))
    }
}

/** Opens the fields, types 1 in Hours, and clicks [BELOW] with the mouse: one click, and the fields close after it. */
private fun ComposeUiTest.clickBelowWithHoursTyped(form: Form, clicks: () -> Int) {
    onNodeWithText("Other").performClick()
    onNodeWithTag(DURATION_HOURS_TAG).performTextInput("1")
    val below = onNodeWithTag(BELOW)

    below.performMouseInput {
        moveTo(center)
        press()
    }
    waitForIdle()
    below.assertIsFocused()
    onNodeWithTag(DURATION_HOURS_TAG).assertExists()
    below.performMouseInput { release() }
    waitForIdle()

    assertEquals(1, runOnIdle { clicks() })
    onNodeWithTag(DURATION_HOURS_TAG).assertDoesNotExist()
    assertEquals(Chosen(60), form.value)
}

private fun ComposeUiTest.leaveFocus() {
    onNodeWithTag(OUTSIDE).performSemanticsAction(SemanticsActions.RequestFocus)
    waitForIdle()
}

/** The metric header and the duration input of [form], with a focusable thing below them to move focus to. */
@Composable
private fun Input(form: Form, texts: AppDurationTexts = Chips) {
    Column {
        AppMetricHeader(Header, hasValue = form.value.canClear, onClear = { form.value = None })
        AppDurationChips(form.value, form::on, AppDurationInputTexts(texts, Fields))
        Box(Modifier.size(48.dp).testTag(OUTSIDE).focusable())
    }
}

private fun ComposeUiTest.showInput(form: Form, texts: AppDurationTexts = Chips) {
    setContent { Themed { Input(form, texts) } }
}

/** A11Y-01, A11Y-03, UI-05 and UI-15 for the hours and minutes fields of the duration input (follow-up F7; S1037). */
class DurationFieldsTest {
    @Test
    fun otherOpensTheHoursFieldFirstAndTheMinutesFieldAfterIt() = runComposeUiTest {
        showInput(Form())

        onNodeWithTag(DURATION_HOURS_TAG).assertDoesNotExist()
        onNodeWithText("Other").performClick()

        val hours = onNodeWithTag(DURATION_HOURS_TAG).getUnclippedBoundsInRoot()
        val minutes = onNodeWithTag(DURATION_MINUTES_TAG).getUnclippedBoundsInRoot()
        assertTrue(hours.left < minutes.left, "Hours first")
        assertEquals(112.dp, hours.right - hours.left)
        assertEquals(112.dp, minutes.right - minutes.left)
        onNodeWithTag(DURATION_HOURS_TAG).assertIsFocused()
    }

    @Test
    fun whatIsTypedIsTheFormsValueAndTheErrorAndSaveComeFromIt() = runComposeUiTest {
        val form = Form()
        showInput(form)
        onNodeWithText("Other").performClick()

        onNodeWithTag(DURATION_HOURS_TAG).performTextInput("1")
        onNodeWithTag(DURATION_MINUTES_TAG).performTextInput("20")
        waitForIdle()
        assertEquals(Entering("1", "20", openedOver = null, checked = true), form.value)
        assertEquals(80, form.value.savedMinutes)

        onNodeWithTag(DURATION_MINUTES_TAG).performTextReplacement("75")
        onNodeWithText(Fields.minutesError).assertExists()
        assertFalse(form.value.canSave)
    }

    @Test
    fun hoursOver23GiveTheirOwnMessage() = runComposeUiTest {
        showInput(Form())
        onNodeWithText("Other").performClick()

        onNodeWithTag(DURATION_HOURS_TAG).performTextInput("24")

        onNodeWithText(Fields.hoursError).assertExists()
    }

    @Test
    fun zeroIsTooShort() = runComposeUiTest {
        showInput(Form())
        onNodeWithText("Other").performClick()

        onNodeWithTag(DURATION_HOURS_TAG).performTextInput("0")

        onNodeWithText(Fields.tooShortError).assertExists()
    }

    /** A letter is filtered out: no typing, no error, and the fields still close quietly. */
    @Test
    fun aKeyThatIsFilteredOutIsNoTypingAndTheFieldsCloseQuietly() = runComposeUiTest {
        val form = Form()
        showInput(form)
        onNodeWithText("Other").performClick()

        onNodeWithTag(DURATION_HOURS_TAG).performTextInput("a")

        onNodeWithTag(DURATION_HOURS_TAG).assert(hasText(""))
        onNodeWithText(Fields.tooShortError).assertDoesNotExist()
        assertEquals(Entering("", "", openedOver = null, checked = false), form.value)
        leaveFocus()
        onNodeWithTag(DURATION_HOURS_TAG).assertDoesNotExist()
        assertEquals(None, form.value)
    }

    @Test
    fun doneWithAValidValueClosesTheFieldsAndAWrongOneKeepsThem() = runComposeUiTest {
        val form = Form()
        showInput(form)
        onNodeWithText("Other").performClick()
        onNodeWithTag(DURATION_HOURS_TAG).performTextInput("0")

        onNodeWithTag(DURATION_HOURS_TAG).performImeAction()
        onNodeWithTag(DURATION_HOURS_TAG).assertExists()

        onNodeWithTag(DURATION_MINUTES_TAG).performTextInput("45")
        onNodeWithTag(DURATION_MINUTES_TAG).performImeAction()
        waitForIdle()

        onNodeWithTag(DURATION_HOURS_TAG).assertDoesNotExist()
        assertEquals(Chosen(45), form.value)
    }

    @Test
    fun theFieldsReopenWithTheValueWhenTheChipIsTappedAgain() = runComposeUiTest {
        showInput(Form(Chosen(80)), Chips.copy(other = "1 h 20 min"))

        onNodeWithText("1 h 20 min").performClick()

        onNodeWithTag(DURATION_HOURS_TAG).assert(hasText("1"))
        onNodeWithTag(DURATION_MINUTES_TAG).assert(hasText("20"))
    }

    @Test
    fun atTwiceTheTextSizeTheFieldsStackAtFullWidth() = runComposeUiTest {
        var scale by mutableFloatStateOf(1f)
        val form = Form(None.after(AppDurationEvent.OtherChosen))
        setContent { Themed(fontScale = scale) { AppDurationChips(form.value, form::on, Inputs) } }

        scale = 2f
        waitForIdle()

        val hours = onNodeWithTag(DURATION_HOURS_TAG).getUnclippedBoundsInRoot()
        val minutes = onNodeWithTag(DURATION_MINUTES_TAG).getUnclippedBoundsInRoot()
        assertTrue(minutes.top >= hours.bottom, "Stacked: $hours $minutes")
        assertEquals(hours.right - hours.left, minutes.right - minutes.left)
        assertTrue(hours.right - hours.left > 112.dp, "Full width")
    }

    @Test
    fun hoursIsFirstInBothDirections() = runComposeUiTest {
        var direction by mutableStateOf(LayoutDirection.Ltr)
        val form = Form(None.after(AppDurationEvent.OtherChosen))
        setContent { Themed(language = direction.language) { AppDurationChips(form.value, form::on, Inputs) } }

        for (way in LayoutDirection.entries) {
            direction = way
            waitForIdle()
            val hours = onNodeWithTag(DURATION_HOURS_TAG).getUnclippedBoundsInRoot().left
            val minutes = onNodeWithTag(DURATION_MINUTES_TAG).getUnclippedBoundsInRoot().left
            assertEquals(way == LayoutDirection.Ltr, hours < minutes, "$way")
        }
    }

    /** The screen recreated keeps the form's value; the input shows the same error and Save still waits. */
    @Test
    fun aWrongEntryLeftAndRecreatedComesBackWithItsErrorAndSaveStillWaits() = runComposeUiTest {
        val form = Form()
        val recreation = Recreation()
        setContent { Themed { recreation.Host { Input(form) } } }
        onNodeWithText("Other").performClick()
        onNodeWithTag(DURATION_MINUTES_TAG).performTextInput("75")
        leaveFocus()
        onNodeWithText(Fields.minutesError).assertExists()

        recreation.recreate(this)

        onNodeWithTag(DURATION_MINUTES_TAG).assert(hasText("75"))
        onNodeWithTag(DURATION_MINUTES_TAG).assert(IsWrong)
        onNodeWithText(Fields.minutesError).assertExists()
        assertFalse(form.value.canSave)
        onNodeWithTag(METRIC_CLEAR_TAG).assertExists()
    }

    /** With no value held, typing 0 and deleting it shows the error, Save waits, and "Clear" is the way out. */
    @Test
    fun typingThenEmptyingWithNoValueShowsTheErrorAndClearEndsIt() = runComposeUiTest {
        val form = Form()
        showInput(form)
        onNodeWithTag(METRIC_CLEAR_TAG).assertDoesNotExist()
        onNodeWithText("Other").performClick()
        onNodeWithTag(METRIC_CLEAR_TAG).assertExists()

        onNodeWithTag(DURATION_HOURS_TAG).performTextInput("0")
        onNodeWithTag(DURATION_HOURS_TAG).performTextReplacement("")
        leaveFocus()

        onNodeWithText(Fields.tooShortError).assertExists()
        assertFalse(form.value.canSave)
        onNodeWithTag(METRIC_CLEAR_TAG).performClick()
        waitForIdle()
        onNodeWithTag(DURATION_HOURS_TAG).assertDoesNotExist()
        onNodeWithText(Fields.tooShortError).assertDoesNotExist()
        onNodeWithTag(METRIC_CLEAR_TAG).assertDoesNotExist()
        assertEquals(None, form.value)
    }

    @Test
    fun typingThenEmptyingOverAValueShowsTheErrorAndStoresNothing() = runComposeUiTest {
        val form = Form(Chosen(80))
        showInput(form, Chips.copy(other = "1 h 20 min"))
        onNodeWithText("1 h 20 min").performClick()

        onNodeWithTag(DURATION_HOURS_TAG).performTextReplacement("")
        onNodeWithTag(DURATION_MINUTES_TAG).performTextReplacement("")
        leaveFocus()

        onNodeWithText(Fields.tooShortError).assertExists()
        onNodeWithTag(DURATION_HOURS_TAG).assertExists()
        assertFalse(form.value.canSave)
        assertNull(form.value.savedMinutes)
    }

    @Test
    fun aWrongEntryEmptiedKeepsAnErrorAndSaveWaits() = runComposeUiTest {
        val form = Form()
        showInput(form)
        onNodeWithText("Other").performClick()
        onNodeWithTag(DURATION_MINUTES_TAG).performTextInput("75")

        onNodeWithTag(DURATION_MINUTES_TAG).performTextReplacement("")

        onNodeWithText(Fields.minutesError).assertDoesNotExist()
        onNodeWithText(Fields.tooShortError).assertExists()
        assertFalse(form.value.canSave)
    }

    @Test
    fun aPresetChipEndsAWrongEntry() = runComposeUiTest {
        val form = Form()
        showInput(form)
        onNodeWithText("Other").performClick()
        onNodeWithTag(DURATION_MINUTES_TAG).performTextInput("75")

        onNode(IsRadio and hasText("30 min")).performClick()
        waitForIdle()

        onNodeWithTag(DURATION_MINUTES_TAG).assertDoesNotExist()
        onNodeWithText(Fields.minutesError).assertDoesNotExist()
        onNode(IsRadio and hasText("30 min")).assertIsSelected()
        onNode(IsRadio and hasText("Other")).assertIsNotSelected()
        assertEquals(Chosen(30), form.value)
    }

    @Test
    fun clearEndsAWrongEntryAndClosesTheFields() = runComposeUiTest {
        val form = Form(Chosen(45))
        showInput(form, Chips.copy(other = "45 min"))
        onNodeWithText("45 min").performClick()
        onNodeWithTag(DURATION_MINUTES_TAG).performTextReplacement("75")

        onNodeWithTag(METRIC_CLEAR_TAG).performClick()
        waitForIdle()

        onNodeWithTag(DURATION_MINUTES_TAG).assertDoesNotExist()
        onNodeWithText(Fields.minutesError).assertDoesNotExist()
        assertEquals(None, form.value)
    }

    @Test
    fun fieldsOpenedAndLeftCloseQuietlyBackToTheValue() = runComposeUiTest {
        val form = Form(Chosen(30))
        showInput(form)
        onNodeWithText("Other").performClick()
        onNode(IsRadio and hasText("30 min")).assertIsNotSelected()

        leaveFocus()

        onNodeWithTag(DURATION_HOURS_TAG).assertDoesNotExist()
        onNode(IsRadio and hasText("30 min")).assertIsSelected()
        assertEquals(Chosen(30), form.value)
    }

    @Test
    fun aTapOnTheOpenOtherChipChangesNothing() = runComposeUiTest {
        val form = Form()
        showInput(form)
        onNodeWithText("Other").performClick()
        onNodeWithTag(DURATION_MINUTES_TAG).performTextInput("75")
        waitForIdle()
        val wrong = form.value

        onNodeWithText("Other").performClick()

        assertEquals(wrong, form.value)
        onNodeWithText(Fields.minutesError).assertExists()
    }

    @Test
    fun onlyOneChipIsChosenWhileTheFieldsAreOpen() = runComposeUiTest {
        showInput(Form(Chosen(30)))
        onNode(IsRadio and hasText("30 min")).assertIsSelected()

        onNodeWithText("Other").performClick()

        onNode(IsRadio and hasText("30 min")).assertIsNotSelected()
        onNode(IsRadio and hasText("Other")).assertIsSelected()
    }

    @Test
    fun focusLeavingWithAValidValueClosesTheFieldsAndWithAWrongOneKeepsThem() = runComposeUiTest {
        val form = Form()
        showInput(form)
        onNodeWithText("Other").performClick()
        onNodeWithTag(DURATION_MINUTES_TAG).performTextInput("75")

        leaveFocus()
        onNodeWithTag(DURATION_MINUTES_TAG).assertExists()

        onNodeWithTag(DURATION_MINUTES_TAG).performTextReplacement("45")
        leaveFocus()
        onNodeWithTag(DURATION_MINUTES_TAG).assertDoesNotExist()
        assertEquals(Chosen(45), form.value)
    }

    @Test
    fun movingFromHoursToMinutesDoesNotCloseTheFields() = runComposeUiTest {
        showInput(Form())
        onNodeWithText("Other").performClick()
        onNodeWithTag(DURATION_HOURS_TAG).performTextInput("1")

        onNodeWithTag(DURATION_MINUTES_TAG).performSemanticsAction(SemanticsActions.RequestFocus)
        waitForIdle()

        onNodeWithTag(DURATION_MINUTES_TAG).assertIsFocused()
        onNodeWithTag(DURATION_HOURS_TAG).assertExists()
    }

    /** The field converts as it is typed, before any answer of the form, and reports Western digits. */
    @Test
    fun arabicIndicDigitsAreShownAsWesternOnes() = runComposeUiTest {
        val reported = showSilentForm()

        onNodeWithTag(DURATION_HOURS_TAG).performTextInput("\u0662")

        onNodeWithTag(DURATION_HOURS_TAG).assert(hasText("2"))
        assertEquals(listOf(hours("2")), runOnIdle { reported.toList() })
    }

    @Test
    fun onlyTheWrongFieldIsMarkedAndTheErrorLineIsAPoliteLiveRegion() = runComposeUiTest {
        showInput(Form())
        onNodeWithText("Other").performClick()

        onNodeWithTag(DURATION_HOURS_TAG).performTextInput("1")
        onNodeWithTag(DURATION_MINUTES_TAG).performTextInput("75")

        onNodeWithTag(DURATION_MINUTES_TAG).assert(IsWrong)
        onNodeWithTag(DURATION_HOURS_TAG).assert(!IsWrong)
        onNode(
            hasText(Fields.minutesError) and
                SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite),
        ).assertExists()
    }

    /**
     * A form that applies each event a frame later, as a Store may: typing in both fields before it catches up loses
     * nothing, because each event changes only its own field of the value the form holds then.
     */
    @Test
    fun aFormThatCatchesUpLateLosesNoTyping() = runComposeUiTest {
        val form = Form()
        val waiting = mutableStateListOf<AppDurationEvent>()
        setContent {
            Themed {
                LaunchedEffect(waiting.size) {
                    if (waiting.isNotEmpty()) {
                        withFrameNanos { }
                        val events = waiting.toList()
                        waiting.clear()
                        events.forEach(form::on)
                    }
                }
                AppDurationChips(form.value, { waiting += it }, Inputs)
            }
        }
        onNodeWithText("Other").performClick()
        waitForIdle()
        mainClock.autoAdvance = false

        onNodeWithTag(DURATION_HOURS_TAG).performTextInput("1")
        onNodeWithTag(DURATION_MINUTES_TAG).performTextInput("20")
        mainClock.autoAdvance = true
        waitForIdle()

        assertEquals(Entering("1", "20", openedOver = null, checked = true), form.value)
    }

    /**
     * The same text reported twice before a late form answers (1, deleted, 1 again), one answer a frame: each answer
     * takes only the first report it matches, so the empty answer in between is no change by the form and the field
     * never goes blank.
     */
    @Test
    fun aTextReportedTwiceBeforeALateFormAnswersStaysShown() = runComposeUiTest {
        val form = Form()
        val waiting = mutableStateListOf<AppDurationEvent>()
        val reported = mutableListOf<AppDurationEvent>()
        setContent {
            Themed {
                LaunchedEffect(waiting.isNotEmpty()) {
                    while (waiting.isNotEmpty()) {
                        withFrameNanos { }
                        form.on(waiting.removeAt(0))
                    }
                }
                val report = { event: AppDurationEvent ->
                    reported += event
                    waiting += event
                }
                AppDurationChips(form.value, report, Inputs)
            }
        }
        onNodeWithText("Other").performClick()
        waitForIdle()
        mainClock.autoAdvance = false
        val minutes = onNodeWithTag(DURATION_MINUTES_TAG)

        minutes.performTextInput("1")
        minutes.performTextClearance()
        minutes.performTextInput("1")
        val typed = runOnIdle { reported.filterIsInstance<AppDurationEvent.MinutesTyped>() }
        assertEquals(listOf("1", "", "1").map(AppDurationEvent::MinutesTyped), typed)
        repeat(ANSWER_FRAMES) {
            mainClock.advanceTimeByFrame()
            minutes.assert(SemanticsMatcher.expectValue(SemanticsProperties.EditableText, AnnotatedString("1")))
        }
        mainClock.autoAdvance = true
        waitForIdle()

        assertEquals("1", (form.value as Entering).minutes)
    }

    /** Empty, each field shows a grey "0" under its label, focused or not, as the F7 frames draw them. */
    @Test
    fun emptyFieldsShowAZeroUnderTheirLabel() = runComposeUiTest {
        showInput(Form())
        onNodeWithText("Other").performClick()

        onNodeWithTag(DURATION_HOURS_TAG).assertIsFocused()
        onNodeWithTag(DURATION_HOURS_TAG).assert(hasText(Fields.placeholder) and hasText(Fields.hours))
        onNodeWithTag(DURATION_MINUTES_TAG).assertIsNotFocused()
        onNodeWithTag(DURATION_MINUTES_TAG).assert(hasText(Fields.placeholder) and hasText(Fields.minutes))
        onNodeWithTag(DURATION_HOURS_TAG).performTextInput("1")
        onNodeWithTag(DURATION_HOURS_TAG).assert(!hasText(Fields.placeholder))
    }

    /**
     * A form that answers late (a Store applies an intent on its own time): a digit typed, a frame drawn on the form's
     * old text, then a second digit, and only then the form's answers, one a frame. The field keeps "12" with the
     * cursor after it all along.
     */
    @Test
    fun twoDigitsTypedBeforeALateFormAnswersStayInOrderWithTheCursorAfterThem() = runComposeUiTest {
        val form = Form(None.after(AppDurationEvent.OtherChosen))
        val waiting = mutableListOf<AppDurationEvent>()
        setContent { Themed { AppDurationChips(form.value, { waiting += it }, Inputs) } }
        val field = onNodeWithTag(DURATION_HOURS_TAG)
        field.assertIsFocused()

        field.performTextInput("1")
        mainClock.advanceTimeByFrame()
        waitForIdle()
        field.performTextInput("2")
        waitForIdle()
        assertEquals(listOf(hours("1"), hours("12")), runOnIdle { waiting.toList() })
        field.assertTwelveWithTheCursorAfterIt()
        while (runOnIdle { waiting.isNotEmpty() }) {
            runOnIdle { form.on(waiting.removeAt(0)) }
            mainClock.advanceTimeByFrame()
            waitForIdle()
            field.assertTwelveWithTheCursorAfterIt()
        }

        assertEquals(Entering("12", "", openedOver = null, checked = true), form.value)
    }

    /** The field keeps two digits as they are typed, before any answer of the form, and reports only those. */
    @Test
    fun aFieldKeepsTwoDigits() = runComposeUiTest {
        val reported = showSilentForm()

        onNodeWithTag(DURATION_MINUTES_TAG).performTextInput("123")

        onNodeWithTag(DURATION_MINUTES_TAG).assert(hasText("12"))
        assertEquals(listOf(AppDurationEvent.MinutesTyped("12")), runOnIdle { reported.toList() })
    }

    /**
     * A mouse press on the open "Other" chip takes focus at once; the click gives it back to the field that had it and
     * changes nothing, though 1 h 5 min would close the fields.
     */
    @Test
    fun aMouseClickOnTheOpenOtherChipChangesNothing() = runComposeUiTest {
        val form = Form()
        showInput(form)
        onNodeWithText("Other").performClick()
        onNodeWithTag(DURATION_HOURS_TAG).performTextInput("1")
        onNodeWithTag(DURATION_MINUTES_TAG).performTextInput("5")
        waitForIdle()
        val typed = form.value
        val other = onNode(IsRadio and hasText("Other"))

        other.performMouseInput {
            moveTo(center)
            press()
        }
        waitForIdle()
        other.assertIsFocused()
        onNodeWithTag(DURATION_HOURS_TAG).assertExists()
        other.performMouseInput { release() }
        waitForIdle()

        assertEquals(typed, form.value)
        onNodeWithTag(DURATION_MINUTES_TAG).assertIsFocused()
        onNodeWithTag(DURATION_HOURS_TAG).assert(hasText("1"))
        onNodeWithTag(DURATION_MINUTES_TAG).assert(hasText("5"))
    }

    /** A mouse press on a preset chip takes focus at once; the fields wait for its release, and the click lands. */
    @Test
    fun aMousePressOnAPresetKeepsTheFieldsUntilItsRelease() = runComposeUiTest {
        val form = Form()
        showInput(form)
        onNodeWithText("Other").performClick()
        onNodeWithTag(DURATION_MINUTES_TAG).performTextInput("45")
        val preset = onNode(IsRadio and hasText("30 min"))

        preset.performMouseInput {
            moveTo(center)
            press()
        }
        waitForIdle()
        preset.assertIsFocused()
        onNodeWithTag(DURATION_MINUTES_TAG).assertExists()
        assertEquals(Entering("", "45", openedOver = null, checked = true), form.value)
        preset.performMouseInput { release() }
        waitForIdle()

        onNodeWithTag(DURATION_MINUTES_TAG).assertDoesNotExist()
        assertEquals(Chosen(30), form.value)
    }

    /**
     * Done in the same moment as the last digit, before the field's report of it has run (on Android it is posted to
     * the main queue): the digit is reported first, so 1 and 20 store 1 h 20 min, not 1 h 2 min.
     */
    @Test
    fun doneRightAfterADigitStoresThatDigit() = runComposeUiTest {
        val form = Form()
        showInput(form)
        onNodeWithText("Other").performClick()
        onNodeWithTag(DURATION_HOURS_TAG).performTextInput("1")
        onNodeWithTag(DURATION_MINUTES_TAG).performTextInput("2")
        val minutes = onNodeWithTag(DURATION_MINUTES_TAG).fetchSemanticsNode()

        runOnUiThread {
            minutes.config[SemanticsActions.InsertTextAtCursor].action?.invoke(AnnotatedString("0"))
            minutes.config[SemanticsActions.OnImeAction].action?.invoke()
        }
        waitForIdle()

        onNodeWithTag(DURATION_MINUTES_TAG).assertDoesNotExist()
        assertEquals(Chosen(80), form.value)
    }

    /**
     * A tap on Save right after a digit, with nothing run between them (a touch takes no focus, so nothing is flushed,
     * and a busy main thread may queue the tap first): the digit is already dispatched, so a form that applies events
     * at once holds it, and 4 and 5 save 45 min, not 4.
     */
    @Test
    fun aReadInTheSameMomentAsADigitSeesThatDigit() = runComposeUiTest {
        val form = Form()
        showInput(form)
        onNodeWithText("Other").performClick()
        onNodeWithTag(DURATION_MINUTES_TAG).performTextInput("4")
        val minutes = onNodeWithTag(DURATION_MINUTES_TAG).fetchSemanticsNode()

        val saved = runOnUiThread {
            minutes.config[SemanticsActions.InsertTextAtCursor].action?.invoke(AnnotatedString("5"))
            form.value.savedMinutes
        }

        assertEquals(45, saved)
    }

    /**
     * With the window's presses watched at its root (S1181), a mouse press on a control below the open fields takes
     * focus at once, but the fields wait for its release, so nothing moves under it and the first click lands.
     */
    @Test
    fun aMouseClickBelowTheOpenFieldsLandsAtTheFirstClick() = runComposeUiTest {
        val form = Form()
        var clicks = 0
        setContent { Themed { AppPointerPressRoot { InputAbove(form) { clicks++ } } } }
        clickBelowWithHoursTyped(form) { clicks }
    }

    /** The same in a dialog, a window of its own that the root does not see: the dialog watches its own presses. */
    @Test
    fun aMouseClickBelowTheOpenFieldsInADialogLandsAtTheFirstClick() = runComposeUiTest {
        val form = Form()
        var clicks = 0
        setContent {
            Themed {
                AppPointerPressRoot { ModalDialogContainer(onDismissRequest = {}) { InputAbove(form) { clicks++ } } }
            }
        }
        clickBelowWithHoursTyped(form) { clicks }
    }
}
