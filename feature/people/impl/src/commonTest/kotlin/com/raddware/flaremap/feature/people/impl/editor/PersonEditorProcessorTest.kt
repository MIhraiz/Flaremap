package com.raddware.flaremap.feature.people.impl.editor

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.people.Person
import com.raddware.flaremap.core.data.people.PersonDetails
import com.raddware.flaremap.core.data.people.PersonRepository
import com.raddware.flaremap.core.data.people.Relation
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.core.mvi.StoreLogic
import com.raddware.flaremap.core.testing.FakePersonRepository
import com.raddware.flaremap.core.testing.StoreHarness
import com.raddware.flaremap.feature.people.api.PersonEditorRoute
import com.raddware.flaremap.feature.people.impl.FakePeopleNavigation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

private typealias Harness = StoreHarness<PersonEditorState, PersonEditorIntent, PersonEditorPartial, Nothing>

/** The editor's Processor, Reducer and policy on a real Store, with the fake repository and navigation. */
class PersonEditorProcessorTest {
    private val repository = FakePersonRepository()
    private val navigation = FakePeopleNavigation()
    private val sam = PersonDetails("Sam", Accent.Blue, IdentityShape.Arch, Relation.Me)
    private val noor = PersonDetails("Noor", Accent.Olive, IdentityShape.Pill, Relation.CaredFor)
    private val closed = listOf<FakePeopleNavigation.Call>(FakePeopleNavigation.Call.CloseEditor)

    private fun TestScope.harness(personId: String?, people: PersonRepository = repository) = StoreHarness(
        this,
        PersonEditorState(personId = personId),
        StoreLogic(
            PersonEditorProcessor(PersonEditorRoute(personId), people, navigation),
            PersonEditorReducer,
            ::personEditorPolicy,
        ),
        startIntents = listOf<PersonEditorIntent>(PersonEditorIntent.Load),
    )

    private suspend fun add(details: PersonDetails): Person {
        val created = repository.create(details)
        assertIs<Outcome.Success<Person>>(created)
        return created.value
    }

    private fun Person.form() = PersonForm(name, accent, shape, relation)

    /** [sam] and [noor] exist and the editor shows Sam, with some typed changes. */
    private suspend fun TestScope.editingSam(): Pair<Harness, Person> {
        val first = add(sam)
        add(noor)
        val harness = harness(first.id)
        advanceUntilIdle()
        return harness to first
    }

    private fun Harness.type(name: String) = dispatch(PersonEditorIntent.NameChanged(name))

    // Loading

    @Test
    fun anExistingPersonFillsTheFormAndKeepsTheirRelation() = runTest {
        val (harness, first) = editingSam()

        assertEquals(
            PersonEditorState(
                phase = ScreenPhase.Content(),
                personId = first.id,
                form = first.form(),
                loaded = first.form(),
                peopleCount = 2,
            ),
            harness.state,
        )
    }

    @Test
    fun aNewPersonIsContentWithTheDefaults() = runTest {
        add(sam)
        val harness = harness(personId = null)
        advanceUntilIdle()

        assertEquals(
            PersonEditorState(phase = ScreenPhase.Content(), peopleCount = 1, otherMe = "Sam"),
            harness.state,
        )
    }

    @Test
    fun theEditorIsLoadingUntilThePersonArrives() = runTest {
        val first = add(sam)
        val harness = harness(first.id)

        assertEquals(PersonEditorState(personId = first.id), harness.state)
    }

    @Test
    fun anUnknownPersonIsTheRemovedError() = runTest {
        val harness = harness("nobody")
        advanceUntilIdle()

        assertEquals(
            PersonEditorState(phase = ScreenPhase.Error(PersonEditorFailure.Removed), personId = "nobody"),
            harness.state,
        )
    }

    /** MVI-02's exception: removed elsewhere while shown replaces the form and clears what was typed. */
    @Test
    fun aPersonDeletedElsewhereWhileShownReplacesTheFormWithTheRemovedError() = runTest {
        val (harness, first) = editingSam()
        harness.type("Sami")
        advanceUntilIdle()

        repository.delete(first.id)
        advanceUntilIdle()

        assertEquals(
            PersonEditorState(phase = ScreenPhase.Error(PersonEditorFailure.Removed), personId = first.id),
            harness.state,
        )
    }

