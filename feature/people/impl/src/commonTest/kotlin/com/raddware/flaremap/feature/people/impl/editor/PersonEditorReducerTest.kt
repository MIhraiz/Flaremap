package com.raddware.flaremap.feature.people.impl.editor

import com.raddware.flaremap.core.data.people.Person
import com.raddware.flaremap.core.data.people.Relation
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.core.navigation.EditorDraft
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.time.Instant

/** Every partial in each phase the editor uses (MVI-06), with and without work, an error and a question. */
class PersonEditorReducerTest {
    private val stored =
        Person("p1", "Sam", Accent.Blue, IdentityShape.Arch, Relation.Me, false, 0, Instant.fromEpochMilliseconds(0))
    private val storedForm = PersonForm("Sam", Accent.Blue, IdentityShape.Arch, Relation.Me)
    private val typedForm = PersonForm("Sama", Accent.Rose, IdentityShape.Diamond, Relation.CaredFor)

    private val loading = PersonEditorState(personId = "p1")
    private val didNotLoad = loading.copy(phase = ScreenPhase.Error(PersonEditorFailure.DidNotLoad))
    private val removed = loading.copy(phase = ScreenPhase.Error(PersonEditorFailure.Removed))
    private val shown = loading.copy(
        phase = ScreenPhase.Content(),
        form = typedForm,
        loaded = storedForm,
        peopleCount = 2,
    )
    private val nothingShown = listOf(loading, didNotLoad, removed)
    private val errors = listOf(
        null,
        PersonEditorError.SaveFailed,
        PersonEditorError.NameMissing,
        PersonEditorError.DeleteFailed,
        PersonEditorError.LastPerson,
        PersonEditorError.RefreshFailed,
        PersonEditorError.HiddenMe,
    )
    private val questions = listOf(
        null,
        PersonEditorConfirm.DeletePerson,
        PersonEditorConfirm.DiscardChanges,
        PersonEditorConfirm.ReplaceMe("Noor"),
    )

    private fun reduce(state: PersonEditorState, partial: PersonEditorPartial) =
        PersonEditorReducer.reduce(state, partial)

    @Test
    fun loadingWithNothingShownIsLoadingAndWithTheFormShownChangesNothing() {
        for (state in nothingShown) assertEquals(loading, reduce(state, PersonEditorPartial.Loading))
        assertEquals(shown, reduce(shown, PersonEditorPartial.Loading))
    }

    @Test
    fun theFirstLoadFillsTheFormFromThePersonAndKeepsTheirRelation() {
        for (state in nothingShown) {
            assertEquals(
                loading.copy(
                    phase = ScreenPhase.Content(),
                    form = storedForm,
                    loaded = storedForm,
                    peopleCount = 3,
                ),
                reduce(state, PersonEditorPartial.Loaded(stored, peopleCount = 3)),
            )
        }
    }

    @Test
    fun aNewPersonStartsWithTheFirstAccentTheFirstShapeAndNoName() {
        val new = PersonEditorState(personId = null)

        val filled = reduce(new, PersonEditorPartial.Loaded(person = null, peopleCount = 1))

        assertEquals(PersonEditorState(phase = ScreenPhase.Content(), peopleCount = 1), filled)
        assertEquals(PersonForm("", Accent.Terracotta, IdentityShape.Square, Relation.CaredFor), filled.form)
    }

    /**
     * UI-12, MVI-02: a later load keeps what was typed and every other field, and only the count moves; it also ends
     * the refresh error, which a load that worked has answered, and no other error.
     */
    @Test
    fun aLaterLoadChangesOnlyThePeopleCountAndEndsTheRefreshError() {
        for (error in errors) {
            for (question in questions) {
                val state = shown.copy(error = error, confirm = question, work = PersonEditorWork.Saving)

                val changedElsewhere = stored.copy(name = "Someone else", accent = Accent.Olive)
                assertEquals(
                    state.copy(peopleCount = 1, error = error.takeUnless { it == PersonEditorError.RefreshFailed }),
                    reduce(state, PersonEditorPartial.Loaded(changedElsewhere, peopleCount = 1)),
                )
            }
        }
    }

