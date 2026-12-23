package com.raddware.flaremap.feature.people.impl.switcher

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.checkin.CheckIn
import com.raddware.flaremap.core.data.checkin.CheckInDetails
import com.raddware.flaremap.core.data.checkin.CheckInRepository
import com.raddware.flaremap.core.data.checkin.CheckInRules
import com.raddware.flaremap.core.data.checkin.EntryDetails
import com.raddware.flaremap.core.data.checkin.EntrySource
import com.raddware.flaremap.core.data.checkin.LocalToday
import com.raddware.flaremap.core.data.checkin.MetricReading
import com.raddware.flaremap.core.data.checkin.ReadingValue
import com.raddware.flaremap.core.data.illnesses.IllnessDetails
import com.raddware.flaremap.core.data.illnesses.MetricDetails
import com.raddware.flaremap.core.data.illnesses.MetricDirection
import com.raddware.flaremap.core.data.illnesses.MetricSave
import com.raddware.flaremap.core.data.illnesses.MetricType
import com.raddware.flaremap.core.data.people.ActivePerson
import com.raddware.flaremap.core.data.people.Person
import com.raddware.flaremap.core.data.people.PersonDetails
import com.raddware.flaremap.core.data.people.PersonRepository
import com.raddware.flaremap.core.data.people.Relation
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.core.mvi.StoreLogic
import com.raddware.flaremap.core.testing.FakeActivePerson
import com.raddware.flaremap.core.testing.FakeCheckInRepository
import com.raddware.flaremap.core.testing.FakeIllnessRepository
import com.raddware.flaremap.core.testing.FakePersonRepository
import com.raddware.flaremap.core.testing.FakeTimeZoneSource
import com.raddware.flaremap.core.testing.StoreHarness
import com.raddware.flaremap.core.testing.TestClock
import com.raddware.flaremap.feature.people.impl.FakePeopleNavigation
import com.raddware.flaremap.feature.people.impl.NoticeEntry
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

/**
 * The switcher's Processor, Reducer and policy on a real Store (StoreHarness), reading the repository fakes through the
 * real source, with the fake navigation (NAV-02).
 */
class PersonSwitcherProcessorTest {
    private val clock = TestClock(Instant.parse("2026-12-12T10:00:00Z"))
    private val zones = FakeTimeZoneSource("UTC")
    private val people = FakePersonRepository(clock = clock)
    private val activePerson = FakeActivePerson(people)
    private val illnesses = FakeIllnessRepository(clock = clock, people = people)
    private val checkIns = FakeCheckInRepository(illnesses, clock = clock)
    private val navigation = FakePeopleNavigation()
    private val today = LookingToday()

    /** Today from [clock] in [zones] when first read, then again at each `look()`, as `DeviceLocalToday` looks. */
    private inner class LookingToday : LocalToday {
        private val day = MutableStateFlow<Long?>(null)

        fun look() {
            day.value = CheckInRules.localDay(clock.now, zones.zone)
        }

        override fun days(): Flow<Long?> = flow {
            look()
            emitAll(day)
        }
    }

    /** The fake check-ins, but [failingFor]'s day fails and [pendingFor]'s day never answers. */
    private inner class ScriptedCheckIns : CheckInRepository by checkIns {
        var failingFor: String? = null
        var pendingFor: String? = null

        override fun observeDay(personId: String, epochDay: Long): Flow<Outcome<List<CheckIn>>> = when (personId) {
            failingFor -> flowOf(Outcome.Failure(AppError.Storage))
            pendingFor -> flow { awaitCancellation() }
            else -> checkIns.observeDay(personId, epochDay)
        }
    }

    private val scriptedCheckIns = ScriptedCheckIns()

