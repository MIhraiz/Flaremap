package com.raddware.flaremap.feature.people.impl.editor

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.people.Person
import com.raddware.flaremap.core.data.people.PersonDetails
import com.raddware.flaremap.core.data.people.PersonRepository
import com.raddware.flaremap.core.data.people.Relation
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.core.mvi.StoreLogic
import com.raddware.flaremap.core.testing.FakePersonRepository
import com.raddware.flaremap.core.testing.StoreHarness
import com.raddware.flaremap.feature.people.api.PersonEditorRoute
import com.raddware.flaremap.feature.people.impl.FakePeopleNavigation
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

private typealias MeHarness = StoreHarness<PersonEditorState, PersonEditorIntent, PersonEditorPartial, Nothing>

/** At most one "Me" (owner, 2026-12-13): the question, the one transaction and the paths around it. */
class PersonEditorOneMeTest {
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

    private fun MeHarness.type(name: String) = dispatch(PersonEditorIntent.NameChanged(name))

    /** [sam] is Me; Noor is being added or edited and chooses Me. */
    private suspend fun TestScope.choosingMeForNoor(): Pair<MeHarness, Person> {
        add(sam)
        val noorPerson = add(noor)
        val harness = harness(noorPerson.id)
        advanceUntilIdle()
        harness.dispatch(PersonEditorIntent.RelationChosen(Relation.Me))
        advanceUntilIdle()
        return harness to noorPerson
    }

    @Test
    fun theEditorKnowsWhoTheOtherMeIsAndNeverCountsItself() = runTest {
        val (harness, _) = choosingMeForNoor()
        assertEquals("Sam", harness.state.otherMe)

        val own = harness(repository.people.first().id)
        advanceUntilIdle()
        assertEquals(null, own.state.otherMe)
    }

    @Test
    fun savingAsMeWhileAnotherIsMeAsksFirstAndWritesNothing() = runTest {
        val (harness, noorPerson) = choosingMeForNoor()

        harness.dispatch(PersonEditorIntent.Save)
        advanceUntilIdle()

        assertEquals(PersonEditorConfirm.ReplaceMe("Sam"), harness.state.confirm)
        assertEquals(null, harness.state.work)
        assertEquals(listOf(Relation.Me, Relation.CaredFor), repository.people.map { it.relation })
        assertEquals(emptyList(), navigation.calls)
        assertEquals(Relation.Me, harness.state.form.relation)
        assertEquals(noorPerson.id, harness.state.personId)
    }

    @Test
    fun aNewPersonChosenAsMeAsksTooAndStartsOnSomeoneICareFor() = runTest {
        add(sam)
        val harness = harness(personId = null)
        advanceUntilIdle()
        assertEquals(Relation.CaredFor, harness.state.form.relation)
        harness.type("Rami")
        harness.dispatch(PersonEditorIntent.RelationChosen(Relation.Me))
        advanceUntilIdle()

        harness.dispatch(PersonEditorIntent.Save)
        advanceUntilIdle()

        assertEquals(PersonEditorConfirm.ReplaceMe("Sam"), harness.state.confirm)
        assertEquals(1, repository.people.size)
    }

    @Test
    fun confirmingSavesThePersonAsMeAndMovesTheOldMeInOneCallThenGoesBack() = runTest {
        val (harness, noorPerson) = choosingMeForNoor()
        harness.dispatch(PersonEditorIntent.Save)
        advanceUntilIdle()

        harness.dispatch(PersonEditorIntent.ConfirmReplaceMe)
        advanceUntilIdle()

        assertEquals(
            listOf("Sam" to Relation.CaredFor, "Noor" to Relation.Me),
            repository.people.map { it.name to it.relation },
        )
        assertEquals(noorPerson.id, repository.people.single { it.relation == Relation.Me }.id)
        assertEquals(closed, navigation.calls)
    }

    @Test
    fun aNewPersonConfirmedAsMeIsCreatedAsMeAndTheOldMeMoves() = runTest {
        add(sam)
        val harness = harness(personId = null)
        advanceUntilIdle()
        harness.type("Rami")
        harness.dispatch(PersonEditorIntent.RelationChosen(Relation.Me))
        advanceUntilIdle()
        harness.dispatch(PersonEditorIntent.Save)
        advanceUntilIdle()

        harness.dispatch(PersonEditorIntent.ConfirmReplaceMe)
        advanceUntilIdle()

        assertEquals(
            listOf("Sam" to Relation.CaredFor, "Rami" to Relation.Me),
            repository.people.map { it.name to it.relation },
        )
        assertEquals(closed, navigation.calls)
    }

    @Test
    fun cancellingKeepsTheFormAsTypedAndChangesNothing() = runTest {
        val (harness, _) = choosingMeForNoor()
        harness.type("Noora")
        harness.dispatch(PersonEditorIntent.Save)
        advanceUntilIdle()
        val typed = harness.state.form

        harness.dispatch(PersonEditorIntent.DismissConfirm)
        advanceUntilIdle()

        assertEquals(null, harness.state.confirm)
        assertEquals(typed, harness.state.form)
        assertEquals(ScreenPhase.Content(), harness.state.phase)
        assertEquals(listOf(Relation.Me, Relation.CaredFor), repository.people.map { it.relation })
        assertEquals(emptyList(), navigation.calls)
    }

