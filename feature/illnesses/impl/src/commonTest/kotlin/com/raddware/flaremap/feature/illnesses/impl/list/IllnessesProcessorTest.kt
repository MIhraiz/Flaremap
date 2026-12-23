package com.raddware.flaremap.feature.illnesses.impl.list

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.checkin.CheckInDetails
import com.raddware.flaremap.core.data.checkin.CheckInRules
import com.raddware.flaremap.core.data.checkin.EntryDetails
import com.raddware.flaremap.core.data.checkin.EntrySource
import com.raddware.flaremap.core.data.checkin.LocalToday
import com.raddware.flaremap.core.data.checkin.MetricReading
import com.raddware.flaremap.core.data.checkin.ReadingValue
import com.raddware.flaremap.core.data.illnesses.Illness
import com.raddware.flaremap.core.data.illnesses.IllnessDetails
import com.raddware.flaremap.core.data.illnesses.MetricDetails
import com.raddware.flaremap.core.data.illnesses.MetricDirection
import com.raddware.flaremap.core.data.illnesses.MetricSave
import com.raddware.flaremap.core.data.illnesses.MetricType
import com.raddware.flaremap.core.data.people.PersonDetails
import com.raddware.flaremap.core.data.people.Relation
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.core.mvi.StoreLogic
import com.raddware.flaremap.core.testing.FakeActivePerson
import com.raddware.flaremap.core.testing.FakeCheckInRepository
import com.raddware.flaremap.core.testing.FakeIllnessRepository
import com.raddware.flaremap.core.testing.FakeMetricRepository
import com.raddware.flaremap.core.testing.FakePersonRepository
import com.raddware.flaremap.core.testing.FakeTimeZoneSource
import com.raddware.flaremap.core.testing.StoreHarness
import com.raddware.flaremap.core.testing.TestClock
import com.raddware.flaremap.feature.illnesses.impl.FakeIllnessesNavigation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/**
 * The list's Processor, Reducer and policy on a real Store (StoreHarness), reading the repository fakes through the
 * real rows source, with the fake navigation (NAV-02).
 */
class IllnessesProcessorTest {
    private val clock = TestClock(Instant.parse("2026-12-12T10:00:00Z"))
    private val zones = FakeTimeZoneSource("UTC")
    private val people = FakePersonRepository(clock = clock)
    private val activePerson = FakeActivePerson(people)
    private val illnesses = FakeIllnessRepository(clock = clock, people = people)
    private val metrics = FakeMetricRepository(illnesses)
    private val checkIns = FakeCheckInRepository(illnesses, clock = clock)
    private val navigation = FakeIllnessesNavigation()

    /** Today from [clock] in [zones] when first read, then again at each `look()`, as `DeviceLocalToday` looks. */
    private val today = LookingToday()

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
    private val source = RepositoryIllnessRowsSource(activePerson, illnesses, metrics, checkIns, today)

    private fun TestScope.harness(rows: IllnessRowsSource = source) = StoreHarness(
        this,
        IllnessesState(),
        StoreLogic(IllnessesProcessor(rows, navigation), IllnessesReducer, ::illnessesPolicy),
        startIntents = listOf(IllnessesIntent.Load, IllnessesIntent.ObserveOpenIllness),
    )

    /** At most one person is "Me": Sam is, the others are cared for. */
    private fun relation(name: String) = if (name == "Sam") Relation.Me else Relation.CaredFor

    private suspend fun person(name: String = "Sam"): String =
        people.create(PersonDetails(name, Accent.Blue, IdentityShape.Square, relation(name))).value().id

    private suspend fun illness(
        personId: String,
        name: String,
        metricList: List<MetricDetails> = listOf(ITCH),
        accent: Accent = Accent.Olive,
    ): Illness = illnesses.create(personId, IllnessDetails(name, accent, IdentityShape.Arch), metricList).saved()

    private fun metricId(illness: Illness, name: String): String =
        illnesses.metrics.first { it.illnessId == illness.id && it.name == name }.id

