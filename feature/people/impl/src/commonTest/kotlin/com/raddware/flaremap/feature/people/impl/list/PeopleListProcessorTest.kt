package com.raddware.flaremap.feature.people.impl.list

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

/** The list's Processor, Reducer and policy on a real Store (StoreHarness), with the fake repository and navigation. */
class PeopleListProcessorTest {
    private val repository = FakePersonRepository()
    private val navigation = FakePeopleNavigation()
    private val sam = PersonDetails("Sam", Accent.Blue, IdentityShape.Square, Relation.Me)
    private val noor = PersonDetails("Noor", Accent.Olive, IdentityShape.Arch, Relation.CaredFor)

    private fun TestScope.harness(people: PersonRepository = repository) = StoreHarness(
        this,
        PeopleListState(),
        StoreLogic(PeopleListProcessor(people, navigation), PeopleListReducer, ::peopleListPolicy),
        startIntents = listOf<PeopleListIntent>(PeopleListIntent.Load),
    )

    private suspend fun add(details: PersonDetails): Person {
        val created = repository.create(details)
        assertIs<Outcome.Success<Person>>(created)
        return created.value
    }

    private fun Person.row() = PersonRow(id, name, accent, shape)

    @Test
    fun onePersonIsContentWithTheirRow() = runTest {
        val first = add(sam)
        val harness = harness()
        advanceUntilIdle()

        assertEquals(PeopleListState(ScreenPhase.Content(), listOf(first.row())), harness.state)
    }

    @Test
    fun severalPeopleAreShownInTheRepositorysOrder() = runTest {
        val first = add(sam)
        val second = add(noor)
        val harness = harness()
        advanceUntilIdle()

        assertEquals(PeopleListState(ScreenPhase.Content(), listOf(first.row(), second.row())), harness.state)
    }

    @Test
    fun theListIsLoadingUntilThePeopleArrive() = runTest {
        add(sam)
        val harness = harness()

        assertEquals(PeopleListState(), harness.state)
    }

    @Test
    fun aPersonAddedChangedOrDeletedElsewhereShowsWithoutAReload() = runTest {
        val first = add(sam)
        val harness = harness()
        advanceUntilIdle()

        val second = add(noor)
        advanceUntilIdle()
        assertEquals(listOf(first.row(), second.row()), harness.state.people)

        repository.update(first.id, sam.copy(name = "Sami"))
        advanceUntilIdle()
        assertEquals(listOf(first.row().copy(name = "Sami"), second.row()), harness.state.people)

        repository.delete(second.id)
        advanceUntilIdle()
        assertEquals(PeopleListState(ScreenPhase.Content(), listOf(first.row().copy(name = "Sami"))), harness.state)
    }

    @Test
    fun nobodyIsEmpty() = runTest {
        val harness = harness()
        advanceUntilIdle()

        assertEquals(PeopleListState(ScreenPhase.Empty), harness.state)
    }

    @Test
    fun aFailedLoadIsAnErrorAndRetryLoadsAgain() = runTest {
        val first = add(sam)
        repository.failure = AppError.Storage
        val harness = harness()
        advanceUntilIdle()
        assertEquals(PeopleListState(ScreenPhase.Error(PeopleListFailure.DidNotLoad)), harness.state)

        repository.failure = null
        harness.dispatch(PeopleListIntent.Retry)
        advanceUntilIdle()

        assertEquals(PeopleListState(ScreenPhase.Content(), listOf(first.row())), harness.state)
    }

    /** Every repository error is the list's own "did not load", never the generic message (UI-16). */
    @Test
    fun everyRepositoryErrorIsTheListsOwnDidNotLoad() = runTest {
        val errors = listOf(
            AppError.NotFound,
            AppError.Invalid,
            AppError.Storage,
            AppError.NotAvailable,
            AppError.Unexpected,
        )
        for (error in errors) {
            repository.failure = error
            val harness = harness()
            advanceUntilIdle()

            assertEquals(PeopleListState(ScreenPhase.Error(PeopleListFailure.DidNotLoad)), harness.state, "$error")
        }
    }

    /** MVI-02: a failure while people are shown keeps them and is the refresh notice. */
    @Test
    fun aFailedRetryWithPeopleShownKeepsThemAndIsTheRefreshNotice() = runTest {
        val first = add(sam)
        val harness = harness()
        advanceUntilIdle()

        repository.failure = AppError.Storage
        harness.dispatch(PeopleListIntent.Retry)
        advanceUntilIdle()

        assertEquals(
            PeopleListState(ScreenPhase.Content(), listOf(first.row()), PeopleListNotice.RefreshFailed),
            harness.state,
        )
    }