    private fun TestScope.harness(
        repository: PersonRepository = people,
        source: SwitcherPeopleSource =
            RepositorySwitcherPeopleSource(repository, activePerson, scriptedCheckIns, today),
        active: ActivePerson = activePerson,
    ) = StoreHarness(
        this,
        PersonSwitcherState(),
        StoreLogic(PersonSwitcherProcessor(source, active, navigation), PersonSwitcherReducer, ::personSwitcherPolicy),
        startIntents = listOf<PersonSwitcherIntent>(PersonSwitcherIntent.Load),
    )

    /** At most one person is "Me": Sam is, the others are cared for. */
    private suspend fun person(name: String): Person {
        val relation = if (name == "Sam") Relation.Me else Relation.CaredFor
        return people.create(PersonDetails(name, Accent.Blue, IdentityShape.Square, relation)).value()
    }

    /** Saves a check-in for [person] at [time]. */
    private suspend fun checkIn(person: Person, time: Instant = clock.now) {
        val details = IllnessDetails("Eczema", Accent.Olive, IdentityShape.Arch)
        val illness = illnesses.create(person.id, details, listOf(ITCH)).saved()
        val metricId = illnesses.metrics.first { it.illnessId == illness.id }.id
        val reading = MetricReading(metricId, ReadingValue.Number(3.0, false))
        val entry = EntryDetails(illness.id, EntrySource.Sheet, listOf(reading))
        checkIns.create(person.id, CheckInDetails(time, zones.zone, null, false, false, listOf(entry))).value()
    }

    private fun Person.row(active: Boolean, today: TodayStatus) = SwitcherRow(id, name, accent, shape, active, today)

    @Test
    fun everyoneIsShownWithTheActivePersonMarkedAndTodaysDot() = runTest {
        val sam = person("Sam")
        val noor = person("Noor")
        checkIn(noor)
        val harness = harness()
        advanceUntilIdle()

        assertEquals(
            PersonSwitcherState(
                ScreenPhase.Content(),
                listOf(sam.row(active = true, TodayStatus.NotYet), noor.row(active = false, TodayStatus.Logged)),
            ),
            harness.state,
        )
    }

    /** A check-in on another day is not "Logged today" (03-b6). */
    @Test
    fun aCheckInYesterdayIsNotYetToday() = runTest {
        val sam = person("Sam")
        checkIn(sam, clock.now - 1.days)
        val harness = harness()
        advanceUntilIdle()

        assertEquals(listOf(sam.row(active = true, TodayStatus.NotYet)), harness.state.people)
    }

    /** Rows come only once every person's day has answered, so a pending read never reads "Not yet today". */
    @Test
    fun theSwitcherIsLoadingUntilEveryPersonsDayHasAnswered() = runTest {
        person("Sam")
        val noor = person("Noor")
        scriptedCheckIns.pendingFor = noor.id
        val harness = harness()
        advanceUntilIdle()

        assertEquals(PersonSwitcherState(), harness.state)
    }

    @Test
    fun aCheckInSavedWhileOpenTurnsTheDotWithoutAReload() = runTest {
        val sam = person("Sam")
        val harness = harness()
        advanceUntilIdle()

        checkIn(sam)
        advanceUntilIdle()

        assertEquals(listOf(sam.row(active = true, TodayStatus.Logged)), harness.state.people)
    }

    @Test
    fun theDotsMoveToTheNewDayAtMidnight() = runTest {
        val sam = person("Sam")
        checkIn(sam)
        val harness = harness()
        advanceUntilIdle()

        clock.advanceBy(1.days)
        today.look()
        advanceUntilIdle()

        assertEquals(listOf(sam.row(active = true, TodayStatus.NotYet)), harness.state.people)
    }

    @Test
    fun aSwitchElsewhereMovesTheMark() = runTest {
        val sam = person("Sam")
        val noor = person("Noor")
        val harness = harness()
        advanceUntilIdle()

        activePerson.select(noor.id)
        advanceUntilIdle()

        assertEquals(
            listOf(sam.row(active = false, TodayStatus.NotYet), noor.row(active = true, TodayStatus.NotYet)),
            harness.state.people,
        )
    }