    private suspend fun checkIn(
        illness: Illness,
        readings: List<MetricReading>,
        time: Instant = clock.now,
        zoneId: String = zones.zone,
    ) {
        val entry = EntryDetails(illness.id, EntrySource.Sheet, readings)
        checkIns.create(illness.personId, CheckInDetails(time, zoneId, null, false, false, listOf(entry))).value()
    }

    private fun level(illness: Illness, value: Double, band: Boolean = false) =
        MetricReading(metricId(illness, ITCH.name), ReadingValue.Number(value, band))

    private fun row(illness: Illness, today: TodayValue) =
        IllnessRow(illness.id, illness.name, illness.accent, illness.shape, today)

    @Test
    fun withNobodyActiveTheListIsEmpty() = runTest {
        val harness = harness()
        advanceUntilIdle()

        assertEquals(IllnessesState(phase = ScreenPhase.Empty, day = DEC_12), harness.state)
    }

    @Test
    fun aPersonWithNoIllnessIsEmpty() = runTest {
        person()
        val harness = harness()
        advanceUntilIdle()

        assertEquals(IllnessesState(phase = ScreenPhase.Empty, day = DEC_12), harness.state)
    }

    @Test
    fun theActiveIllnessesComeInTheirOrderThenTheArchivedOnes() = runTest {
        val sam = person()
        val eczema = illness(sam, "Eczema")
        val migraine = illness(sam, "Migraine")
        val asthma = illness(sam, "Asthma")
        illnesses.archive(asthma.id)
        val harness = harness()
        advanceUntilIdle()

        assertEquals(
            IllnessesState(
                phase = ScreenPhase.Content(),
                active = listOf(row(eczema, TodayValue.NoEntry), row(migraine, TodayValue.NoEntry)),
                archived = listOf(row(asthma, TodayValue.NoEntry)),
                day = DEC_12,
            ),
            harness.state,
        )
    }

    @Test
    fun onlyArchivedIllnessesAreShownUnderTheirHeading() = runTest {
        val sam = person()
        val asthma = illness(sam, "Asthma")
        illnesses.archive(asthma.id)
        val harness = harness()
        advanceUntilIdle()

        assertEquals(ScreenPhase.Content(), harness.state.phase)
        assertEquals(emptyList(), harness.state.active)
        assertEquals(listOf(asthma.id), harness.state.archived.map { it.id })
    }

    @Test
    fun anotherPersonsIllnessesAreNotShown() = runTest {
        val sam = person()
        val alex = person("Alex")
        illness(alex, "Acne")
        activePerson.select(sam)
        val harness = harness()
        advanceUntilIdle()

        assertEquals(ScreenPhase.Empty, harness.state.phase)
    }

    @Test
    fun switchingThePersonShowsTheirIllnesses() = runTest {
        val sam = person()
        val alex = person("Alex")
        val acne = illness(alex, "Acne")
        activePerson.select(sam)
        val harness = harness()
        advanceUntilIdle()

        activePerson.select(alex)
        advanceUntilIdle()

        assertEquals(listOf(row(acne, TodayValue.NoEntry)), harness.state.active)
    }

    /** Owner, 2026-12-12, "Same as detail": the first required scale metric's value in today's entry. */
    @Test
    fun todaysValueIsTheLevelMetricsReading() = runTest {
        val sam = person()
        val eczema = illness(sam, "Eczema")
        checkIn(eczema, listOf(level(eczema, 7.0)))
        val harness = harness()
        advanceUntilIdle()

        assertEquals(listOf(row(eczema, TodayValue.Level(7))), harness.state.active)
    }

    @Test
    fun aBandEntryIsItsBand() = runTest {
        val sam = person()
        val eczema = illness(sam, "Eczema")
        checkIn(eczema, listOf(level(eczema, 7.0, band = true)))
        val harness = harness()
        advanceUntilIdle()

        assertEquals(TodayValue.Band(7), harness.state.active.single().today)
        assertEquals(8, (harness.state.active.single().today as TodayValue.Band).upper)
    }

    @Test
    fun anEntryTodayWithoutTheLevelIsTodayWithADash() = runTest {
        val sam = person()
        val eczema = illness(sam, "Eczema", listOf(ITCH, SLEEP_LOST))
        checkIn(eczema, listOf(MetricReading(metricId(eczema, SLEEP_LOST.name), ReadingValue.Number(1.0))))
        val harness = harness()
        advanceUntilIdle()

        assertEquals(TodayValue.NoValue, harness.state.active.single().today)
    }

