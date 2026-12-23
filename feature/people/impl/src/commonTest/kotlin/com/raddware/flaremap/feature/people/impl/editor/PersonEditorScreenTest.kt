package com.raddware.flaremap.feature.people.impl.editor

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.ui.NavDisplay
import com.raddware.flaremap.core.data.people.Relation
import com.raddware.flaremap.core.designsystem.AppBackInterceptionHost
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.feature.people.impl.ArabicPeopleStrings
import com.raddware.flaremap.feature.people.impl.EnglishPeopleStrings
import kotlin.test.Test
import kotlin.test.assertEquals

/** The editor draws each phase and sends its intents (UI-06, UI-11, UI-12, UI-16), in English. */
class PersonEditorScreenTest {
    private val strings = EnglishPeopleStrings
    private val form = PersonForm("Sam", Accent.Blue, IdentityShape.Arch, Relation.Me)
    private val editing = PersonEditorState(
        phase = ScreenPhase.Content(),
        personId = "p1",
        form = form,
        loaded = form,
        peopleCount = 2,
    )
    private val adding = PersonEditorState(phase = ScreenPhase.Content(), peopleCount = 1)
    private val intents = mutableListOf<PersonEditorIntent>()

    /**
     * Shows [initial] with the form's field intents applied to it, as a Store would, and every intent recorded. The
     * text field sends only after its pause, so a test moves the clock. The State shown is returned, to be changed.
     */
    private fun ComposeUiTest.show(initial: PersonEditorState): MutableState<PersonEditorState> {
        val shown = mutableStateOf(initial)
        var state by shown
        setContent {
            AppTheme(darkTheme = false) {
                PersonEditorScreen(
                    state = state,
                    onIntent = { intent ->
                        intents += intent
                        state = when (intent) {
                            is PersonEditorIntent.NameChanged ->
                                PersonEditorReducer.reduce(state, PersonEditorPartial.NameChanged(intent.name))

                            is PersonEditorIntent.AccentChosen ->
                                PersonEditorReducer.reduce(state, PersonEditorPartial.AccentChosen(intent.accent))

                            is PersonEditorIntent.ShapeChosen ->
                                PersonEditorReducer.reduce(state, PersonEditorPartial.ShapeChosen(intent.shape))

                            is PersonEditorIntent.RelationChosen ->
                                PersonEditorReducer.reduce(state, PersonEditorPartial.RelationChosen(intent.relation))

                            is PersonEditorIntent.InputPending ->
                                PersonEditorReducer.reduce(state, PersonEditorPartial.InputPending(intent.isPending))

                            else -> state
                        }
                    },
                )
            }
        }
        waitForIdle()
        return shown
    }

    private fun ComposeUiTest.nameField() = onNode(hasSetTextAction())

    private fun selected(text: String) = SemanticsMatcher.expectValue(
        androidx.compose.ui.semantics.SemanticsProperties.Selected,
        true,
    ) and androidx.compose.ui.test.hasText(text)

    /** Done when: Save is disabled while the name is empty, and enabled once typed text reaches State (UI-12). */
    @Test
    fun saveIsOffWhileTheNameIsEmptyAndOnOnceTheTypedNameReachesState() = runComposeUiTest {
        mainClock.autoAdvance = false
        show(adding)

        onNodeWithText(strings.save).assertIsNotEnabled()
        nameField().performTextReplacement("Rami")
        waitForIdle()
        // Typed but not yet in State: still off, and a tap does nothing.
        onNodeWithText(strings.save).assertIsNotEnabled()
        mainClock.advanceTimeBy(400)
        waitForIdle()

        onNodeWithText(strings.save).assertIsEnabled()
        onNodeWithText(strings.save).performClick()
        // The field reports its typing at once, so a navigation meanwhile asks (owner, 2026-12-22, S1046).
        assertEquals(PersonEditorIntent.InputPending(isPending = true), intents.first())
        assertEquals(PersonEditorIntent.NameChanged("Rami"), intents.first { it is PersonEditorIntent.NameChanged })
        assertEquals(PersonEditorIntent.Save, intents.last())
    }

    @Test
    fun saveGoesOffAgainWhenTheNameIsEmptiedOrOnlySpaces() = runComposeUiTest {
        mainClock.autoAdvance = false
        show(editing)
        onNodeWithText(strings.save).assertIsEnabled()

        nameField().performTextReplacement("   ")
        mainClock.advanceTimeBy(400)
        waitForIdle()

        onNodeWithText(strings.save).assertIsNotEnabled()
    }