    /** At most one "Me": who the other one is comes with the first load and every later one, never from typing. */
    @Test
    fun everyLoadKeepsTheNameOfTheOtherMeCurrentAndTheFormUntouched() {
        for (state in nothingShown) {
            val first = reduce(state, PersonEditorPartial.Loaded(stored, peopleCount = 3, otherMe = "Noor"))
            assertEquals("Noor", first.otherMe)
        }

        val later =
            reduce(shown.copy(otherMe = "Noor"), PersonEditorPartial.Loaded(stored, peopleCount = 2, otherMe = "Kim"))
        assertEquals(shown.copy(otherMe = "Kim"), later)
        assertEquals(shown, reduce(shown.copy(otherMe = "Noor"), PersonEditorPartial.Loaded(stored, peopleCount = 2)))
    }

    @Test
    fun aFailureWithNothingShownIsItsOwnErrorAndAnUnknownOneStaysGeneric() {
        for (state in listOf(loading, didNotLoad)) {
            for (kind in listOf(PersonEditorFailure.DidNotLoad, ScreenError.Unexpected, ScreenError.Offline)) {
                assertEquals(
                    loading.copy(phase = ScreenPhase.Error(kind)),
                    reduce(state, PersonEditorPartial.Failed(kind)),
                )
            }
        }
    }

    /** MVI-02: a failure with the form shown keeps the form, as the refresh error. */
    @Test
    fun aFailureWithTheFormShownStaysInContentAndKeepsEverything() {
        for (kind in listOf(PersonEditorFailure.DidNotLoad, ScreenError.Unexpected)) {
            assertEquals(
                shown.copy(error = PersonEditorError.RefreshFailed),
                reduce(shown, PersonEditorPartial.Failed(kind)),
            )
        }
    }

    /** The one MVI-02 exception: removed while shown replaces and clears the form. */
    @Test
    fun aPersonRemovedWhileTheFormIsShownReplacesAndClearsIt() {
        for (error in errors) {
            for (question in questions) {
                for (work in listOf(null, PersonEditorWork.Saving)) {
                    val state = shown.copy(error = error, confirm = question, work = work)

                    assertEquals(removed, reduce(state, PersonEditorPartial.Removed))
                }
            }
        }
        for (state in nothingShown) assertEquals(removed, reduce(state, PersonEditorPartial.Removed))
    }

    /** The person's own Delete is about to close the editor, so the removal it causes is not shown. */
    @Test
    fun theRemovalCausedByTheEditorsOwnDeleteIsNotShown() {
        val deleting = shown.copy(work = PersonEditorWork.Deleting)

        assertEquals(deleting, reduce(deleting, PersonEditorPartial.Removed))
    }

    /**
     * Saved, deleted or discarded, the editor has left: the write and the question end, and nothing changes it after,
     * not the removal its own Delete causes, not a load, a question or typing (S1043).
     */
    @Test
    fun anEditorThatHasLeftChangesNoMore() {
        val asking = shown.copy(work = PersonEditorWork.Deleting, confirm = PersonEditorConfirm.DeletePerson)
        val left = reduce(asking, PersonEditorPartial.Left)
        assertEquals(shown.copy(hasLeft = true), left)
        assertEquals(false, left.isEditable)
        assertEquals(PersonEditorBack.Leave, left.backAction(pendingInput = true))

        val later = listOf(
            PersonEditorPartial.Removed,
            PersonEditorPartial.Loading,
            PersonEditorPartial.Loaded(stored, 3, otherMe = "Noor"),
            PersonEditorPartial.Failed(ScreenError.Unexpected),
            PersonEditorPartial.NameChanged("Other"),
            PersonEditorPartial.RelationChosen(Relation.Me),
            PersonEditorPartial.Working(PersonEditorWork.Saving),
            PersonEditorPartial.Rejected(PersonEditorError.SaveFailed),
            PersonEditorPartial.Asked(PersonEditorConfirm.DiscardChanges),
            PersonEditorPartial.AskedAgain(PersonEditorConfirm.DiscardChanges),
        )
        for (partial in later) assertEquals(left, reduce(left, partial), "$partial")
    }