    /** Only the people the repository lets the user see are shown, and nothing hints at others (03-b13). */
    @Test
    fun onlyTheVisiblePeopleAreShownAndNothingHintsAtOthers() = runTest {
        val sam = person("Sam")
        person("Noor")
        val visibleOnly = object : PersonRepository by people {
            override fun observeVisible(): Flow<Outcome<List<Person>>> = flowOf(Outcome.Success(listOf(sam)))
        }
        val harness = harness(repository = visibleOnly)
        advanceUntilIdle()

        assertEquals(
            PersonSwitcherState(ScreenPhase.Content(), listOf(sam.row(active = true, TodayStatus.NotYet))),
            harness.state,
        )
    }

    /** Nobody to show cannot happen ("Me" always exists); it is the Empty phase, not a hang (S401). */
    @Test
    fun nobodyIsEmpty() = runTest {
        val harness = harness()
        advanceUntilIdle()

        assertEquals(PersonSwitcherState(phase = ScreenPhase.Empty), harness.state)
    }

    /** Two taps: the opener, then the person. The choice is stored, then the switcher closes (A1 done-when). */
    @Test
    fun aTapOnAnotherPersonMakesThemActiveThenClosesTheSwitcher() = runTest {
        person("Sam")
        val noor = person("Noor")
        val harness = harness()
        advanceUntilIdle()

        harness.dispatch(PersonSwitcherIntent.Switch(noor.id))
        advanceUntilIdle()

        assertEquals(noor.id, activePerson.selectedId)
        assertEquals(listOf<FakePeopleNavigation.Call>(FakePeopleNavigation.Call.CloseSwitcher), navigation.calls)
    }

    /** The switcher closes only after the choice is stored, never before (MVI-11). */
    @Test
    fun theSwitcherClosesOnlyAfterTheChoiceIsStored() = runTest {
        person("Sam")
        val noor = person("Noor")
        val selected = mutableListOf<List<FakePeopleNavigation.Call>>()
        val watching = object : ActivePerson by activePerson {
            override suspend fun select(personId: String): Outcome<Unit> {
                selected += navigation.calls
                return activePerson.select(personId)
            }
        }
        val harness = harness(active = watching)
        advanceUntilIdle()

        harness.dispatch(PersonSwitcherIntent.Switch(noor.id))
        advanceUntilIdle()

        assertEquals(listOf(emptyList<FakePeopleNavigation.Call>()), selected)
        assertEquals(listOf<FakePeopleNavigation.Call>(FakePeopleNavigation.Call.CloseSwitcher), navigation.calls)
    }

    @Test
    fun aTapOnTheActivePersonOnlyClosesTheSwitcher() = runTest {
        val sam = person("Sam")
        person("Noor")
        val harness = harness()
        advanceUntilIdle()

        harness.dispatch(PersonSwitcherIntent.Switch(sam.id))
        advanceUntilIdle()

        assertEquals(null, activePerson.selectedId)
        assertEquals(listOf<FakePeopleNavigation.Call>(FakePeopleNavigation.Call.CloseSwitcher), navigation.calls)
    }

    /** A failed switch keeps the switcher open with its notice; nobody changed. */
    @Test
    fun aFailedSwitchStaysOpenWithItsNotice() = runTest {
        val sam = person("Sam")
        val noor = person("Noor")
        val harness = harness()
        advanceUntilIdle()

        activePerson.failure = AppError.Storage
        harness.dispatch(PersonSwitcherIntent.Switch(noor.id))
        advanceUntilIdle()

        assertEquals(emptyList(), navigation.calls)
        assertEquals(null, activePerson.selectedId)
        assertEquals(
            listOf(sam.row(active = true, TodayStatus.NotYet), noor.row(active = false, TodayStatus.NotYet)),
            harness.state.people,
        )
        assertEquals(
            listOf(NoticeEntry<PersonSwitcherNotice>(0, PersonSwitcherNotice.SwitchFailed(noor.id))),
            harness.state.notices,
        )
    }