    @Test
    fun saveIsOffWhileAWriteRuns() = runComposeUiTest {
        show(editing.copy(work = PersonEditorWork.Saving))

        onNodeWithText(strings.save).assertIsNotEnabled()
        onNodeWithText(strings.deletePerson).assertIsNotEnabled()
    }

    /** S1250: as the illness editor's form (S812), so nothing is typed or chosen that the write does not have. */
    @Test
    fun theFormIsDisabledWhileAWriteRuns() = runComposeUiTest {
        show(editing.copy(work = PersonEditorWork.Saving))

        onNode(hasText(strings.nameLabel)).assertIsNotEnabled().assertTextContains("Sam")
        onNodeWithText(strings.accentName(Accent.Rose)).assertIsNotEnabled()
        onNodeWithText(strings.shapeName(IdentityShape.Diamond)).assertIsNotEnabled()
        onNodeWithText(strings.relationName(Relation.CaredFor)).assertIsNotEnabled()
    }

    /** Typing after the tap on Save, before the form is off, is dropped; a failed save gives back a form that saves. */
    @Test
    fun afterAFailedSaveTheFieldShowsStateTakesTypingAndSaves() = runComposeUiTest {
        mainClock.autoAdvance = false
        val state = show(editing)

        nameField().performTextReplacement("Late")
        state.value = PersonEditorReducer.reduce(state.value, PersonEditorPartial.Working(PersonEditorWork.Saving))
        mainClock.advanceTimeBy(400)
        assertEquals("Sam", state.value.form.name)
        val failed = PersonEditorPartial.Rejected(PersonEditorError.SaveFailed)
        state.value = PersonEditorReducer.reduce(state.value, failed)
        mainClock.advanceTimeBy(400)

        nameField().assertIsEnabled().assertTextContains("Sam")
        assertEquals(false, state.value.hasPendingInput)
        onNodeWithText(strings.save).assertIsEnabled()
        nameField().performTextReplacement("Sami")
        mainClock.advanceTimeBy(400)
        assertEquals("Sami", state.value.form.name)
        onNodeWithText(strings.save).assertIsEnabled()
    }

    @Test
    fun aNewPersonIsTitledAddPersonAndHasNoDelete() = runComposeUiTest {
        show(adding)

        onNodeWithText(strings.newPersonTitle).assertIsDisplayed()
        onNodeWithText(strings.deletePerson).assertDoesNotExist()
    }

    @Test
    fun anExistingPersonIsTitledWithTheirNameAndFillsTheField() = runComposeUiTest {
        show(editing)

        onNodeWithText(strings.newPersonTitle).assertDoesNotExist()
        nameField().assertTextContains("Sam")
        onNodeWithText(strings.deletePerson).assertIsEnabled()
    }

    /** Done when: the last person's Delete is disabled with its reason. */
    @Test
    fun theLastPersonsDeleteIsOffAndSaysWhy() = runComposeUiTest {
        show(editing.copy(peopleCount = 1))

        onNodeWithText(strings.deletePerson).assertIsNotEnabled()
        onNodeWithText(strings.lastPersonReason).assertIsDisplayed()
    }

    @Test
    fun whenThereAreOthersTheReasonIsNotShown() = runComposeUiTest {
        show(editing)

        onNodeWithText(strings.lastPersonReason).assertDoesNotExist()
    }

    /** UI-11: Delete asks first, the question names the person and what goes, and each answer is its intent. */
    @Test
    fun deleteAsksFirstAndEachAnswerSendsItsIntent() = runComposeUiTest {
        show(editing)
        onNodeWithText(strings.deletePerson).performClick()
        assertEquals(listOf<PersonEditorIntent>(PersonEditorIntent.AskDelete), intents.toList())

        intents.clear()
        show(editing.copy(confirm = PersonEditorConfirm.DeletePerson))

        onNodeWithText(strings.deleteTitle("Sam")).assertIsDisplayed()
        onNodeWithText(strings.deleteBody("Sam")).assertIsDisplayed()
        onNodeWithText(strings.cancel).performClick()
        onNodeWithText(strings.delete).performClick()

        assertEquals(
            listOf<PersonEditorIntent>(PersonEditorIntent.DismissConfirm, PersonEditorIntent.ConfirmDelete),
            intents.toList(),
        )
    }