    /** UI-12: a change made elsewhere while the user types never overwrites the form. */
    @Test
    fun aChangeElsewhereWhileEditingKeepsWhatWasTyped() = runTest {
        val (harness, first) = editingSam()
        harness.type("Sami")
        advanceUntilIdle()

        repository.update(first.id, sam.copy(name = "Someone else", accent = Accent.Mustard))
        add(PersonDetails("Rami", Accent.Rose, IdentityShape.Square, Relation.CaredFor))
        advanceUntilIdle()

        assertEquals(PersonForm("Sami", Accent.Blue, IdentityShape.Arch, Relation.Me), harness.state.form)
        assertEquals(first.form(), harness.state.loaded)
        assertEquals(3, harness.state.peopleCount)
    }

    @Test
    fun aFailedLoadIsItsOwnErrorAndLoadingAgainShowsTheForm() = runTest {
        val first = add(sam)
        repository.failure = AppError.Storage
        val harness = harness(first.id)
        advanceUntilIdle()
        assertEquals(
            PersonEditorState(phase = ScreenPhase.Error(PersonEditorFailure.DidNotLoad), personId = first.id),
            harness.state,
        )

        repository.failure = null
        harness.dispatch(PersonEditorIntent.Load)
        advanceUntilIdle()

        assertEquals(
            PersonEditorState(ScreenPhase.Content(), first.id, first.form(), first.form(), 1),
            harness.state,
        )
    }

    /** UI-16: each repository error while loading is the editor's own, never the generic message. */
    @Test
    fun everyRepositoryErrorWhileLoadingIsItsOwn() = runTest {
        val first = add(sam)
        val expected = mapOf(
            AppError.NotFound to PersonEditorFailure.Removed,
            AppError.Invalid to PersonEditorFailure.DidNotLoad,
            AppError.Storage to PersonEditorFailure.DidNotLoad,
            AppError.NotAvailable to PersonEditorFailure.DidNotLoad,
            AppError.Unexpected to PersonEditorFailure.DidNotLoad,
        )
        for ((error, failure) in expected) {
            repository.failure = error
            val harness = harness(first.id)
            advanceUntilIdle()

            assertEquals(ScreenPhase.Error(failure), harness.state.phase, "$error")
        }
    }

    /** MVI-02: a failure with the form shown keeps the form and what was typed, as the refresh error. */
    @Test
    fun aFailedReloadWithTheFormShownKeepsItAndShowsTheRefreshError() = runTest {
        val (harness, first) = editingSam()
        harness.type("Sami")
        advanceUntilIdle()

        repository.failure = AppError.Storage
        harness.dispatch(PersonEditorIntent.Load)
        advanceUntilIdle()

        assertEquals(ScreenPhase.Content(), harness.state.phase)
        assertEquals(PersonEditorError.RefreshFailed, harness.state.error)
        assertEquals(PersonForm("Sami", first.accent, first.shape, first.relation), harness.state.form)
    }

    @Test
    fun aRepositoryThatThrowsIsAFailureAndTheStoreGoesOn() = runTest {
        val throwing = object : PersonRepository by repository {
            override fun observeVisible(): Flow<Outcome<List<Person>>> = flow { error("repository") }
        }
        val harness = harness(personId = null, throwing)
        advanceUntilIdle()

        assertEquals(PersonEditorState(phase = ScreenPhase.Error(ScreenError.Unexpected)), harness.state)
        assertEquals(1, harness.failures.size)

        harness.dispatch(PersonEditorIntent.Back())
        advanceUntilIdle()
        assertEquals(closed, navigation.calls)
    }

    // Editing

    @Test
    fun typingAndChoosingAreStoredAsTyped() = runTest {
        val (harness, first) = editingSam()

        harness.type("  Sami ")
        harness.dispatch(PersonEditorIntent.AccentChosen(Accent.Mustard))
        harness.dispatch(PersonEditorIntent.ShapeChosen(IdentityShape.Diamond))
        advanceUntilIdle()

        assertEquals(PersonForm("  Sami ", Accent.Mustard, IdentityShape.Diamond, Relation.Me), harness.state.form)
        assertEquals(first.form(), harness.state.loaded)
    }

