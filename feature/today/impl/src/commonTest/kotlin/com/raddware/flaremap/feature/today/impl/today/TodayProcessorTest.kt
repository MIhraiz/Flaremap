package com.raddware.flaremap.feature.today.impl.today

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.people.ActivePerson
import com.raddware.flaremap.core.data.people.Person
import com.raddware.flaremap.core.data.people.PersonDetails
import com.raddware.flaremap.core.data.people.Relation
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.core.mvi.StoreLogic
import com.raddware.flaremap.core.testing.FakeActivePerson
import com.raddware.flaremap.core.testing.FakePersonRepository
import com.raddware.flaremap.core.testing.StoreHarness
import com.raddware.flaremap.feature.today.impl.FakeTodayNavigation
import com.raddware.flaremap.feature.today.impl.FakeTodayNavigation.Call
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** Today's Processor, Reducer and policy on a real Store (StoreHarness), with the fake active person and navigation. */
class TodayProcessorTest {
    private val people = FakePersonRepository()
    private val activePerson = FakeActivePerson(people)
    private val navigation = FakeTodayNavigation()
    private val sam = PersonDetails("Sam", Accent.Blue, IdentityShape.Square, Relation.Me)
    private val noor = PersonDetails("Noor", Accent.Olive, IdentityShape.Arch, Relation.CaredFor)
    private val samShown = TodayState(ScreenPhase.Content(), TodayPerson("Sam", Accent.Blue, IdentityShape.Square))
    private val noorShown = TodayState(ScreenPhase.Content(), TodayPerson("Noor", Accent.Olive, IdentityShape.Arch))
    private val nobodyShown = TodayState(ScreenPhase.Content())

    private fun TestScope.harness(active: ActivePerson = activePerson) = StoreHarness(
        this,
        TodayState(),
        StoreLogic(TodayProcessor(active, navigation), TodayReducer, ::todayPolicy),
        startIntents = listOf<TodayIntent>(TodayIntent.Load),
    )

    private suspend fun add(details: PersonDetails): Person {
        val created = people.create(details)
        assertIs<Outcome.Success<Person>>(created)
        return created.value
    }

    @Test
    fun todayIsLoadingUntilThePersonArrivesAndThenShowsThem() = runTest {
        add(sam)
        val harness = harness()
        assertEquals(TodayState(), harness.state)

        runCurrent()
        assertEquals(samShown, harness.state)
    }

    /** S930: an app with nobody in it, as a first install is, shows Today without an avatar and does not wait. */
    @Test
    fun nobodyInTheAppIsContentWithNobodyAndTheFirstPersonAddedShows() = runTest {
        val harness = harness()
        runCurrent()
        assertEquals(nobodyShown, harness.state)

        add(sam)
        runCurrent()
        assertEquals(samShown, harness.state)
    }

    @Test
    fun theAvatarFollowsASwitchAnEditAndADeletion() = runTest {
        add(sam)
        val second = add(noor)
        val harness = harness()
        runCurrent()
        assertEquals(samShown, harness.state)

        activePerson.select(second.id)
        runCurrent()
        assertEquals(noorShown, harness.state)

        people.update(second.id, noor.copy(name = "Nora", accent = Accent.Rose))
        runCurrent()
        val nora = TodayPerson("Nora", Accent.Rose, IdentityShape.Arch)
        assertEquals(TodayState(ScreenPhase.Content(), nora), harness.state)

        people.delete(second.id)
        runCurrent()
        assertEquals(samShown, harness.state)
    }

    /**
     * Who is hidden while the app is locked (SPEC I1) is [ActivePerson]'s to say, as it is for every screen, so the
     * avatar must follow it to another person, to nobody and back, and never keep the one before.
     */
    @Test
    fun theAvatarKeepsNobodyTheActivePersonNoLongerGives() = runTest {
        val hidden = add(noor)
        val other = add(sam)
        val given = MutableStateFlow<Person?>(hidden)
        val locking = object : ActivePerson by activePerson {
            override fun observe(): Flow<Outcome<Person?>> = given.map { Outcome.Success(it) }
        }
        val harness = harness(locking)
        runCurrent()
        assertEquals(noorShown, harness.state)

        for ((person, shown) in listOf(other to samShown, null to nobodyShown, hidden to noorShown)) {
            given.value = person
            runCurrent()
            assertEquals(shown, harness.state)
        }
    }