    @Test
    fun theDeleteQuestionNamesTheStoredPersonNotTheTypedName() = runComposeUiTest {
        show(editing.copy(form = form.copy(name = "Sama"), confirm = PersonEditorConfirm.DeletePerson))

        onNodeWithText(strings.deleteTitle("Sam")).assertIsDisplayed()
    }

    @Test
    fun theDiscardQuestionKeepsEditingOrDiscards() = runComposeUiTest {
        show(editing.copy(form = form.copy(name = "Sama"), confirm = PersonEditorConfirm.DiscardChanges))

        onNodeWithText(strings.discardTitle).assertIsDisplayed()
        onNodeWithText(strings.discardBody).assertIsDisplayed()
        onNodeWithText(strings.keepEditing).performClick()
        onNodeWithText(strings.discard).performClick()

        assertEquals(
            listOf<PersonEditorIntent>(PersonEditorIntent.DismissConfirm, PersonEditorIntent.ConfirmDiscard),
            intents.toList(),
        )
    }

    @Test
    fun theReplaceMeQuestionNamesTheOtherMeAndAsksToChangeOrCancel() = runComposeUiTest {
        show(
            editing.copy(
                form = form.copy(relation = Relation.Me),
                otherMe = "Noor",
                confirm = PersonEditorConfirm.ReplaceMe("Noor"),
            ),
        )

        onNodeWithText(strings.replaceMeTitle).assertIsDisplayed()
        onNodeWithText(strings.replaceMeBody("Noor")).assertIsDisplayed()
        onNodeWithText(strings.cancel).performClick()
        onNodeWithText(strings.replaceMe).performClick()

        assertEquals(
            listOf<PersonEditorIntent>(PersonEditorIntent.DismissConfirm, PersonEditorIntent.ConfirmReplaceMe),
            intents.toList(),
        )
    }

    @Test
    fun closeSendsBack() = runComposeUiTest {
        show(editing)

        onNodeWithContentDescription(strings.close).performClick()

        assertEquals(listOf<PersonEditorIntent>(PersonEditorIntent.Back()), intents.toList())
    }

    @Test
    fun theColourChipsAndTheShapeOptionsAreAllShownWithTheChosenOnesSelected() = runComposeUiTest {
        show(editing)

        Accent.entries.forEach { onNodeWithText(strings.accentName(it)).assertIsDisplayed() }
        IdentityShape.entries.forEach { onNodeWithText(strings.shapeName(it)).assertIsDisplayed() }
        onNode(selected(strings.accentName(Accent.Blue))).assertExists()
        onNode(selected(strings.shapeName(IdentityShape.Arch))).assertExists()
        onNode(selected(strings.accentName(Accent.Rose))).assertDoesNotExist()
        onNode(selected(strings.shapeName(IdentityShape.Diamond))).assertDoesNotExist()
    }

    @Test
    fun choosingAColourAndAShapeSendsThemAndMovesTheSelection() = runComposeUiTest {
        show(editing)

        onNodeWithText(strings.accentName(Accent.Rose)).performClick()
        onNodeWithText(strings.shapeName(IdentityShape.Diamond)).performClick()

        assertEquals(
            listOf<PersonEditorIntent>(
                PersonEditorIntent.AccentChosen(Accent.Rose),
                PersonEditorIntent.ShapeChosen(IdentityShape.Diamond),
            ),
            intents.toList(),
        )
        onNode(selected(strings.accentName(Accent.Rose))).assertExists()
        onNode(selected(strings.shapeName(IdentityShape.Diamond))).assertExists()
        onNode(selected(strings.accentName(Accent.Blue))).assertDoesNotExist()
    }

    /** MVI-02, UI-12, UI-16: a failed save leaves what was typed in the field and says what went wrong. */
    @Test
    fun aFailedSaveShowsItsOwnErrorAndKeepsTheTypedName() = runComposeUiTest {
        show(adding.copy(form = PersonForm("Rami"), error = PersonEditorError.SaveFailed))

        onNodeWithText(strings.saveFailed).assertIsDisplayed()
        nameField().assertTextContains("Rami")
        onNodeWithText(strings.save).assertIsEnabled()
    }