    // Save

    @Test
    fun savingANewPersonCreatesThemTrimmedAsSomeoneCaredForAndGoesBack() = runTest {
        val harness = harness(personId = null)
        advanceUntilIdle()
        harness.type("  Rami ")
        harness.dispatch(PersonEditorIntent.AccentChosen(Accent.Rose))
        harness.dispatch(PersonEditorIntent.ShapeChosen(IdentityShape.Diamond))
        advanceUntilIdle()

        harness.dispatch(PersonEditorIntent.Save)
        advanceUntilIdle()

        val saved = repository.people.single()
        assertEquals(PersonForm("Rami", Accent.Rose, IdentityShape.Diamond), saved.form())
        assertEquals(Relation.CaredFor, saved.relation)
        assertEquals(closed, navigation.calls)
    }

    @Test
    fun savingAnExistingPersonUpdatesThemAndKeepsTheirRelation() = runTest {
        val (harness, first) = editingSam()
        harness.type("Sami")
        harness.dispatch(PersonEditorIntent.ShapeChosen(IdentityShape.Pill))
        advanceUntilIdle()

        harness.dispatch(PersonEditorIntent.Save)
        advanceUntilIdle()

        val saved = repository.people.first { it.id == first.id }
        assertEquals(PersonForm("Sami", Accent.Blue, IdentityShape.Pill, Relation.Me), saved.form())
        assertEquals(Relation.Me, saved.relation)
        assertEquals(2, repository.people.size)
        assertEquals(closed, navigation.calls)
    }

    /** MVI-02, UI-12: a failed save keeps everything typed, shows its own error and goes nowhere; Save then works. */
    @Test
    fun aFailedSaveKeepsTheInputShowsItsOwnErrorAndASecondSaveWorks() = runTest {
        val (harness, first) = editingSam()
        harness.type("Sami")
        harness.dispatch(PersonEditorIntent.AccentChosen(Accent.Mustard))
        advanceUntilIdle()
        val typed = harness.state.form
        repository.failure = AppError.Storage

        harness.dispatch(PersonEditorIntent.Save)
        advanceUntilIdle()

        assertEquals(ScreenPhase.Content(), harness.state.phase)
        assertEquals(typed, harness.state.form)
        assertEquals(PersonEditorError.SaveFailed, harness.state.error)
        assertEquals(null, harness.state.work)
        assertEquals(emptyList(), navigation.calls)
        assertEquals(first.form(), repository.people.first { it.id == first.id }.form())

        repository.failure = null
        harness.dispatch(PersonEditorIntent.Save)
        advanceUntilIdle()

        assertEquals(typed, repository.people.first { it.id == first.id }.form())
        assertEquals(closed, navigation.calls)
        assertEquals(null, harness.state.error)
    }

    /** UI-16: each repository error of a save has its own state. */
    @Test
    fun everyRepositoryErrorOfASaveHasItsOwnState() = runTest {
        val first = add(sam)
        val expected = mapOf(
            AppError.NotFound to ScreenPhase.Error(PersonEditorFailure.Removed),
            AppError.Invalid to ScreenPhase.Content(),
            AppError.Storage to ScreenPhase.Content(),
            AppError.NotAvailable to ScreenPhase.Content(),
            AppError.Unexpected to ScreenPhase.Content(),
        )
        val errors = mapOf(
            AppError.Invalid to PersonEditorError.SaveFailed,
            AppError.Storage to PersonEditorError.SaveFailed,
            AppError.NotAvailable to PersonEditorError.SaveFailed,
            AppError.Unexpected to PersonEditorError.SaveFailed,
        )
        for ((error, phase) in expected) {
            val failing = object : PersonRepository by repository {
                override suspend fun update(personId: String, details: PersonDetails): Outcome<Unit> =
                    Outcome.Failure(error)
            }
            val harness = harness(first.id, failing)
            advanceUntilIdle()
            harness.type("Sami")
            advanceUntilIdle()

            harness.dispatch(PersonEditorIntent.Save)
            advanceUntilIdle()

            assertEquals(phase, harness.state.phase, "$error")
            assertEquals(errors[error], harness.state.error, "$error")
        }
        assertEquals(emptyList(), navigation.calls)
    }