    /** Every data error is Today's own "did not load", never the generic message (UI-16). */
    @Test
    fun everyDataErrorIsTodaysOwnDidNotLoad() = runTest {
        val errors = listOf(
            AppError.NotFound,
            AppError.Invalid,
            AppError.Storage,
            AppError.NotAvailable,
            AppError.Unexpected,
        )
        for (error in errors) {
            activePerson.failure = error
            val harness = harness()
            runCurrent()

            assertEquals(TodayState(ScreenPhase.Error(TodayFailure.DidNotLoad)), harness.state, "$error")
        }
    }

    @Test
    fun aFailedLoadIsAnErrorAndRetryLoadsAgain() = runTest {
        add(sam)
        activePerson.failure = AppError.Storage
        val harness = harness()
        runCurrent()

        activePerson.failure = null
        harness.dispatch(TodayIntent.Retry)
        runCurrent()

        assertEquals(samShown, harness.state)
    }

    /** MVI-02: a failure once Today is shown keeps the avatar and is a notice, which "Try again" clears and follows. */
    @Test
    fun aFailureWithThePersonShownKeepsThemAndRetryClearsTheNoticeAndFollowsThemAgain() = runTest {
        val first = add(sam)
        val harness = harness()
        runCurrent()

        activePerson.failure = AppError.Storage
        harness.dispatch(TodayIntent.Retry)
        runCurrent()
        assertEquals(samShown.copy(notice = TodayNotice.RefreshFailed, isOutOfDate = true), harness.state)

        activePerson.failure = null
        harness.dispatch(TodayIntent.Retry)
        runCurrent()
        assertEquals(samShown, harness.state)

        people.update(first.id, noor)
        runCurrent()
        assertEquals(noorShown, harness.state)
    }

    @Test
    fun dismissingTheNoticeClearsIt() = runTest {
        add(sam)
        val harness = harness()
        runCurrent()
        activePerson.failure = AppError.Storage
        harness.dispatch(TodayIntent.Retry)
        runCurrent()

        harness.dispatch(TodayIntent.DismissNotice)
        runCurrent()

        assertEquals(samShown.copy(isOutOfDate = true), harness.state)
    }

    /** A closed notice must not leave the avatar on the person before: the reads go on without "Try again" (S972). */
    @Test
    fun afterAFailureWhoseNoticeWasClosedTheAvatarFollowsThePersonAgainWithoutRetry() = runTest {
        val source = BreakingActivePerson(add(sam))
        val harness = harness(source)
        runCurrent()

        source.result.value = Outcome.Failure(AppError.Storage)
        runCurrent()
        harness.dispatch(TodayIntent.DismissNotice)
        runCurrent()
        source.result.value = Outcome.Success(add(noor))
        runCurrent()
        assertEquals(samShown.copy(isOutOfDate = true), harness.state)

        advanceTimeBy(ActivePersonReadPause)
        runCurrent()
        assertEquals(noorShown, harness.state)

        source.result.value = Outcome.Success(null)
        runCurrent()
        assertEquals(nobodyShown, harness.state)
    }