    @Test
    fun eachInlineErrorHasItsOwnWords() = runComposeUiTest {
        val words = mapOf(
            PersonEditorError.SaveFailed to strings.saveFailed,
            PersonEditorError.NameMissing to strings.nameMissing,
            PersonEditorError.DeleteFailed to strings.deleteFailed,
            PersonEditorError.LastPerson to strings.lastPersonReason,
            PersonEditorError.RefreshFailed to strings.didNotUpdate,
        )
        var shown by mutableStateOf<PersonEditorError?>(null)
        setContent {
            AppTheme(darkTheme = false) { PersonEditorScreen(editing.copy(error = shown), onIntent = {}) }
        }
        for ((error, text) in words) {
            shown = error
            waitForIdle()
            onNodeWithText(text).assertIsDisplayed()
        }
    }

    @Test
    fun theEditorsOwnFailuresAreWordedAndTheirActionsSendTheirIntents() = runComposeUiTest {
        show(PersonEditorState(phase = ScreenPhase.Error(PersonEditorFailure.DidNotLoad), personId = "p1"))
        onNodeWithText(strings.personDidNotLoad).assertIsDisplayed()
        onNodeWithText(strings.save).assertDoesNotExist()
        onNodeWithText(strings.tryAgain).performClick()
        assertEquals(listOf<PersonEditorIntent>(PersonEditorIntent.Load), intents.toList())
    }

    @Test
    fun aRemovedPersonIsWordedAndItsActionGoesBack() = runComposeUiTest {
        show(PersonEditorState(phase = ScreenPhase.Error(PersonEditorFailure.Removed), personId = "p1"))

        onNodeWithText(strings.personRemoved).assertIsDisplayed()
        onNodeWithText(strings.back).performClick()

        assertEquals(listOf<PersonEditorIntent>(PersonEditorIntent.Back()), intents.toList())
    }

    @Test
    fun anUnknownFailureIsNotWordedAsTheEditorsOwn() = runComposeUiTest {
        show(PersonEditorState(phase = ScreenPhase.Error(ScreenError.Unexpected), personId = "p1"))

        onNodeWithText(strings.personDidNotLoad).assertDoesNotExist()
        onNodeWithText(strings.personRemoved).assertDoesNotExist()
        onNodeWithText(strings.save).assertDoesNotExist()
    }

    @Test
    fun whileLoadingNoFormShows() = runComposeUiTest {
        show(PersonEditorState(personId = "p1"))

        onNodeWithText(strings.save).assertDoesNotExist()
    }

    /** "Who is this?" is back (owner, 2026-12-13): both answers, the form's chosen, and a tap sends the choice. */
    @Test
    fun whoIsThisShowsBothAnswersWithTheFormsChosenAndSendsTheChoice() = runComposeUiTest {
        show(adding)

        onNodeWithText(strings.whoIsThisLabel).assertIsDisplayed()
        onNode(selected(strings.relationName(Relation.CaredFor))).assertExists()
        onNode(selected(strings.relationName(Relation.Me))).assertDoesNotExist()
        onNodeWithText(strings.relationName(Relation.Me)).performClick()

        assertEquals(listOf<PersonEditorIntent>(PersonEditorIntent.RelationChosen(Relation.Me)), intents.toList())
        onNode(selected(strings.relationName(Relation.Me))).assertExists()
    }

    @Test
    fun anExistingMeIsShownAsMe() = runComposeUiTest {
        show(editing)

        onNode(selected(strings.relationName(Relation.Me))).assertExists()
    }

    /** UI-12: Close inside the pause, with typing State has not received, says so, so it asks before dropping it. */
    @Test
    fun closeWithTypingStillInTheFieldSendsBackWithPendingInput() = runComposeUiTest {
        mainClock.autoAdvance = false
        show(editing)

        nameField().performTextReplacement("Sama")
        waitForIdle()
        onNodeWithContentDescription(strings.close).performClick()
        mainClock.advanceTimeBy(400)
        waitForIdle()
        onNodeWithContentDescription(strings.close).performClick()

        val backs = intents.filterIsInstance<PersonEditorIntent.Back>()
        assertEquals(listOf(true, false), backs.map { it.pendingInput })
    }