    /**
     * What a navigation by the user is told: what a back would do, with the name field's last report of typing it has
     * not sent yet counted as a change (owner, 2026-12-22: "Yes, ask there too").
     */
    @Test
    fun theDraftIsWhatABackWouldDo() {
        val unchanged = shown.copy(form = storedForm)
        assertEquals(EditorDraft.Unchanged, unchanged.draft)
        assertEquals(EditorDraft.Changed, shown.draft, "typed changes")
        val pending = reduce(unchanged, PersonEditorPartial.InputPending(isPending = true))
        assertEquals(EditorDraft.Changed, pending.draft, "typing not sent yet")
        assertEquals(EditorDraft.Unchanged, reduce(pending, PersonEditorPartial.InputPending(false)).draft)
        assertEquals(EditorDraft.Saving, shown.copy(work = PersonEditorWork.Saving).draft)
        assertEquals(EditorDraft.Saving, unchanged.copy(work = PersonEditorWork.Deleting).draft)
        assertEquals(EditorDraft.Unchanged, shown.copy(hasLeft = true, hasPendingInput = true).draft, "it has left")
        assertEquals(EditorDraft.Unchanged, removed.draft, "no form shown")
    }

    /**
     * The field partials and the closed question in every phase (MVI-06): each changes only its own part, also with
     * no form shown, and an editor that has left takes none of them (S1043).
     */
    @Test
    fun theFieldPartialsAndTheClosedQuestionInEveryPhase() {
        for (state in nothingShown + listOf(shown)) {
            for (pending in listOf(true, false)) {
                val before = state.copy(hasPendingInput = !pending)
                assertEquals(
                    before.copy(hasPendingInput = pending),
                    reduce(before, PersonEditorPartial.InputPending(pending)),
                )
            }
            assertEquals(
                state.copy(form = state.form.copy(accent = Accent.Olive)),
                reduce(state, PersonEditorPartial.AccentChosen(Accent.Olive)),
            )
            assertEquals(
                state.copy(form = state.form.copy(shape = IdentityShape.Pill)),
                reduce(state, PersonEditorPartial.ShapeChosen(IdentityShape.Pill)),
            )
            for (question in questions) {
                assertEquals(state, reduce(state.copy(confirm = question), PersonEditorPartial.ConfirmDismissed))
            }
        }
        val left = shown.copy(hasLeft = true)
        val partials = listOf(
            PersonEditorPartial.InputPending(true),
            PersonEditorPartial.AccentChosen(Accent.Olive),
            PersonEditorPartial.ShapeChosen(IdentityShape.Pill),
            PersonEditorPartial.ConfirmDismissed,
        )
        for (partial in partials) assertEquals(left, reduce(left, partial), "$partial")
    }

    @Test
    fun typingAndChoosingChangeOnlyTheirFieldAndKeepEverythingElse() {
        for (error in errors) {
            for (question in questions) {
                val state = shown.copy(error = error, confirm = question)

                assertEquals(
                    state.copy(form = typedForm.copy(name = "Sa")),
                    reduce(state, PersonEditorPartial.NameChanged("Sa")),
                )
                assertEquals(
                    state.copy(form = typedForm.copy(accent = Accent.SeaGreen)),
                    reduce(state, PersonEditorPartial.AccentChosen(Accent.SeaGreen)),
                )
                assertEquals(
                    state.copy(form = typedForm.copy(shape = IdentityShape.Pill)),
                    reduce(state, PersonEditorPartial.ShapeChosen(IdentityShape.Pill)),
                )
                assertEquals(
                    state.copy(form = typedForm.copy(relation = Relation.Me)),
                    reduce(state, PersonEditorPartial.RelationChosen(Relation.Me)),
                )
            }
        }
    }

    @Test
    fun dismissingTheErrorClearsOnlyTheError() {
        for (error in errors) {
            for (question in questions) {
                val state = shown.copy(error = error, confirm = question)

                assertEquals(state.copy(error = null), reduce(state, PersonEditorPartial.ErrorDismissed))
            }
        }
    }

    /** UI-12: the text is stored as typed, with its spaces. */
    @Test
    fun theNameIsStoredUnmodified() {
        assertEquals("  Sam  ", reduce(shown, PersonEditorPartial.NameChanged("  Sam  ")).form.name)
    }

    @Test
    fun aWriteStartingClearsTheErrorAndTheQuestionAndKeepsTheForm() {
        for (error in errors) {
            for (question in questions) {
                for (work in PersonEditorWork.entries) {
                    assertEquals(
                        shown.copy(work = work),
                        reduce(shown.copy(error = error, confirm = question), PersonEditorPartial.Working(work)),
                    )
                }
            }
        }
    }