    @Test
    fun anIllnessWithoutALevelMetricIsTodayWithADashOnceLogged() = runTest {
        val sam = person()
        val ibs = illness(sam, "IBS", listOf(SLEEP_LOST))
        val noMetrics = illness(sam, "Blank", emptyList())
        checkIn(ibs, listOf(MetricReading(metricId(ibs, SLEEP_LOST.name), ReadingValue.Number(1.0))))
        checkIn(noMetrics, emptyList())
        val harness = harness()
        advanceUntilIdle()

        assertEquals(listOf(TodayValue.NoValue, TodayValue.NoValue), harness.state.active.map { it.today })
    }

    @Test
    fun anOptionalScaleMetricBeforeTheRequiredOneIsNotTheLevel() = runTest {
        val sam = person()
        val optional = ITCH.copy(name = "Redness", required = false)
        val eczema = illness(sam, "Eczema", listOf(optional, ITCH))
        val redness = MetricReading(metricId(eczema, "Redness"), ReadingValue.Number(2.0))
        checkIn(eczema, listOf(redness, level(eczema, 5.0)))
        val harness = harness()
        advanceUntilIdle()

        assertEquals(TodayValue.Level(5), harness.state.active.single().today)
    }

    @Test
    fun aRemovedLevelMetricHandsTheLevelToTheNextRequiredScaleMetric() = runTest {
        val sam = person()
        val pain = ITCH.copy(name = "Pain")
        val eczema = illness(sam, "Eczema", listOf(ITCH, pain))
        checkIn(eczema, listOf(level(eczema, 5.0), MetricReading(metricId(eczema, "Pain"), ReadingValue.Number(3.0))))
        val harness = harness()
        advanceUntilIdle()

        metrics.remove(metricId(eczema, ITCH.name))
        advanceUntilIdle()

        assertEquals(TodayValue.Level(3), harness.state.active.single().today)
    }

    @Test
    fun anEntryOnAnotherDayIsNoEntryYet() = runTest {
        val sam = person()
        val eczema = illness(sam, "Eczema")
        checkIn(eczema, listOf(level(eczema, 7.0)), time = clock.now - 1.days)
        val harness = harness()
        advanceUntilIdle()

        assertEquals(TodayValue.NoEntry, harness.state.active.single().today)
    }

    /** 22:00 UTC is already the 13th in Amman (UTC+3) while 18:00 UTC is still the 12th there. */
    @Test
    fun todayIsTheLocalDayInTheDevicesZone() = runTest {
        clock.now = Instant.parse("2026-12-12T22:00:00Z")
        zones.zone = "Asia/Amman"
        val sam = person()
        val eczema = illness(sam, "Eczema")
        checkIn(eczema, listOf(level(eczema, 4.0)), time = clock.now - 4.hours)
        val harness = harness()
        advanceUntilIdle()
        assertEquals(TodayValue.NoEntry, harness.state.active.single().today)

        checkIn(eczema, listOf(level(eczema, 6.0)), time = clock.now)
        advanceUntilIdle()

        assertEquals(TodayValue.Level(6), harness.state.active.single().today)
    }

    /** At local midnight the list moves to the new day by itself and raises the day-changed dialog (2026-12-13). */
    @Test
    fun atMidnightTheListMovesToTheNewDayAndSaysSo() = runTest {
        clock.now = Instant.parse("2026-12-12T23:59:30Z")
        val sam = person()
        val eczema = illness(sam, "Eczema")
        checkIn(eczema, listOf(level(eczema, 5.0)))
        val harness = harness()
        advanceUntilIdle()
        assertEquals(TodayValue.Level(5), harness.state.active.single().today)
        assertEquals(false, harness.state.dayChanged)

        clock.now = Instant.parse("2026-12-13T00:00:30Z")
        today.look()
        advanceUntilIdle()

        assertEquals(TodayValue.NoEntry, harness.state.active.single().today)
        assertEquals(true, harness.state.dayChanged)

        harness.dispatch(IllnessesIntent.CloseDayChanged)
        today.look()
        advanceUntilIdle()
        assertEquals(false, harness.state.dayChanged)
    }