    /**
     * The host's back, the system's, Escape, the scrim or a drag, reaches the Back intent while the editor would ask
     * (MVI-11), and is a plain pop when it would just leave. Whether it intercepts comes from `backAction`, the
     * function the Processor decides by, so both answer each row of one table alike.
     */
    @Test
    fun theHostsBackReachesTheBackIntentExactlyWhenTheSharedFunctionSaysTheEditorWouldNotJustLeave() =
        runComposeUiTest {
            var row by mutableStateOf(PersonEditorBackTable.rows.first())
            var popped = 0
            var hostBack: (() -> Unit)? = null
            setContent {
                AppTheme(darkTheme = false) {
                    AppBackInterceptionHost<String>(
                        topContentKey = { EDITOR_KEY },
                        pop = { popped++ },
                    ) { decorator, onBack ->
                        hostBack = onBack
                        NavDisplay(
                            backStack = listOf(EDITOR_KEY),
                            onBack = onBack,
                            entryDecorators = listOf(decorator),
                            entryProvider = { key ->
                                NavEntry(key, contentKey = key) {
                                    PersonEditorScreen(row.state, onIntent = { intent -> intents += intent })
                                }
                            },
                        )
                    }
                }
            }
            // Typing still in the field is the screen's own; the Processor's table covers those rows.
            for (each in PersonEditorBackTable.rows.filterNot { it.pendingInput }) {
                row = each
                intents.clear()
                popped = 0
                waitForIdle()

                runOnIdle { hostBack?.invoke() }
                waitForIdle()

                val intercepted = intents.filterIsInstance<PersonEditorIntent.Back>().isNotEmpty()
                assertEquals(each.expected != PersonEditorBack.Leave, intercepted, "$each")
                assertEquals(if (intercepted) 0 else 1, popped, "$each")
            }
        }

    /** A mouse user can always leave: the title row and Close show while loading and after a failure. */
    @Test
    fun theTitleRowAndCloseShowInEveryPhase() = runComposeUiTest {
        val phases = listOf(
            ScreenPhase.Loading,
            ScreenPhase.Error(PersonEditorFailure.DidNotLoad),
            ScreenPhase.Error(PersonEditorFailure.Removed),
            ScreenPhase.Error(ScreenError.Unexpected),
        )
        var phase by mutableStateOf<ScreenPhase>(phases.first())
        setContent {
            AppTheme(darkTheme = false) {
                PersonEditorScreen(PersonEditorState(phase = phase, personId = "p1"), onIntent = { intents += it })
            }
        }
        for (each in phases) {
            phase = each
            waitForIdle()
            onNodeWithText(strings.editPersonTitle).assertIsDisplayed()
            onNodeWithContentDescription(strings.close).performClick()
        }

        assertEquals(phases.size, intents.count { it is PersonEditorIntent.Back })
    }

    /** UI-13: a failed write is the failed-save banner at the top, and its Dismiss clears it. */
    @Test
    fun aFailedSaveIsTheBannerAndItsDismissSendsDismissError() = runComposeUiTest {
        show(editing.copy(error = PersonEditorError.SaveFailed))

        onNodeWithText(strings.saveFailed).assertIsDisplayed()
        onNodeWithContentDescription(strings.dismiss).performClick()

        assertEquals(listOf<PersonEditorIntent>(PersonEditorIntent.DismissError), intents.toList())
    }

    /** UI-14: the failed-save message and the replace-Me question's text are one sentence each. */
    @Test
    fun theFailedSaveMessageIsOneSentence() {
        val texts = listOf(EnglishPeopleStrings, ArabicPeopleStrings).flatMap {
            listOf(it.saveFailed, it.replaceMeBody("Noor"))
        }
        for (text in texts) {
            assertEquals(false, text.trimEnd('.').contains(". "), text)
        }
    }

    /** The question names who was "Me" when it was asked, even if the State's name changes or goes. */
    @Test
    fun theReplaceMeQuestionKeepsTheNameItWasAskedWith() = runComposeUiTest {
        show(editing.copy(otherMe = null, confirm = PersonEditorConfirm.ReplaceMe("Noor")))

        onNodeWithText(strings.replaceMeBody("Noor")).assertIsDisplayed()
    }

    /** UI-16: a hidden person saved as "Me" is told to unhide them first, under the form. */
    @Test
    fun aHiddenPersonSavedAsMeIsToldToUnhideThemFirst() = runComposeUiTest {
        show(editing.copy(hidden = true, error = PersonEditorError.HiddenMe))

        onNodeWithText(strings.hiddenMe).assertIsDisplayed()
    }
}

private const val EDITOR_KEY = "editor"