    @Test
    fun aFailedConfirmedSaveKeepsTheInputAndSaysSoAndAnotherTryWorks() = runTest {
        val (harness, _) = choosingMeForNoor()
        harness.type("Noora")
        harness.dispatch(PersonEditorIntent.Save)
        advanceUntilIdle()
        val typed = harness.state.form
        repository.failure = AppError.Storage

        harness.dispatch(PersonEditorIntent.ConfirmReplaceMe)
        advanceUntilIdle()

        assertEquals(typed, harness.state.form)
        assertEquals(PersonEditorError.SaveFailed, harness.state.error)
        assertEquals(null, harness.state.confirm)
        assertEquals(null, harness.state.work)
        assertEquals(emptyList(), navigation.calls)
        repository.failure = null
        assertEquals(listOf(Relation.Me, Relation.CaredFor), repository.people.map { it.relation })

        harness.dispatch(PersonEditorIntent.Save)
        advanceUntilIdle()
        harness.dispatch(PersonEditorIntent.ConfirmReplaceMe)
        advanceUntilIdle()

        assertEquals(listOf(Relation.CaredFor, Relation.Me), repository.people.map { it.relation })
        assertEquals(closed, navigation.calls)
    }

    @Test
    fun aRepositoryThatThrowsOnTheConfirmedSaveKeepsTheInputAndShowsTheSaveError() = runTest {
        add(sam)
        val noorPerson = add(noor)
        val throwing = object : PersonRepository by repository {
            override suspend fun saveAsMe(personId: String?, details: PersonDetails): Outcome<Unit> = error("write")
        }
        val harness = harness(noorPerson.id, throwing)
        advanceUntilIdle()
        harness.dispatch(PersonEditorIntent.RelationChosen(Relation.Me))
        advanceUntilIdle()
        harness.dispatch(PersonEditorIntent.Save)
        advanceUntilIdle()

        harness.dispatch(PersonEditorIntent.ConfirmReplaceMe)
        advanceUntilIdle()

        assertEquals(Relation.Me, harness.state.form.relation)
        assertEquals(PersonEditorError.SaveFailed, harness.state.error)
        assertEquals(null, harness.state.work)
    }

    @Test
    fun confirmingWithoutTheQuestionDoesNothing() = runTest {
        val (harness, _) = choosingMeForNoor()

        harness.dispatch(PersonEditorIntent.ConfirmReplaceMe)
        advanceUntilIdle()

        assertEquals(listOf(Relation.Me, Relation.CaredFor), repository.people.map { it.relation })
        assertEquals(emptyList(), navigation.calls)
    }

    @Test
    fun theOnlyMeSavesWithoutAnyQuestion() = runTest {
        val first = add(sam)
        add(noor)
        val harness = harness(first.id)
        advanceUntilIdle()
        harness.type("Sami")
        advanceUntilIdle()

        harness.dispatch(PersonEditorIntent.Save)
        advanceUntilIdle()

        assertEquals(null, harness.state.confirm)
        assertEquals("Sami", repository.people.first { it.id == first.id }.name)
        assertEquals(closed, navigation.calls)
    }

    @Test
    fun anotherMeThatAppearsWhileEditingMakesTheNextSaveAsk() = runTest {
        val first = add(noor)
        val harness = harness(first.id)
        advanceUntilIdle()
        harness.dispatch(PersonEditorIntent.RelationChosen(Relation.Me))
        advanceUntilIdle()
        assertEquals(null, harness.state.otherMe)

        add(sam)
        advanceUntilIdle()

        assertEquals("Sam", harness.state.otherMe)
        harness.dispatch(PersonEditorIntent.Save)
        advanceUntilIdle()
        assertEquals(PersonEditorConfirm.ReplaceMe("Sam"), harness.state.confirm)
    }

    /** UI-16: `Invalid` after the name check means another "Me" appeared; the question is asked again, naming them. */
    @Test
    fun aSaveRefusedBecauseAnotherMeAppearedAsksAgainWithWhoItIsNow() = runTest {
        val noorPerson = add(noor)
        val kimAppears = object : PersonRepository by repository {
            override suspend fun update(personId: String, details: PersonDetails): Outcome<Unit> {
                repository.create(sam.copy(name = "Kim"))
                return repository.update(personId, details)
            }
        }
        val harness = harness(noorPerson.id, kimAppears)
        advanceUntilIdle()
        harness.dispatch(PersonEditorIntent.RelationChosen(Relation.Me))
        advanceUntilIdle()
        assertEquals(null, harness.state.otherMe)

        harness.dispatch(PersonEditorIntent.Save)
        advanceUntilIdle()

        assertEquals(PersonEditorConfirm.ReplaceMe("Kim"), harness.state.confirm)
        assertEquals(null, harness.state.work)
        assertEquals(null, harness.state.error)
        assertEquals(emptyList(), navigation.calls)

        harness.dispatch(PersonEditorIntent.ConfirmReplaceMe)
        advanceUntilIdle()

        assertEquals(
            listOf("Noor" to Relation.Me, "Kim" to Relation.CaredFor),
            repository.people.map { it.name to it.relation },
        )
        assertEquals(closed, navigation.calls)
    }