    /** A switch that throws is the same notice, from the Processor's failure output (MVI-07). */
    @Test
    fun aSwitchThatThrowsIsTheFailedSwitchNotice() = runTest {
        person("Sam")
        val noor = person("Noor")
        val throwing = object : ActivePerson by activePerson {
            override suspend fun select(personId: String): Outcome<Unit> = error("select broke")
        }
        val harness = harness(active = throwing)
        advanceUntilIdle()

        harness.dispatch(PersonSwitcherIntent.Switch(noor.id))
        advanceUntilIdle()

        assertEquals(emptyList(), navigation.calls)
        assertEquals(
            listOf(NoticeEntry<PersonSwitcherNotice>(0, PersonSwitcherNotice.SwitchFailed(noor.id))),
            harness.state.notices,
        )
    }

    /** Two taps in one event, a person and "Add person", act once (MVI-12). */
    @Test
    fun tapsInOneEventActOnce() = runTest {
        person("Sam")
        val noor = person("Noor")
        val harness = harness()
        advanceUntilIdle()

        harness.dispatch(PersonSwitcherIntent.Switch(noor.id))
        harness.dispatch(PersonSwitcherIntent.AddPerson)
        harness.dispatch(PersonSwitcherIntent.Switch(noor.id))
        advanceUntilIdle()

        assertEquals(listOf<FakePeopleNavigation.Call>(FakePeopleNavigation.Call.CloseSwitcher), navigation.calls)
        assertEquals(noor.id, activePerson.selectedId)
    }

    /**
     * Close while a switch is being stored closes the switcher at once, as Back, Escape and a press outside do; the
     * switch still lands, and its own close comes after, which the app's navigation turns into no pop (NAV-06,
     * `AppPeopleNavigationTest`).
     */
    @Test
    fun closeWhileASwitchIsStoredClosesAtOnce() = runTest {
        person("Sam")
        val noor = person("Noor")
        val stored = CompletableDeferred<Unit>()
        val slow = object : ActivePerson by activePerson {
            override suspend fun select(personId: String): Outcome<Unit> {
                stored.await()
                return activePerson.select(personId)
            }
        }
        val harness = harness(active = slow)
        advanceUntilIdle()

        harness.dispatch(PersonSwitcherIntent.Switch(noor.id))
        advanceUntilIdle()
        harness.dispatch(PersonSwitcherIntent.Close)
        advanceUntilIdle()
        assertEquals(listOf<FakePeopleNavigation.Call>(FakePeopleNavigation.Call.CloseSwitcher), navigation.calls)

        stored.complete(Unit)
        advanceUntilIdle()
        assertEquals(noor.id, activePerson.selectedId, "The switch landed")
        assertEquals(
            listOf<FakePeopleNavigation.Call>(
                FakePeopleNavigation.Call.CloseSwitcher,
                FakePeopleNavigation.Call.CloseSwitcher,
            ),
            navigation.calls,
        )
    }

    /** Two Closes in one event act once. */
    @Test
    fun twoClosesInOneEventActOnce() = runTest {
        person("Sam")
        val harness = harness()
        advanceUntilIdle()

        harness.dispatch(PersonSwitcherIntent.Close)
        harness.dispatch(PersonSwitcherIntent.Close)
        advanceUntilIdle()

        assertEquals(listOf<FakePeopleNavigation.Call>(FakePeopleNavigation.Call.CloseSwitcher), navigation.calls)
    }

    @Test
    fun addPersonHandsTheSwitchersPlaceToTheEditorAndSwitchesNobody() = runTest {
        person("Sam")
        val harness = harness()
        advanceUntilIdle()

        harness.dispatch(PersonSwitcherIntent.AddPerson)
        advanceUntilIdle()

        assertEquals(
            listOf<FakePeopleNavigation.Call>(FakePeopleNavigation.Call.AddPersonFromSwitcher),
            navigation.calls,
        )
        assertEquals(null, activePerson.selectedId)
    }