    /** A move to a zone where it is already tomorrow moves the list too (owner, 2026-12-13). */
    @Test
    fun aTimeZoneChangeToAnotherDayMovesTheList() = runTest {
        clock.now = Instant.parse("2026-12-12T22:00:00Z")
        val sam = person()
        val eczema = illness(sam, "Eczema")
        checkIn(eczema, listOf(level(eczema, 5.0)))
        val harness = harness()
        advanceUntilIdle()
        assertEquals(TodayValue.Level(5), harness.state.active.single().today)

        zones.zone = "Asia/Amman"
        today.look()
        advanceUntilIdle()

        assertEquals(TodayValue.NoEntry, harness.state.active.single().today)
        assertEquals(true, harness.state.dayChanged)
    }

    /** A zone change that keeps the date changes nothing and raises no dialog. */
    @Test
    fun aTimeZoneChangeOnTheSameDayRaisesNoDialog() = runTest {
        val sam = person()
        val eczema = illness(sam, "Eczema")
        checkIn(eczema, listOf(level(eczema, 5.0)))
        val harness = harness()
        advanceUntilIdle()

        zones.zone = "Asia/Amman"
        today.look()
        advanceUntilIdle()

        assertEquals(TodayValue.Level(5), harness.state.active.single().today)
        assertEquals(false, harness.state.dayChanged)
    }

    @Test
    fun aCheckInSavedWhileTheListIsShownUpdatesItsRow() = runTest {
        val sam = person()
        val eczema = illness(sam, "Eczema")
        val harness = harness()
        advanceUntilIdle()

        checkIn(eczema, listOf(level(eczema, 2.0)))
        advanceUntilIdle()

        assertEquals(TodayValue.Level(2), harness.state.active.single().today)
    }

    @Test
    fun anIllnessArchivedWhileShownMovesToTheArchivedGroup() = runTest {
        val sam = person()
        val eczema = illness(sam, "Eczema")
        val harness = harness()
        advanceUntilIdle()

        illnesses.archive(eczema.id)
        advanceUntilIdle()

        assertEquals(emptyList(), harness.state.active)
        assertEquals(listOf(eczema.id), harness.state.archived.map { it.id })
    }

    /** Every storage error is the list's own "did not load", never the generic message (UI-16). */
    @Test
    fun everyErrorOfEachRepositoryIsTheListsOwnDidNotLoad() = runTest {
        val sam = person()
        illness(sam, "Eczema")
        val errors = listOf(
            AppError.NotFound,
            AppError.Invalid,
            AppError.Storage,
            AppError.NotAvailable,
            AppError.Unexpected,
        )
        val sets = listOf<(AppError?) -> Unit>(
            { activePerson.failure = it },
            { illnesses.failure = it },
            { metrics.failure = it },
            { checkIns.failure = it },
        )
        for ((index, set) in sets.withIndex()) {
            for (error in errors) {
                set(error)
                val harness = harness()
                advanceUntilIdle()
                set(null)

                assertEquals(
                    IllnessesState(ScreenPhase.Error(IllnessesFailure.DidNotLoad)),
                    harness.state,
                    "source $index, $error",
                )
            }
        }
    }

    @Test
    fun aFailedLoadIsAnErrorAndRetryLoadsAgain() = runTest {
        val sam = person()
        val eczema = illness(sam, "Eczema")
        illnesses.failure = AppError.Storage
        val harness = harness()
        advanceUntilIdle()
        assertEquals(ScreenPhase.Error(IllnessesFailure.DidNotLoad), harness.state.phase)

        illnesses.failure = null
        harness.dispatch(IllnessesIntent.Retry)
        advanceUntilIdle()

        assertEquals(
            IllnessesState(ScreenPhase.Content(), active = listOf(row(eczema, TodayValue.NoEntry)), day = DEC_12),
            harness.state,
        )
    }