    /** The same for a confirmed save: the "Me" it was asked about changed again, so it asks about the new one. */
    @Test
    fun aConfirmedSaveRefusedAfterAnotherChangeAsksAgain() = runTest {
        val samPerson = add(sam)
        val noorPerson = add(noor)
        val renamedMeanwhile = object : PersonRepository by repository {
            override suspend fun saveAsMe(personId: String?, details: PersonDetails): Outcome<Unit> {
                repository.update(samPerson.id, sam.copy(name = "Samir"))
                return Outcome.Failure(AppError.Invalid)
            }
        }
        val refused = harness(noorPerson.id, renamedMeanwhile)
        advanceUntilIdle()
        refused.dispatch(PersonEditorIntent.RelationChosen(Relation.Me))
        advanceUntilIdle()
        refused.dispatch(PersonEditorIntent.Save)
        advanceUntilIdle()
        assertEquals(PersonEditorConfirm.ReplaceMe("Sam"), refused.state.confirm)

        refused.dispatch(PersonEditorIntent.ConfirmReplaceMe)
        advanceUntilIdle()

        assertEquals(PersonEditorConfirm.ReplaceMe("Samir"), refused.state.confirm)
        assertEquals(null, refused.state.work)
        assertEquals(emptyList(), navigation.calls)
    }

    /** The open question keeps the name it was asked with when the other "Me" changes meanwhile. */
    @Test
    fun theOpenQuestionKeepsTheNameItWasAskedWith() = runTest {
        val (harness, _) = choosingMeForNoor()
        harness.dispatch(PersonEditorIntent.Save)
        advanceUntilIdle()

        repository.update(repository.people.first().id, sam.copy(name = "Samir"))
        advanceUntilIdle()

        assertEquals("Samir", harness.state.otherMe)
        assertEquals(PersonEditorConfirm.ReplaceMe("Sam"), harness.state.confirm)
    }

    /** "Me" is never hidden (owner, 2026-12-14): saving a hidden person as "Me" says to unhide them, asking nothing. */
    @Test
    fun aHiddenPersonSavedAsMeIsRefusedWithItsOwnMessageBeforeAnyQuestion() = runTest {
        add(sam)
        val noorPerson = add(noor)
        repository.setHidden(noorPerson.id, true)
        val harness = harness(noorPerson.id)
        advanceUntilIdle()
        harness.dispatch(PersonEditorIntent.RelationChosen(Relation.Me))
        advanceUntilIdle()

        harness.dispatch(PersonEditorIntent.Save)
        advanceUntilIdle()

        assertEquals(PersonEditorError.HiddenMe, harness.state.error)
        assertEquals(null, harness.state.confirm)
        assertEquals(Relation.Me, harness.state.form.relation)
        assertEquals(listOf(Relation.Me, Relation.CaredFor), repository.people.map { it.relation })
        assertEquals(emptyList(), navigation.calls)
    }

    /** Hidden after the form last heard: the repository refuses, and the editor reads why. */
    @Test
    fun aPersonHiddenMeanwhileIsRefusedWithTheHiddenMessage() = runTest {
        val noorPerson = add(noor)
        val hiddenMeanwhile = object : PersonRepository by repository {
            override suspend fun update(personId: String, details: PersonDetails): Outcome<Unit> {
                repository.setHidden(personId, true)
                return repository.update(personId, details)
            }
        }
        val harness = harness(noorPerson.id, hiddenMeanwhile)
        advanceUntilIdle()
        harness.dispatch(PersonEditorIntent.RelationChosen(Relation.Me))
        advanceUntilIdle()

        harness.dispatch(PersonEditorIntent.Save)
        advanceUntilIdle()

        assertEquals(PersonEditorError.HiddenMe, harness.state.error)
        assertEquals(null, harness.state.work)
        assertEquals(Relation.CaredFor, repository.people.single().relation)
        assertEquals(emptyList(), navigation.calls)
    }

    /** The question was asked, then the person was hidden: confirming says to unhide them and writes nothing. */
    @Test
    fun confirmingForAPersonHiddenSinceTheQuestionIsRefused() = runTest {
        val (harness, noorPerson) = choosingMeForNoor()
        harness.dispatch(PersonEditorIntent.Save)
        advanceUntilIdle()
        repository.setHidden(noorPerson.id, true)
        advanceUntilIdle()

        harness.dispatch(PersonEditorIntent.ConfirmReplaceMe)
        advanceUntilIdle()

        assertEquals(PersonEditorError.HiddenMe, harness.state.error)
        assertEquals(listOf(Relation.Me, Relation.CaredFor), repository.people.map { it.relation })
        assertEquals(emptyList(), navigation.calls)
    }
}