    /** The notice comes once for a row of failed reads, and again for a failure after a good read. */
    @Test
    fun onlyTheFirstFailureSinceAGoodReadIsANotice() = runTest {
        val person = add(sam)
        val source = BreakingActivePerson(person)
        val harness = harness(source)
        runCurrent()
        source.result.value = Outcome.Failure(AppError.Storage)
        runCurrent()
        harness.dispatch(TodayIntent.DismissNotice)

        repeat(TRIES) {
            advanceTimeBy(ActivePersonReadPause)
            runCurrent()
            assertEquals(samShown.copy(isOutOfDate = true), harness.state)
        }
        assertEquals(1 + TRIES, source.reads, "the first read and one for each pause")

        source.result.value = Outcome.Success(person)
        advanceTimeBy(ActivePersonReadPause)
        runCurrent()
        assertEquals(samShown, harness.state)

        source.result.value = Outcome.Failure(AppError.Storage)
        runCurrent()
        assertEquals(samShown.copy(notice = TodayNotice.RefreshFailed, isOutOfDate = true), harness.state)
    }

    @Test
    fun aGoodReadClearsANoticeThatWasNotSentYet() = runTest {
        val person = add(sam)
        val source = BreakingActivePerson(person)
        val harness = harness(source)
        runCurrent()
        source.result.value = Outcome.Failure(AppError.Storage)
        runCurrent()
        assertEquals(TodayNotice.RefreshFailed, harness.state.notice)

        source.result.value = Outcome.Success(person)
        advanceTimeBy(ActivePersonReadPause)
        runCurrent()

        assertEquals(samShown, harness.state)
    }

    @Test
    fun aFailedFirstLoadIsReadAgainByItself() = runTest {
        val person = add(sam)
        val source = BreakingActivePerson(person)
        source.result.value = Outcome.Failure(AppError.Storage)
        val harness = harness(source)
        runCurrent()
        assertEquals(TodayState(ScreenPhase.Error(TodayFailure.DidNotLoad)), harness.state)

        source.result.value = Outcome.Success(person)
        advanceTimeBy(ActivePersonReadPause)
        runCurrent()

        assertEquals(samShown, harness.state)
    }

    /** A new load ends the earlier subscription, so one change is not reduced twice (MVI-12). */
    @Test
    fun retryEndsTheEarlierSubscription() = runTest {
        val counting = CountingActivePerson(activePerson)
        val harness = harness(counting)
        runCurrent()

        harness.dispatch(TodayIntent.Retry)
        runCurrent()

        assertEquals(2, counting.subscriptions)
        assertEquals(1, counting.active)
    }

    @Test
    fun anActivePersonThatThrowsIsAFailureAndTheBarStillWorks() = runTest {
        val throwing = object : ActivePerson by activePerson {
            override fun observe(): Flow<Outcome<Person?>> = flow { error("active person") }
        }
        val harness = harness(throwing)
        runCurrent()
        assertEquals(TodayState(ScreenPhase.Error(ScreenError.Unexpected)), harness.state)
        assertEquals(1, harness.failures.size)

        harness.dispatch(TodayIntent.OpenSettings)
        runCurrent()
        assertEquals(listOf(Call.OpenSettings), navigation.calls)
    }

    /** Taps on the avatar and on Settings in the same event open one; a later tap opens again. */
    @Test
    fun tapsInTheSameEventOpenOneScreenAndALaterTapOpensAgain() = runTest {
        add(sam)
        val harness = harness()
        runCurrent()

        harness.dispatch(TodayIntent.OpenPersonSwitcher)
        harness.dispatch(TodayIntent.OpenSettings)
        harness.dispatch(TodayIntent.OpenPersonSwitcher)
        runCurrent()
        assertEquals(listOf(Call.OpenPersonSwitcher), navigation.calls)

        harness.dispatch(TodayIntent.OpenSettings)
        runCurrent()
        assertEquals(listOf(Call.OpenPersonSwitcher, Call.OpenSettings), navigation.calls)
    }

    private companion object {
        const val TRIES = 3
    }

    /** Counts the subscriptions to [source]'s stream and how many are still collecting. */
    private class CountingActivePerson(private val source: ActivePerson) : ActivePerson by source {
        var subscriptions = 0
        var active = 0

        override fun observe(): Flow<Outcome<Person?>> = flow {
            subscriptions++
            active++
            try {
                emitAll(source.observe())
            } finally {
                active--
            }
        }
    }
}
