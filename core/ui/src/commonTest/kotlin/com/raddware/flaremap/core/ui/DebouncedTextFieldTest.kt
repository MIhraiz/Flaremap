package com.raddware.flaremap.core.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.LocalSaveableStateRegistry
import androidx.compose.runtime.saveable.SaveableStateRegistry
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import com.raddware.flaremap.core.designsystem.AppButton
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

private const val FIELD = "field"
private const val SUBMIT = "submit"
private val Pause = 40.milliseconds

/**
 * A screen's State for one field, standing in for a Store: the text State holds, whether the last save failed, and
 * every text that was saved. With [appliesLater], each change waits in [pending] until [applyPending], as a Store
 * that reduces on another dispatcher.
 */
private class FormState(text: String = "", private val appliesLater: Boolean = false) {
    var text by mutableStateOf(text)
    var saveFailed by mutableStateOf(false)
    var fieldShown by mutableStateOf(true)
    var fieldEnabled by mutableStateOf(true)
    val changes = mutableListOf<String>()
    val submits = mutableListOf<String>()
    val pendingReports = mutableListOf<Boolean>()
    private val pending = mutableListOf<String>()

    fun change(new: String) {
        changes += new
        if (appliesLater) pending += new else text = new
    }

    fun applyPending() {
        pending.forEach { text = it }
        pending.clear()
    }
}

/**
 * One field and its submit button, as a screen writes them (ADR 0003): the button is enabled only while the field is
 * settled and its tap goes through `InputSync.submit` (UI-12); a save always fails.
 */
@Composable
private fun Form(state: FormState) {
    val sync = rememberInputSync(
        onSubmit = {
            state.submits += state.text
            state.saveFailed = true
        },
        onEdit = { state.pendingReports += it },
    )
    Column {
        if (state.fieldShown) {
            DebouncedTextField(
                value = state.text,
                onValueChange = if (state.fieldEnabled) state::change else null,
                sync = sync,
                label = "Name",
                modifier = Modifier.testTag(FIELD),
            )
        }
        AppButton(text = "Save", onClick = sync::submit, modifier = Modifier.testTag(SUBMIT), enabled = sync.isSettled)
    }
}

/** The same with a note's field. */
@Composable
private fun NoteForm(state: FormState) {
    val sync = rememberInputSync(
        onSubmit = { state.submits += state.text },
        onEdit = { state.pendingReports += it },
    )
    Column {
        if (state.fieldShown) {
            DebouncedNoteField(
                value = state.text,
                onValueChange = if (state.fieldEnabled) state::change else null,
                sync = sync,
                label = "Note",
                modifier = Modifier.testTag(FIELD),
            )
        }
        AppButton(text = "Save", onClick = sync::submit, modifier = Modifier.testTag(SUBMIT), enabled = sync.isSettled)
    }
}

/** UI-12 for the shared text field: its own text, one debounce, submit only once the text has reached State. */
class DebouncedTextFieldTest {
    @Test
    fun anErrorMessageIsShownUnderTheFieldAndMakesItAnError() = runComposeUiTest {
        var message by mutableStateOf<String?>(null)
        setContent {
            Themed {
                val label = FieldLabel("Name", message)
                DebouncedTextField("Itch", {}, rememberInputSync(), label, Modifier.testTag(FIELD))
            }
        }
        val isError = SemanticsMatcher.keyIsDefined(SemanticsProperties.Error)
        onNodeWithTag(FIELD).assert(!isError)

        message = "Another metric has this name."
        waitForIdle()

        onNodeWithTag(FIELD).assert(isError)
        onNodeWithText("Another metric has this name.", substring = true, useUnmergedTree = true).assertExists()
    }

    @Test
    fun submitDisabledUntilTypedTextReachesState() = runComposeUiTest {
        mainClock.autoAdvance = false
        val state = FormState()
        setContent { Themed { Form(state) } }
        onNodeWithTag(SUBMIT).assertIsEnabled()

        onNodeWithTag(FIELD).performTextReplacement("Ada")
        advanceBy(TextInputDebounce - Pause)
        onNodeWithTag(SUBMIT).assertIsNotEnabled()
        assertEquals("", state.text)

        advanceBy(Pause * 2)
        assertEquals("Ada", state.text)
        onNodeWithTag(SUBMIT).assertIsEnabled()
    }