    @Test
    fun savingWithNoNameWritesNothingAndSaysSo() = runTest {
        val (harness, first) = editingSam()
        harness.type("   ")
        advanceUntilIdle()

        harness.dispatch(PersonEditorIntent.Save)
        advanceUntilIdle()

        assertEquals(PersonEditorError.NameMissing, harness.state.error)
        assertEquals("   ", harness.state.form.name)
        assertEquals(first.form(), repository.people.first { it.id == first.id }.form())
        assertEquals(emptyList(), navigation.calls)
    }

    @Test
    fun savingAPersonDeletedMeanwhileIsTheRemovedError() = runTest {
        val (harness, first) = editingSam()
        harness.type("Sami")
        advanceUntilIdle()
        val failing = object : PersonRepository by repository {
            override suspend fun update(personId: String, details: PersonDetails): Outcome<Unit> =
                Outcome.Failure(AppError.NotFound)
        }
        val other = harness(first.id, failing)
        advanceUntilIdle()
        other.type("Sami")
        advanceUntilIdle()

        other.dispatch(PersonEditorIntent.Save)
        advanceUntilIdle()

        assertEquals(
            PersonEditorState(phase = ScreenPhase.Error(PersonEditorFailure.Removed), personId = first.id),
            other.state,
        )
    }

    @Test
    fun aRepositoryThatThrowsOnSaveKeepsTheInputAndShowsTheSaveError() = runTest {
        val first = add(sam)
        val throwing = object : PersonRepository by repository {
            override suspend fun update(personId: String, details: PersonDetails): Outcome<Unit> = error("write")
        }
        val harness = harness(first.id, throwing)
        advanceUntilIdle()
        harness.type("Sami")
        advanceUntilIdle()

        harness.dispatch(PersonEditorIntent.Save)
        advanceUntilIdle()

        assertEquals(PersonForm("Sami", first.accent, first.shape, first.relation), harness.state.form)
        assertEquals(PersonEditorError.SaveFailed, harness.state.error)
        assertEquals(null, harness.state.work)
        assertEquals(1, harness.failures.size)
    }

    /** MVI-12: two taps of Save in one event write once. */
    @Test
    fun saveTwiceInOneEventWritesOnce() = runTest {
        val counting = CountingWrites(repository)
        val harness = harness(personId = null, counting)
        advanceUntilIdle()
        harness.type("Rami")
        advanceUntilIdle()

        harness.dispatch(PersonEditorIntent.Save)
        harness.dispatch(PersonEditorIntent.Save)
        advanceUntilIdle()

        assertEquals(1, counting.creates)
        assertEquals(closed, navigation.calls)
    }

    @Test
    fun saveWhileLoadingDoesNothing() = runTest {
        val first = add(sam)
        val harness = harness(first.id)

        harness.dispatch(PersonEditorIntent.Save)
        advanceUntilIdle()

        assertEquals(emptyList(), navigation.calls)
        assertEquals(first.form(), repository.people.single().form())
    }

    // Delete

    @Test
    fun deleteAsksFirstAndNothingIsDeletedUntilItIsConfirmed() = runTest {
        val (harness, first) = editingSam()

        harness.dispatch(PersonEditorIntent.AskDelete)
        advanceUntilIdle()

        assertEquals(PersonEditorConfirm.DeletePerson, harness.state.confirm)
        assertEquals(2, repository.people.size)
        assertEquals(emptyList(), navigation.calls)

        harness.dispatch(PersonEditorIntent.DismissConfirm)
        advanceUntilIdle()

        assertEquals(null, harness.state.confirm)
        assertEquals(first.form(), harness.state.loaded)
        assertEquals(2, repository.people.size)
    }

    /** UI-11: the confirmation is required; a delete with no question asked does nothing. */
    @Test
    fun confirmDeleteWithoutTheQuestionDoesNothing() = runTest {
        val (harness, _) = editingSam()

        harness.dispatch(PersonEditorIntent.ConfirmDelete)
        advanceUntilIdle()

        assertEquals(2, repository.people.size)
        assertEquals(emptyList(), navigation.calls)
        assertEquals(null, harness.state.work)
    }

