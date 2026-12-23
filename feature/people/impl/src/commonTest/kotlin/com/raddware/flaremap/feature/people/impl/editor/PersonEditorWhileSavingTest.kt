package com.raddware.flaremap.feature.people.impl.editor

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.people.Person
import com.raddware.flaremap.core.data.people.PersonDetails
import com.raddware.flaremap.core.data.people.PersonRepository
import com.raddware.flaremap.core.data.people.Relation
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import com.raddware.flaremap.core.mvi.StoreLogic
import com.raddware.flaremap.core.testing.FakePersonRepository
import com.raddware.flaremap.core.testing.StoreHarness
import com.raddware.flaremap.feature.people.api.PersonEditorRoute
import com.raddware.flaremap.feature.people.impl.FakePeopleNavigation
import com.raddware.flaremap.feature.people.impl.FakePeopleNavigation.Call
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** The form while its write runs, on a real Store: it takes no change, and a failed write gives it back (S1250). */
class PersonEditorWhileSavingTest {
    private val repository = FakePersonRepository()
    private val navigation = FakePeopleNavigation()

    /** The editor of [personId], whose update waits for [gate], as the database's takes a moment, then may fail. */
    private fun TestScope.harness(personId: String, gate: CompletableDeferred<Unit>, failure: AppError? = null) =
        StoreHarness(
            this,
            PersonEditorState(personId = personId),
            StoreLogic(
                PersonEditorProcessor(PersonEditorRoute(personId), held(gate, failure), navigation),
                PersonEditorReducer,
                ::personEditorPolicy,
            ),
            startIntents = listOf<PersonEditorIntent>(PersonEditorIntent.Load),
        )

    private fun held(gate: CompletableDeferred<Unit>, failure: AppError?) = object : PersonRepository by repository {
        override suspend fun update(personId: String, details: PersonDetails): Outcome<Unit> {
            gate.await()
            return failure?.let { Outcome.Failure(it) } ?: repository.update(personId, details)
        }
    }

    private suspend fun addSam(): Person {
        val created = repository.create(PersonDetails("Sam", Accent.Blue, IdentityShape.Arch, Relation.Me))
        return assertIs<Outcome.Success<Person>>(created).value
    }

    private fun Person.form() = PersonForm(name, accent, shape, relation)

    @Test
    fun aChangeRightAfterSaveIsRefusedSoTheFormShowsWhatIsStored() = runTest {
        val first = addSam()
        val gate = CompletableDeferred<Unit>()
        val harness = harness(first.id, gate)
        advanceUntilIdle()

        harness.dispatch(PersonEditorIntent.Save)
        harness.dispatch(PersonEditorIntent.AccentChosen(Accent.Rose))
        harness.dispatch(PersonEditorIntent.ShapeChosen(IdentityShape.Pill))
        harness.dispatch(PersonEditorIntent.RelationChosen(Relation.CaredFor))
        harness.dispatch(PersonEditorIntent.NameChanged("Sami"))
        advanceUntilIdle()
        assertEquals(PersonEditorWork.Saving, harness.state.work)
        gate.complete(Unit)
        advanceUntilIdle()

        assertEquals(first.form(), repository.people.first { it.id == first.id }.form())
        assertEquals(first.form(), harness.state.form)
        assertEquals(listOf(Call.CloseEditor), navigation.calls)
    }

    @Test
    fun aFailedSaveMakesTheFormEditableAgain() = runTest {
        val first = addSam()
        val gate = CompletableDeferred<Unit>()
        val harness = harness(first.id, gate, failure = AppError.Storage)
        advanceUntilIdle()
        harness.dispatch(PersonEditorIntent.NameChanged("Sami"))
        advanceUntilIdle()

        harness.dispatch(PersonEditorIntent.Save)
        advanceUntilIdle()
        gate.complete(Unit)
        advanceUntilIdle()
        harness.dispatch(PersonEditorIntent.AccentChosen(Accent.Rose))
        advanceUntilIdle()

        assertEquals(PersonEditorError.SaveFailed, harness.state.error)
        assertEquals(first.form().copy(name = "Sami", accent = Accent.Rose), harness.state.form)
    }
}