    /** MVI-02, UI-12: a failed write returns to the form as it was, with its error, and closes the question. */
    @Test
    fun aFailedWriteKeepsTheFormAndShowsItsOwnError() {
        for (work in PersonEditorWork.entries) {
            for (question in questions) {
                for (error in errors.filterNotNull()) {
                    assertEquals(
                        shown.copy(error = error),
                        reduce(shown.copy(work = work, confirm = question), PersonEditorPartial.Rejected(error)),
                    )
                }
            }
        }
    }

    @Test
    fun aQuestionIsAskedAndDismissed() {
        for (question in questions.filterNotNull()) {
            assertEquals(shown.copy(confirm = question), reduce(shown, PersonEditorPartial.Asked(question)))
            assertEquals(shown, reduce(shown.copy(confirm = question), PersonEditorPartial.ConfirmDismissed))
        }
    }

    /** A save refused because another "Me" appeared ends the write and asks again, whatever was open (UI-16). */
    @Test
    fun aRefusedSaveAsksAgainAndEndsTheWrite() {
        val again = PersonEditorConfirm.ReplaceMe("Kim")
        for (error in errors) {
            for (question in questions) {
                val state = shown.copy(error = error, confirm = question, work = PersonEditorWork.Saving)

                assertEquals(
                    shown.copy(confirm = again),
                    reduce(state, PersonEditorPartial.AskedAgain(again)),
                )
            }
        }
    }

    /** Whether the stored person is hidden comes with every load, never from typing ("Me" is never hidden). */
    @Test
    fun everyLoadKeepsWhetherThePersonIsHidden() {
        for (state in nothingShown) {
            assertEquals(true, reduce(state, PersonEditorPartial.Loaded(stored.copy(hidden = true), 1)).hidden)
        }
        val hiddenNow = reduce(shown, PersonEditorPartial.Loaded(stored.copy(hidden = true), peopleCount = 2))
        assertEquals(shown.copy(hidden = true), hiddenNow)
        assertEquals(shown, reduce(hiddenNow, PersonEditorPartial.Loaded(stored, peopleCount = 2)))
    }

    /** S1250: a running write was given the form, so no change to it is taken; the field's report still is. */
    @Test
    fun aRunningWriteTakesNoChangeToTheForm() {
        val changes = listOf(
            PersonEditorPartial.NameChanged("Noor"),
            PersonEditorPartial.AccentChosen(Accent.Olive),
            PersonEditorPartial.ShapeChosen(IdentityShape.Arch),
            PersonEditorPartial.RelationChosen(Relation.Me),
        )
        for (work in PersonEditorWork.entries) {
            val busy = shown.copy(work = work)
            for (change in changes) {
                assertNotEquals(shown, reduce(shown, change), "$change changes the form")
                assertEquals(busy, reduce(busy, change), "$change while $work")
            }
            assertEquals(busy.copy(hasPendingInput = true), reduce(busy, PersonEditorPartial.InputPending(true)))
        }
    }

    /** A write that is running takes no new question. */
    @Test
    fun noQuestionIsAskedWhileAWriteRuns() {
        for (work in PersonEditorWork.entries) {
            val busy = shown.copy(work = work)

            assertEquals(busy, reduce(busy, PersonEditorPartial.Asked(PersonEditorConfirm.DeletePerson)))
        }
    }

    @Test
    fun theStateWorksOutWhatChangedWhatCanBeSavedAndWhatCanBeDeleted() {
        assertEquals(true, shown.isChanged)
        assertEquals(false, shown.copy(form = storedForm).isChanged)
        assertEquals(true, shown.copy(form = storedForm.copy(relation = Relation.CaredFor)).isChanged)
        assertEquals(true, shown.isNameValid)
        assertEquals(false, shown.copy(form = typedForm.copy(name = "  ")).isNameValid)
        assertEquals(true, shown.canDelete)
        assertEquals(false, shown.copy(peopleCount = 1).canDelete, "the last person")
        assertEquals(false, shown.copy(personId = null).canDelete, "a new person")
        assertEquals(true, shown.copy(work = PersonEditorWork.Saving).isBusy)
    }
}