    @Test
    fun aConfirmedDeleteRemovesThePersonAndGoesBackWithoutShowingTheRemovedError() = runTest {
        val (harness, first) = editingSam()
        harness.dispatch(PersonEditorIntent.AskDelete)
        advanceUntilIdle()

        harness.dispatch(PersonEditorIntent.ConfirmDelete)
        advanceUntilIdle()

        assertEquals(listOf("Noor"), repository.people.map { it.name })
        assertEquals(closed, navigation.calls)
        assertEquals(ScreenPhase.Content(), harness.state.phase, "no flash of the removed error")
        assertEquals(first.id, harness.state.personId)
    }

    @Test
    fun theLastPersonCannotBeDeletedAndSaysWhy() = runTest {
        val only = add(sam)
        val harness = harness(only.id)
        advanceUntilIdle()

        harness.dispatch(PersonEditorIntent.AskDelete)
        advanceUntilIdle()

        assertEquals(null, harness.state.confirm)
        assertEquals(PersonEditorError.LastPerson, harness.state.error)
        assertEquals(false, harness.state.canDelete)
        assertEquals(1, repository.people.size)
    }

    /** The Processor's own check: it never asks the repository to delete the last person (07-b9). */
    @Test
    fun aConfirmedDeleteOfWhatBecameTheLastPersonIsRefusedWithoutAskingTheRepository() = runTest {
        val first = add(sam)
        val other = add(noor)
        val counting = CountingWrites(repository)
        val harness = harness(first.id, counting)
        advanceUntilIdle()
        harness.dispatch(PersonEditorIntent.AskDelete)
        advanceUntilIdle()
        repository.delete(other.id)
        advanceUntilIdle()

        harness.dispatch(PersonEditorIntent.ConfirmDelete)
        advanceUntilIdle()

        assertEquals(0, counting.deletes, "the repository was never asked to delete")
        assertEquals(listOf(first.id), repository.people.map { it.id })
        assertEquals(PersonEditorError.LastPerson, harness.state.error)
        assertEquals(emptyList(), navigation.calls)
    }

    /** MVI-02, UI-11: a failed delete keeps the form and the person, closes the question and says so. */
    @Test
    fun aFailedDeleteKeepsTheFormAndThePersonAndShowsItsOwnError() = runTest {
        val (harness, first) = editingSam()
        harness.type("Sami")
        harness.dispatch(PersonEditorIntent.AskDelete)
        advanceUntilIdle()
        repository.failure = AppError.Storage

        harness.dispatch(PersonEditorIntent.ConfirmDelete)
        advanceUntilIdle()

        assertEquals(ScreenPhase.Content(), harness.state.phase)
        assertEquals(PersonEditorError.DeleteFailed, harness.state.error)
        assertEquals(null, harness.state.confirm)
        assertEquals(null, harness.state.work)
        assertEquals("Sami", harness.state.form.name)
        assertEquals(2, repository.people.size)
        assertEquals(first.id, repository.people.first().id)
        assertEquals(emptyList(), navigation.calls)
    }

    @Test
    fun everyRepositoryErrorOfADeleteHasItsOwnOutcome() = runTest {
        val first = add(sam)
        add(noor)
        val expected = mapOf(
            AppError.NotFound to null,
            AppError.Invalid to PersonEditorError.LastPerson,
            AppError.Storage to PersonEditorError.DeleteFailed,
            AppError.NotAvailable to PersonEditorError.DeleteFailed,
            AppError.Unexpected to PersonEditorError.DeleteFailed,
        )
        for ((error, shown) in expected) {
            navigationReset()
            val failing = object : PersonRepository by repository {
                override suspend fun delete(personId: String): Outcome<Unit> = Outcome.Failure(error)
            }
            val harness = harness(first.id, failing)
            advanceUntilIdle()
            harness.dispatch(PersonEditorIntent.AskDelete)
            advanceUntilIdle()

            harness.dispatch(PersonEditorIntent.ConfirmDelete)
            advanceUntilIdle()

            assertEquals(shown, harness.state.error, "$error")
            // Already gone is done: the editor closes; every other error stays.
            assertEquals(if (error == AppError.NotFound) closed else emptyList(), navigation.calls, "$error")
        }
    }