    /** A failed refresh keeps the illnesses and is the notice (MVI-02); "Try again" clears it and loads again. */
    @Test
    fun aFailedRetryKeepsTheIllnessesAndIsTheRefreshNoticeThenRetryClearsIt() = runTest {
        val sam = person()
        val eczema = illness(sam, "Eczema")
        val harness = harness()
        advanceUntilIdle()
        val shown =
            IllnessesState(ScreenPhase.Content(), active = listOf(row(eczema, TodayValue.NoEntry)), day = DEC_12)

        checkIns.failure = AppError.Storage
        harness.dispatch(IllnessesIntent.Retry)
        advanceUntilIdle()
        assertEquals(shown.copy(notice = IllnessesNotice.RefreshFailed), harness.state)

        checkIns.failure = null
        harness.dispatch(IllnessesIntent.Retry)
        advanceUntilIdle()
        assertEquals(shown, harness.state)
    }

    /** A refresh that fails while the list is shown, with no Retry: the illnesses stay and the notice says so. */
    @Test
    fun aFailureLaterInTheStreamKeepsTheIllnessesAndIsTheRefreshNotice() = runTest {
        val updates = MutableSharedFlow<Outcome<IllnessRows>>()
        val harness = harness(
            rowsOf(
                flow {
                    emit(Outcome.Success(shownRows))
                    emitAll(updates)
                },
            ),
        )
        advanceUntilIdle()
        assertEquals(shownState, harness.state)

        updates.emit(Outcome.Failure(AppError.Storage))
        advanceUntilIdle()

        assertEquals(shownState.copy(notice = IllnessesNotice.RefreshFailed), harness.state)
    }

    /** The Reducer decides the notice from the State the failure lands on, so no earlier read can be stale. */
    @Test
    fun aFailureStraightAfterTheIllnessesIsTheRefreshNotice() = runTest {
        val harness = harness(rowsOf(flowOf(Outcome.Success(shownRows), Outcome.Failure(AppError.Storage))))
        advanceUntilIdle()

        assertEquals(shownState.copy(notice = IllnessesNotice.RefreshFailed), harness.state)
    }

    /** A throw after content goes through the Store's `failureOutput`, and the user is still told (E5). */
    @Test
    fun rowsThatThrowAfterTheIllnessesKeepThemAndAreTheRefreshNotice() = runTest {
        val harness = harness(
            rowsOf(
                flow {
                    emit(Outcome.Success(shownRows))
                    error("rows")
                },
            ),
        )
        advanceUntilIdle()

        assertEquals(shownState.copy(notice = IllnessesNotice.RefreshFailed), harness.state)
        assertEquals(1, harness.failures.size)
    }

    private val shownRows = IllnessRows(
        active = listOf(IllnessRow("1", "Eczema", Accent.Olive, IdentityShape.Arch, TodayValue.NoEntry)),
        archived = emptyList(),
        day = DEC_12,
    )
    private val shownState = IllnessesState(ScreenPhase.Content(), active = shownRows.active, day = DEC_12)

    private fun rowsOf(rows: Flow<Outcome<IllnessRows>>) = object : IllnessRowsSource {
        override fun rows(): Flow<Outcome<IllnessRows>> = rows
    }

    @Test
    fun rowsThatThrowAreTheUnknownFailureAndTheStoreGoesOn() = runTest {
        val throwing = object : IllnessRowsSource {
            override fun rows(): Flow<Outcome<IllnessRows>> = flow { error("rows") }
        }
        val harness = harness(throwing)
        advanceUntilIdle()

        assertEquals(ScreenPhase.Error(ScreenError.Unexpected), harness.state.phase)
        assertEquals(1, harness.failures.size)
    }

    @Test
    fun openingAnActiveIllnessOpensItsDetailOnceForTwoTaps() = runTest {
        val sam = person()
        val eczema = illness(sam, "Eczema")
        val harness = harness()
        advanceUntilIdle()

        harness.dispatch(IllnessesIntent.Open(eczema.id))
        harness.dispatch(IllnessesIntent.Open(eczema.id))
        advanceUntilIdle()

        assertEquals(listOf(FakeIllnessesNavigation.Call.OpenIllness(eczema.id)), navigation.calls)
    }