    @Test
    fun closeLeavesTheSwitcherOnly() = runTest {
        person("Sam")
        val harness = harness()
        advanceUntilIdle()

        harness.dispatch(PersonSwitcherIntent.Close)
        advanceUntilIdle()

        assertEquals(listOf<FakePeopleNavigation.Call>(FakePeopleNavigation.Call.CloseSwitcher), navigation.calls)
    }

    @Test
    fun peopleThatDoNotLoadAreTheSwitchersOwnError() = runTest {
        people.failure = AppError.Storage
        val harness = harness()
        advanceUntilIdle()

        assertEquals(PersonSwitcherState(phase = ScreenPhase.Error(PersonSwitcherFailure.DidNotLoad)), harness.state)
    }

    @Test
    fun anActivePersonThatDoesNotLoadIsTheSwitchersOwnError() = runTest {
        person("Sam")
        activePerson.failure = AppError.Storage
        val harness = harness()
        advanceUntilIdle()

        assertEquals(PersonSwitcherState(phase = ScreenPhase.Error(PersonSwitcherFailure.DidNotLoad)), harness.state)
    }

    @Test
    fun retryAfterTheErrorLoadsThePeople() = runTest {
        val sam = person("Sam")
        people.failure = AppError.Storage
        val harness = harness()
        advanceUntilIdle()

        people.failure = null
        harness.dispatch(PersonSwitcherIntent.Retry)
        advanceUntilIdle()

        assertEquals(
            PersonSwitcherState(ScreenPhase.Content(), listOf(sam.row(active = true, TodayStatus.NotYet))),
            harness.state,
        )
    }

    /** People that stop loading while shown stay, with the refresh notice (MVI-02). */
    @Test
    fun peopleThatStopLoadingWhileShownStayWithTheRefreshNotice() = runTest {
        val sam = person("Sam")
        val fail = CompletableDeferred<Unit>()
        val thenFailing = object : PersonRepository by people {
            override fun observeVisible(): Flow<Outcome<List<Person>>> = flow {
                emitAll(people.observeVisible().take(1))
                fail.await()
                emit(Outcome.Failure(AppError.Storage))
            }
        }
        val harness = harness(repository = thenFailing)
        advanceUntilIdle()
        fail.complete(Unit)
        advanceUntilIdle()

        assertEquals(
            PersonSwitcherState(
                ScreenPhase.Content(),
                listOf(sam.row(active = true, TodayStatus.NotYet)),
                listOf(NoticeEntry(0, PersonSwitcherNotice.RefreshFailed)),
                noticeCount = 1,
            ),
            harness.state,
        )
    }

    /** After the people fail the stream ends: a later change of the active person adds no second notice. */
    @Test
    fun afterThePeopleFailALaterChangeAddsNoSecondNotice() = runTest {
        person("Sam")
        val noor = person("Noor")
        val fail = CompletableDeferred<Unit>()
        val thenFailing = object : PersonRepository by people {
            override fun observeVisible(): Flow<Outcome<List<Person>>> = flow {
                emitAll(people.observeVisible().take(1))
                fail.await()
                emit(Outcome.Failure(AppError.Storage))
            }
        }
        val harness = harness(repository = thenFailing)
        advanceUntilIdle()
        fail.complete(Unit)
        advanceUntilIdle()

        activePerson.select(noor.id)
        advanceUntilIdle()

        assertEquals(
            listOf(NoticeEntry<PersonSwitcherNotice>(0, PersonSwitcherNotice.RefreshFailed)),
            harness.state.notices,
        )
    }