    @Test
    fun aRepositoryThatThrowsOnDeleteShowsTheDeleteError() = runTest {
        val first = add(sam)
        add(noor)
        val throwing = object : PersonRepository by repository {
            override suspend fun delete(personId: String): Outcome<Unit> = error("write")
        }
        val harness = harness(first.id, throwing)
        advanceUntilIdle()
        harness.dispatch(PersonEditorIntent.AskDelete)
        advanceUntilIdle()

        harness.dispatch(PersonEditorIntent.ConfirmDelete)
        advanceUntilIdle()

        assertEquals(PersonEditorError.DeleteFailed, harness.state.error)
        assertEquals(null, harness.state.work)
        assertEquals(null, harness.state.confirm)
    }

    @Test
    fun aNewPersonHasNothingToDelete() = runTest {
        val harness = harness(personId = null)
        advanceUntilIdle()

        harness.dispatch(PersonEditorIntent.AskDelete)
        advanceUntilIdle()

        assertEquals(null, harness.state.confirm)
        assertEquals(null, harness.state.error)
    }

    // Leaving

    @Test
    fun backWithNothingChangedGoesBack() = runTest {
        val (harness, _) = editingSam()

        harness.dispatch(PersonEditorIntent.Back())
        advanceUntilIdle()

        assertEquals(closed, navigation.calls)
        assertEquals(null, harness.state.confirm)
    }

    /** MVI-11: typed changes are not dropped without asking. */
    @Test
    fun backWithTypedChangesAsksFirstAndKeepEditingKeepsThem() = runTest {
        val (harness, _) = editingSam()
        harness.type("Sami")
        advanceUntilIdle()

        harness.dispatch(PersonEditorIntent.Back())
        advanceUntilIdle()

        assertEquals(PersonEditorConfirm.DiscardChanges, harness.state.confirm)
        assertEquals(emptyList(), navigation.calls)

        harness.dispatch(PersonEditorIntent.DismissConfirm)
        advanceUntilIdle()

        assertEquals(null, harness.state.confirm)
        assertEquals("Sami", harness.state.form.name)
        assertEquals(emptyList(), navigation.calls)
    }

    @Test
    fun discardingGoesBackWithoutSaving() = runTest {
        val (harness, first) = editingSam()
        harness.type("Sami")
        advanceUntilIdle()
        harness.dispatch(PersonEditorIntent.Back())
        advanceUntilIdle()

        harness.dispatch(PersonEditorIntent.ConfirmDiscard)
        advanceUntilIdle()

        assertEquals(closed, navigation.calls)
        assertEquals(first.form(), repository.people.first { it.id == first.id }.form())
    }

    /** An untouched new person's form closes at once; it has left then, so a second form is used for typing (S1043). */
    @Test
    fun aNewPersonWithTypedTextAsksBeforeClosing() = runTest {
        val untouched = harness(personId = null)
        advanceUntilIdle()
        untouched.dispatch(PersonEditorIntent.Back())
        advanceUntilIdle()
        assertEquals(closed, navigation.calls, "an untouched form closes at once")
        navigation.clear()

        val harness = harness(personId = null)
        advanceUntilIdle()
        harness.type("Rami")
        advanceUntilIdle()
        harness.dispatch(PersonEditorIntent.Back())
        advanceUntilIdle()

        assertEquals(PersonEditorConfirm.DiscardChanges, harness.state.confirm)
        assertEquals(emptyList(), navigation.calls)
    }

    /** UI-12: typing the field still holds counts as a change, so Close inside the pause asks first. */
    @Test
    fun backWithTypingStillInTheFieldAsksFirst() = runTest {
        val (harness, _) = editingSam()

        harness.dispatch(PersonEditorIntent.Back(pendingInput = true))
        advanceUntilIdle()

        assertEquals(PersonEditorConfirm.DiscardChanges, harness.state.confirm)
        assertEquals(emptyList(), navigation.calls)
    }

