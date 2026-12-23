package com.raddware.flaremap.feature.people.impl.editor

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.people.Person
import com.raddware.flaremap.core.data.people.PersonDetails
import com.raddware.flaremap.core.data.people.Relation
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.core.mvi.StoreLogic
import com.raddware.flaremap.core.testing.FakePersonRepository
import com.raddware.flaremap.core.testing.StoreHarness
import com.raddware.flaremap.feature.people.api.PersonEditorRoute
import com.raddware.flaremap.feature.people.impl.FakePeopleNavigation
import com.raddware.flaremap.feature.people.impl.FakePeopleNavigation.Call
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

private typealias LeaveHarness = StoreHarness<PersonEditorState, PersonEditorIntent, PersonEditorPartial, Nothing>

/**
 * Saved, deleted or discarded, the editor has left in all but its place: while another screen covers it, as the
 * check-in pane can, it waits to leave with nothing running, nothing to save again and no typing taken, and a Back
 * leaves (ADR 0004, addendum of 2026-12-22; S1043).
 */
class PersonEditorLeaveTest {
    private val repository = FakePersonRepository()
    private val navigation = FakePeopleNavigation()

    private fun TestScope.harness(personId: String?) = StoreHarness(
        this,
        PersonEditorState(personId = personId),
        StoreLogic(
            PersonEditorProcessor(PersonEditorRoute(personId, OPENING), repository, navigation),
            PersonEditorReducer,
            ::personEditorPolicy,
        ),
        startIntents = listOf<PersonEditorIntent>(PersonEditorIntent.Load),
    )

    private suspend fun add(name: String, relation: Relation): Person {
        val created = repository.create(PersonDetails(name, Accent.Blue, IdentityShape.Arch, relation))
        assertIs<Outcome.Success<Person>>(created)
        return created.value
    }

    /** After it asked to leave: nothing runs, a second Save writes nothing, typing is not taken, and Back leaves. */
    private fun TestScope.assertLeft(harness: LeaveHarness) {
        val form = harness.state.form
        val closes = navigation.calls.count { it == Call.CloseEditor }
        assertEquals(null, harness.state.work)
        assertEquals(PersonEditorBack.Leave, harness.state.backAction(pendingInput = true))

        harness.dispatch(PersonEditorIntent.NameChanged("Changed"))
        harness.dispatch(PersonEditorIntent.Save)
        advanceUntilIdle()
        assertEquals(form, harness.state.form)
        assertEquals(null, harness.state.work)

        harness.dispatch(PersonEditorIntent.Back(pendingInput = true))
        advanceUntilIdle()
        assertEquals(closes + 1, navigation.calls.count { it == Call.CloseEditor })
        assertEquals(null, harness.state.confirm)
    }

    @Test
    fun aSavedNewPersonHasLeftAndIsNotSavedAgain() = runTest {
        add("Sam", Relation.Me)
        val harness = harness(personId = null)
        advanceUntilIdle()
        harness.dispatch(PersonEditorIntent.NameChanged("Rami"))
        advanceUntilIdle()

        harness.dispatch(PersonEditorIntent.Save)
        advanceUntilIdle()

        assertEquals(listOf(Call.CloseEditor), navigation.calls)
        assertLeft(harness)
        assertEquals(listOf("Sam", "Rami"), repository.people.map { it.name })
        assertEquals(listOf(OPENING), navigation.closedEditors.distinct())
    }

    @Test
    fun aDeletedPersonsEditorHasLeft() = runTest {
        val sam = add("Sam", Relation.Me)
        add("Noor", Relation.CaredFor)
        val harness = harness(sam.id)
        advanceUntilIdle()
        harness.dispatch(PersonEditorIntent.AskDelete)
        advanceUntilIdle()

        harness.dispatch(PersonEditorIntent.ConfirmDelete)
        advanceUntilIdle()

        assertEquals(listOf(Call.CloseEditor), navigation.calls)
        assertLeft(harness)
        assertEquals(ScreenPhase.Content(), harness.state.phase, "the person's own removal does not show the error")
        assertEquals(listOf(OPENING), navigation.closedEditors.distinct())
    }

    @Test
    fun aDiscardedEditorHasLeft() = runTest {
        val sam = add("Sam", Relation.Me)
        val harness = harness(sam.id)
        advanceUntilIdle()
        harness.dispatch(PersonEditorIntent.NameChanged("Sami"))
        advanceUntilIdle()
        harness.dispatch(PersonEditorIntent.Back())
        advanceUntilIdle()

        harness.dispatch(PersonEditorIntent.ConfirmDiscard)
        advanceUntilIdle()

        assertEquals(listOf(Call.CloseEditor), navigation.calls)
        assertLeft(harness)
    }

    /** A failed save has not left: it keeps its form, and Save tries again. */
    @Test
    fun aFailedSaveHasNotLeft() = runTest {
        add("Sam", Relation.Me)
        val harness = harness(personId = null)
        advanceUntilIdle()
        harness.dispatch(PersonEditorIntent.NameChanged("Rami"))
        advanceUntilIdle()
        repository.failure = AppError.Storage

        harness.dispatch(PersonEditorIntent.Save)
        advanceUntilIdle()

        assertEquals(emptyList(), navigation.calls)
        assertEquals(PersonEditorBack.Ask, harness.state.backAction(pendingInput = false))
    }
}

/** The number of the editor under test, not the first, so naming another number is seen. */
private const val OPENING = 5