    @Test
    fun aKeyboardSubmitInTheSameEventAsTypingIsIgnored() = runComposeUiTest {
        mainClock.autoAdvance = false
        val state = FormState()
        setContent { Themed { Form(state) } }

        onNodeWithTag(FIELD).performTextReplacement("Ada")
        onNodeWithTag(FIELD).performImeAction()
        assertEquals(emptyList(), state.submits)

        advanceBy(TextInputDebounce + Pause)
        onNodeWithTag(FIELD).performImeAction()
        assertEquals(listOf("Ada"), state.submits)
    }

    @Test
    fun aTapOnSubmitInTheSameEventAsTypingIsIgnored() = runComposeUiTest {
        mainClock.autoAdvance = false
        val state = FormState()
        setContent { Themed { Form(state) } }

        onNodeWithTag(FIELD).performTextReplacement("Ada")
        // The button's click action as the tap would reach it, before a frame shows the button disabled.
        onNodeWithTag(SUBMIT).performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(emptyList(), state.submits)

        advanceBy(TextInputDebounce + Pause)
        onNodeWithTag(SUBMIT).performClick()
        assertEquals(listOf("Ada"), state.submits)
    }

    @Test
    fun typingBackToAnEarlierTextIsSentWhenTheStoreAppliesChangesLater() = runComposeUiTest {
        mainClock.autoAdvance = false
        val state = FormState("Ada", appliesLater = true)
        setContent { Themed { Form(state) } }

        onNodeWithTag(FIELD).performTextReplacement("Adam")
        advanceBy(TextInputDebounce + Pause)
        onNodeWithTag(FIELD).performTextReplacement("Ada")
        advanceBy(TextInputDebounce + Pause)
        state.applyPending()
        advanceBy(Pause)

        assertEquals(listOf("Adam", "Ada"), state.changes)
        assertEquals("Ada", state.text)
        onNodeWithTag(SUBMIT).assertIsEnabled()
    }

    @Test
    fun aFieldThatLeavesWithinThePauseSendsItsText() = runComposeUiTest {
        mainClock.autoAdvance = false
        val state = FormState()
        setContent { Themed { Form(state) } }

        onNodeWithTag(FIELD).performTextReplacement("Ada")
        advanceBy(Pause)
        state.fieldShown = false
        advanceBy(Pause)

        assertEquals(listOf("Ada"), state.changes)
        assertEquals("Ada", state.text)
        advanceBy(TextInputDebounce)
        assertEquals(listOf("Ada"), state.changes, "Sent once")
        assertEquals(listOf(true, false), state.pendingReports, "Nothing is pending once it has gone")
    }

    @Test
    fun failedSaveKeepsInput() = runComposeUiTest {
        mainClock.autoAdvance = false
        val state = FormState()
        setContent { Themed { Form(state) } }
        onNodeWithTag(FIELD).performTextReplacement("Ada Lovelace ")
        advanceBy(TextInputDebounce + Pause)

        onNodeWithTag(SUBMIT).performClick()
        advanceBy(Pause)

        assertTrue(state.saveFailed)
        assertEquals(listOf("Ada Lovelace "), state.submits, "State holds the text unmodified")
        onNodeWithTag(FIELD).assertTextContains("Ada Lovelace ")
        onNodeWithTag(SUBMIT).assertIsEnabled()
    }

    @Test
    fun anUntouchedFieldSendsNothing() = runComposeUiTest {
        mainClock.autoAdvance = false
        val state = FormState("Ada")
        setContent { Themed { Form(state) } }

        advanceBy(TextInputDebounce * 3)

        assertEquals(emptyList(), state.changes)
        onNodeWithTag(FIELD).assertTextContains("Ada")
        onNodeWithTag(SUBMIT).assertIsEnabled()
    }

    @Test
    fun typingUndoneWithinThePauseSendsNothing() = runComposeUiTest {
        mainClock.autoAdvance = false
        val state = FormState("Ada")
        setContent { Themed { Form(state) } }

        onNodeWithTag(FIELD).performTextReplacement("Adam")
        advanceBy(TextInputDebounce / 2)
        onNodeWithTag(FIELD).performTextReplacement("Ada")
        advanceBy(TextInputDebounce * 3)

        assertEquals(emptyList(), state.changes)
        onNodeWithTag(SUBMIT).assertIsEnabled()
    }

    @Test
    fun onlyTheLastTextOfABurstIsSent() = runComposeUiTest {
        mainClock.autoAdvance = false
        val state = FormState()
        setContent { Themed { Form(state) } }

        listOf("A", "Ad", "Ada").forEach {
            onNodeWithTag(FIELD).performTextReplacement(it)
            advanceBy(TextInputDebounce / 2)
        }
        advanceBy(TextInputDebounce)

        assertEquals(listOf("Ada"), state.changes)
    }