    @Test
    fun retryClearsTheNoticeAndLoadsAgain() = runTest {
        val first = add(sam)
        val harness = harness()
        advanceUntilIdle()
        repository.failure = AppError.Storage
        harness.dispatch(PeopleListIntent.Retry)
        advanceUntilIdle()

        repository.failure = null
        harness.dispatch(PeopleListIntent.Retry)
        advanceUntilIdle()

        assertEquals(PeopleListState(ScreenPhase.Content(), listOf(first.row())), harness.state)
    }

    @Test
    fun dismissingTheNoticeClearsIt() = runTest {
        val first = add(sam)
        val harness = harness()
        advanceUntilIdle()
        repository.failure = AppError.Storage
        harness.dispatch(PeopleListIntent.Retry)
        advanceUntilIdle()

        harness.dispatch(PeopleListIntent.DismissNotice)
        advanceUntilIdle()

        assertEquals(PeopleListState(ScreenPhase.Content(), listOf(first.row())), harness.state)
    }

    /** A new load ends the earlier subscription, so one change is not reduced twice (MVI-12). */
    @Test
    fun retryEndsTheEarlierSubscription() = runTest {
        val counting = CountingPeople(repository)
        val first = add(sam)
        val harness = harness(counting)
        advanceUntilIdle()

        harness.dispatch(PeopleListIntent.Retry)
        advanceUntilIdle()
        val second = add(noor)
        advanceUntilIdle()

        assertEquals(2, counting.subscriptions)
        assertEquals(1, counting.active)
        assertEquals(listOf(first.row(), second.row()), harness.state.people)
    }

    @Test
    fun aRepositoryThatThrowsIsAFailureAndTheStoreGoesOn() = runTest {
        val throwing = object : PersonRepository by repository {
            override fun observeVisible(): Flow<Outcome<List<Person>>> = flow { error("repository") }
        }
        val harness = harness(throwing)
        advanceUntilIdle()

        assertEquals(PeopleListState(ScreenPhase.Error(ScreenError.Unexpected)), harness.state)
        assertEquals(1, harness.failures.size)

        harness.dispatch(PeopleListIntent.AddPerson)
        advanceUntilIdle()
        assertEquals(listOf<FakePeopleNavigation.Call>(FakePeopleNavigation.Call.AddPerson), navigation.calls)
    }

    @Test
    fun aRowOpensThatPersonsEditor() = runTest {
        val first = add(sam)
        val harness = harness()
        advanceUntilIdle()

        harness.dispatch(PeopleListIntent.OpenPerson(first.id))
        advanceUntilIdle()

        assertEquals(listOf(FakePeopleNavigation.Call.OpenPerson(first.id)), navigation.calls)
    }

    @Test
    fun addPersonOpensTheEditorForANewPerson() = runTest {
        val harness = harness()
        advanceUntilIdle()

        harness.dispatch(PeopleListIntent.AddPerson)
        advanceUntilIdle()

        assertEquals(listOf<FakePeopleNavigation.Call>(FakePeopleNavigation.Call.AddPerson), navigation.calls)
    }

    @Test
    fun backGoesBack() = runTest {
        val harness = harness()
        advanceUntilIdle()

        harness.dispatch(PeopleListIntent.Back)
        advanceUntilIdle()

        assertEquals(listOf<FakePeopleNavigation.Call>(FakePeopleNavigation.Call.Back), navigation.calls)
    }

    /** Taps in the same event navigate once (S405). */
    @Test
    fun tapsInTheSameEventNavigateOnce() = runTest {
        val first = add(sam)
        val harness = harness()
        advanceUntilIdle()

        harness.dispatch(PeopleListIntent.OpenPerson(first.id))
        harness.dispatch(PeopleListIntent.OpenPerson(first.id))
        harness.dispatch(PeopleListIntent.AddPerson)
        advanceUntilIdle()

        assertEquals(listOf(FakePeopleNavigation.Call.OpenPerson(first.id)), navigation.calls)
    }

    /** The shared key only joins taps of one event: a later tap navigates again (S405). */
    @Test
    fun aLaterTapNavigatesAgain() = runTest {
        val first = add(sam)
        val harness = harness()
        advanceUntilIdle()

        harness.dispatch(PeopleListIntent.OpenPerson(first.id))
        advanceUntilIdle()
        harness.dispatch(PeopleListIntent.AddPerson)
        advanceUntilIdle()

        assertEquals(
            listOf(FakePeopleNavigation.Call.OpenPerson(first.id), FakePeopleNavigation.Call.AddPerson),
            navigation.calls,
        )
    }

    /** Counts the subscriptions to [people]'s stream and how many are still collecting. */
    private class CountingPeople(private val people: PersonRepository) : PersonRepository by people {
        var subscriptions = 0
        var active = 0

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