    @Test
    fun backWhileAWriteRunsIsIgnoredAndTheWriteStillEnds() = runTest {
        val (harness, first) = editingSam()
        harness.type("Sami")
        advanceUntilIdle()

        harness.dispatch(PersonEditorIntent.Save)
        harness.dispatch(PersonEditorIntent.Back(pendingInput = true))
        advanceUntilIdle()

        assertEquals(null, harness.state.confirm)
        assertEquals("Sami", repository.people.first { it.id == first.id }.name)
        assertEquals(closed, navigation.calls, "only the save's own back")
    }

    @Test
    fun dismissingTheErrorClearsIt() = runTest {
        val (harness, _) = editingSam()
        repository.failure = AppError.Storage
        harness.type("Sami")
        advanceUntilIdle()
        harness.dispatch(PersonEditorIntent.Save)
        advanceUntilIdle()
        assertEquals(PersonEditorError.SaveFailed, harness.state.error)

        harness.dispatch(PersonEditorIntent.DismissError)
        advanceUntilIdle()

        assertEquals(null, harness.state.error)
        assertEquals("Sami", harness.state.form.name)
    }

    /** "Who is this?" (owner, 2026-12-13): the choice is saved with the person and is a change. */
    @Test
    fun theChoiceOfWhoIsSavedWithAnExistingPerson() = runTest {
        val (harness, first) = editingSam()

        harness.dispatch(PersonEditorIntent.RelationChosen(Relation.CaredFor))
        advanceUntilIdle()
        assertEquals(true, harness.state.isChanged)
        harness.dispatch(PersonEditorIntent.Save)
        advanceUntilIdle()

        assertEquals(Relation.CaredFor, repository.people.first { it.id == first.id }.relation)
    }

    @Test
    fun aNewPersonChosenAsMeIsSavedAsMe() = runTest {
        val harness = harness(personId = null)
        advanceUntilIdle()
        harness.type("Rami")
        harness.dispatch(PersonEditorIntent.RelationChosen(Relation.Me))
        advanceUntilIdle()

        harness.dispatch(PersonEditorIntent.Save)
        advanceUntilIdle()

        assertEquals(Relation.Me, repository.people.single().relation)
    }

    @Test
    fun backWithNothingShownJustGoesBack() = runTest {
        val first = add(sam)
        repository.failure = AppError.Storage
        val harness = harness(first.id)
        advanceUntilIdle()

        harness.dispatch(PersonEditorIntent.Back())
        advanceUntilIdle()

        assertEquals(closed, navigation.calls)
    }

    @Test
    fun tapsOfBackInTheSameEventGoBackOnce() = runTest {
        val (harness, _) = editingSam()

        harness.dispatch(PersonEditorIntent.Back())
        harness.dispatch(PersonEditorIntent.Back())
        advanceUntilIdle()

        assertEquals(closed, navigation.calls)
    }

    /** A new load ends the earlier subscription, so one change is not reduced twice (MVI-12). */
    @Test
    fun loadingAgainEndsTheEarlierSubscription() = runTest {
        val counting = CountingWrites(repository)
        val first = add(sam)
        val harness = harness(first.id, counting)
        advanceUntilIdle()

        harness.dispatch(PersonEditorIntent.Load)
        advanceUntilIdle()
        add(noor)
        advanceUntilIdle()

        assertEquals(2, counting.subscriptions)
        assertEquals(1, counting.active)
        assertEquals(2, harness.state.peopleCount)
        assertTrue(harness.failures.isEmpty())
    }

    private fun navigationReset() {
        // Each round of a loop over errors starts with no recorded call.
        navigation.clear()
    }

    /** Counts the creations and the subscriptions to the people's stream and how many are still collecting. */
    private class CountingWrites(private val people: PersonRepository) : PersonRepository by people {
        var creates = 0
        var deletes = 0
        var subscriptions = 0
        var active = 0

        override suspend fun create(details: PersonDetails): Outcome<Person> {
            creates++
            return people.create(details)
        }

        override suspend fun delete(personId: String): Outcome<Unit> {
            deletes++
            return people.delete(personId)
        }

        override fun observeVisible(): Flow<Outcome<List<Person>>> = flow {
            subscriptions++
            active++
            try {
                emitAll(people.observeVisible())
            } finally {
                active--
            }
        }
    }
}