    @Test
    fun theFieldIsFilledFromStateOnceAndKeepsItsTextAfter() = runComposeUiTest {
        val state = FormState("Ada")
        setContent { Themed { Form(state) } }

        state.text = "Bob"
        waitForIdle()

        onNodeWithTag(FIELD).assertTextContains("Ada")
        onNodeWithTag(SUBMIT).assertIsNotEnabled()
    }

    @Test
    fun typedTextSurvivesRecreationAndIsUnsettledOnTheFirstFrame() = runComposeUiTest {
        mainClock.autoAdvance = false
        val state = FormState(appliesLater = true)
        var shown by mutableStateOf(true)
        val first = SaveableStateRegistry(restoredValues = null) { true }
        var registry by mutableStateOf(first)
        setContent {
            CompositionLocalProvider(LocalSaveableStateRegistry provides registry) {
                if (shown) Themed { Form(state) }
            }
        }
        onNodeWithTag(FIELD).performTextReplacement("Ada")
        advanceBy(Pause)

        // The screen is recreated within the pause: its saved state is kept, the screen goes and comes back.
        val saved = first.performSave()
        shown = false
        advanceBy(Pause)
        registry = SaveableStateRegistry(restoredValues = saved) { true }
        shown = true
        mainClock.advanceTimeByFrame()

        // The text was sent as the field left, but the Store has not applied it yet.
        assertEquals(listOf("Ada"), state.changes)
        onNodeWithTag(FIELD).assertTextContains("Ada")
        onNodeWithTag(SUBMIT).assertIsNotEnabled()
        state.applyPending()
        advanceBy(Pause)
        assertEquals("Ada", state.text)
        onNodeWithTag(SUBMIT).assertIsEnabled()
    }

    @Test
    fun aFieldWithNoChangeHandlerIsDisabledFollowsStateAndNeverHoldsTheSync() = runComposeUiTest {
        mainClock.autoAdvance = false
        val state = FormState("Ada")
        setContent { Themed { Form(state) } }

        state.fieldEnabled = false
        state.text = "Grace"
        // From the first frame on.
        mainClock.advanceTimeByFrame()
        onNodeWithTag(FIELD).assertIsNotEnabled().assertTextContains("Grace")
        onNodeWithTag(SUBMIT).assertIsEnabled()

        state.fieldEnabled = true
        advanceBy(TextInputDebounce + Pause)
        onNodeWithTag(FIELD).assertIsEnabled().assertTextContains("Grace")
        onNodeWithTag(SUBMIT).assertIsEnabled()
        assertEquals(emptyList(), state.changes, "nothing sent")
    }

    // The note's field

    /** It keeps and sends its text as the one-line field does, and Enter is a new line, never a submit. */
    @Test
    fun aNotesFieldSendsItsTextAfterThePauseAndEnterDoesNotSubmit() = runComposeUiTest {
        mainClock.autoAdvance = false
        val state = FormState()
        setContent { Themed { NoteForm(state) } }

        onNodeWithTag(FIELD).performTextInput("dry")
        onNodeWithTag(FIELD).performKeyInput { pressKey(Key.Enter) }
        onNodeWithTag(SUBMIT).assertIsNotEnabled()
        assertEquals(listOf(true, true), state.pendingReports)
        assertEquals("", state.text)

        advanceBy(TextInputDebounce + Pause)
        assertEquals("dry\n", state.text)
        onNodeWithTag(SUBMIT).assertIsEnabled()
        assertEquals(emptyList(), state.submits)
    }

    @Test
    fun aNotesFieldThatLeavesSendsItsTextAndADisabledOneFollowsState() = runComposeUiTest {
        mainClock.autoAdvance = false
        val state = FormState("dry")
        setContent { Themed { NoteForm(state) } }
        onNodeWithTag(FIELD).performTextReplacement("dry skin")
        state.fieldShown = false
        advanceBy(Pause)
        assertEquals("dry skin", state.text)

        state.fieldShown = true
        state.fieldEnabled = false
        state.text = "wet"
        advanceBy(Pause)
        onNodeWithTag(FIELD).assertIsNotEnabled().assertTextContains("wet")
        onNodeWithTag(SUBMIT).assertIsEnabled()
    }

    /** Advances the clock by [duration], rounded up to whole frames, running each frame on the way. */
    private fun ComposeUiTest.advanceBy(duration: Duration) {
        mainClock.advanceTimeBy(duration.inWholeMilliseconds)
    }
}