    /** A person whose day did not load shows without a dot, the others keep theirs, and one notice says so. */
    @Test
    fun aDayThatDoesNotLoadShowsThePeopleWithoutThatDotAndOneNotice() = runTest {
        val sam = person("Sam")
        val noor = person("Noor")
        checkIn(sam)
        scriptedCheckIns.failingFor = noor.id
        val harness = harness()
        advanceUntilIdle()

        assertEquals(
            PersonSwitcherState(
                ScreenPhase.Content(),
                listOf(sam.row(active = true, TodayStatus.Logged), noor.row(active = false, TodayStatus.Unknown)),
                listOf(NoticeEntry(0, PersonSwitcherNotice.TodayDidNotLoad)),
                noticeCount = 1,
            ),
            harness.state,
        )
    }

    /** Later rows while the day still fails add no second notice; a new failure after it healed does. */
    @Test
    fun todaysFailureIsToldOnceUntilItHeals() = runTest {
        val sam = person("Sam")
        scriptedCheckIns.failingFor = sam.id
        val harness = harness()
        advanceUntilIdle()

        person("Noor")
        advanceUntilIdle()
        assertEquals(1, harness.state.notices.size, "Still failing: no second notice")

        scriptedCheckIns.failingFor = null
        person("Rami")
        advanceUntilIdle()
        assertEquals(TodayStatus.NotYet, harness.state.people.first().today)

        scriptedCheckIns.failingFor = sam.id
        person("Lina")
        advanceUntilIdle()
        assertEquals(2, harness.state.notices.size, "Failing again after it healed: told again")
    }

    /** "Try again" on today's notice reads the days again, and the dots come back. */
    @Test
    fun retryAfterTodaysFailureBringsTheDotsBack() = runTest {
        val sam = person("Sam")
        checkIn(sam)
        scriptedCheckIns.failingFor = sam.id
        val harness = harness()
        advanceUntilIdle()

        scriptedCheckIns.failingFor = null
        harness.dispatch(PersonSwitcherIntent.Retry)
        advanceUntilIdle()

        assertEquals(listOf(sam.row(active = true, TodayStatus.Logged)), harness.state.people)
    }

    /** A load that throws is the unexpected failure, from the Processor's failure output (MVI-07). */
    @Test
    fun aLoadThatThrowsIsTheUnexpectedError() = runTest {
        val throwing = object : SwitcherPeopleSource {
            override fun updates(): Flow<SwitcherUpdate> = flow { error("source broke") }
        }
        val harness = harness(source = throwing)
        advanceUntilIdle()

        assertEquals(PersonSwitcherState(phase = ScreenPhase.Error(ScreenError.Unexpected)), harness.state)
    }

    /** Two dismissals in one frame each remove their own notice (MVI-10, MVI-12). */
    @Test
    fun twoDismissalsInOneFrameEachRemoveTheirOwnNotice() = runTest {
        person("Sam")
        val noor = person("Noor")
        val harness = harness()
        advanceUntilIdle()
        activePerson.failure = AppError.Storage
        harness.dispatch(PersonSwitcherIntent.Switch(noor.id))
        advanceUntilIdle()
        harness.dispatch(PersonSwitcherIntent.Switch(noor.id))
        advanceUntilIdle()
        assertEquals(listOf(0, 1), harness.state.notices.map { it.id })

        harness.dispatch(PersonSwitcherIntent.DismissNotice(0))
        harness.dispatch(PersonSwitcherIntent.DismissNotice(1))
        advanceUntilIdle()

        assertEquals(emptyList(), harness.state.notices)
    }

    private companion object {
        val ITCH = MetricDetails(MetricType.Scale, "Itch", required = true, MetricDirection.Lower, unit = null)
    }
}

private fun <T> Outcome<T>.value(): T {
    assertIs<Outcome.Success<T>>(this)
    return value
}

/** What a save stored; fails the test on a failure or a refused name. */
private fun <T> Outcome<MetricSave<T>>.saved(): T = when (val result = value()) {
    is MetricSave.Saved -> result.value
    is MetricSave.NameTaken -> error("expected a save, got $result")
}