    @Test
    fun openingAnArchivedIllnessOpensItReadOnly() = runTest {
        val sam = person()
        val asthma = illness(sam, "Asthma")
        illnesses.archive(asthma.id)
        val harness = harness()
        advanceUntilIdle()

        harness.dispatch(IllnessesIntent.Open(asthma.id))
        advanceUntilIdle()

        assertEquals(listOf(FakeIllnessesNavigation.Call.OpenArchived(asthma.id)), navigation.calls)
    }

    @Test
    fun openingAnIllnessThatIsNotShownIsTheGoneNoticeAndGoesNowhere() = runTest {
        val sam = person()
        val eczema = illness(sam, "Eczema")
        val harness = harness()
        advanceUntilIdle()

        harness.dispatch(IllnessesIntent.Open("gone"))
        advanceUntilIdle()

        assertEquals(emptyList(), navigation.calls)
        assertEquals(
            IllnessesState(
                ScreenPhase.Content(),
                active = listOf(row(eczema, TodayValue.NoEntry)),
                notice = IllnessesNotice.IllnessGone,
                day = DEC_12,
            ),
            harness.state,
        )
    }

    @Test
    fun dismissingTheNoticeClearsIt() = runTest {
        person().let { illness(it, "Eczema") }
        val harness = harness()
        advanceUntilIdle()
        harness.dispatch(IllnessesIntent.Open("gone"))
        advanceUntilIdle()

        harness.dispatch(IllnessesIntent.DismissNotice)
        advanceUntilIdle()

        assertEquals(null, harness.state.notice)
    }

    @Test
    fun addIllnessStartsAddingOnceForTwoTaps() = runTest {
        val harness = harness()
        advanceUntilIdle()

        harness.dispatch(IllnessesIntent.Add)
        harness.dispatch(IllnessesIntent.Add)
        advanceUntilIdle()

        assertEquals(listOf<FakeIllnessesNavigation.Call>(FakeIllnessesNavigation.Call.AddIllness), navigation.calls)
    }

    /** Each wish joins only the taps of one event: a later tap navigates again. */
    @Test
    fun aLaterTapNavigatesAgain() = runTest {
        val eczema = illness(person(), "Eczema")
        val harness = harness()
        advanceUntilIdle()

        harness.dispatch(IllnessesIntent.Open(eczema.id))
        advanceUntilIdle()
        harness.dispatch(IllnessesIntent.Add)
        advanceUntilIdle()
        harness.dispatch(IllnessesIntent.Open(eczema.id))
        advanceUntilIdle()

        assertEquals(
            listOf(
                FakeIllnessesNavigation.Call.OpenIllness(eczema.id),
                FakeIllnessesNavigation.Call.AddIllness,
                FakeIllnessesNavigation.Call.OpenIllness(eczema.id),
            ),
            navigation.calls,
        )
    }

    /** The highlight follows the detail navigation has open, and its closing (ADR 0010, decision 1). */
    @Test
    fun theOpenIllnessFollowsNavigationAndIsObservedOnce() = runTest {
        navigation.openIllness.value = "3"
        val harness = harness()
        advanceUntilIdle()
        assertEquals("3", harness.state.openIllnessId)

        harness.dispatch(IllnessesIntent.ObserveOpenIllness)
        harness.dispatch(IllnessesIntent.Retry)
        navigation.openIllness.value = null
        advanceUntilIdle()

        assertEquals(null, harness.state.openIllnessId)
        assertEquals(1, navigation.openIllnessSubscriptions)
    }

    private companion object {
        val ITCH = MetricDetails(MetricType.Scale, "Itch", required = true, MetricDirection.Lower, unit = null)
        val SLEEP_LOST = MetricDetails(MetricType.YesNo, "Sleep lost", required = true, MetricDirection.None, null)
    }
}

private fun <T> Outcome<T>.value(): T = when (this) {
    is Outcome.Success -> value
    is Outcome.Failure -> error("expected a success, got $error")
}

/** 2026-12-12, the test clock's day, in days since 1970-01-01. */
private const val DEC_12 = 20_799L

/** What a save stored; fails the test on a failure or a refused name. */
private fun <T> Outcome<MetricSave<T>>.saved(): T = when (val result = value()) {
    is MetricSave.Saved -> result.value
    is MetricSave.NameTaken -> error("expected a save, got $result")
}
