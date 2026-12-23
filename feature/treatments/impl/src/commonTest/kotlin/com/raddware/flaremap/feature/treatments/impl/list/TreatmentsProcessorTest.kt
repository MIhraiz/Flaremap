package com.raddware.flaremap.feature.treatments.impl.list

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.checkin.LocalToday
import com.raddware.flaremap.core.data.illnesses.Illness
import com.raddware.flaremap.core.data.illnesses.IllnessDetails
import com.raddware.flaremap.core.data.illnesses.MetricSave
import com.raddware.flaremap.core.data.people.PersonDetails
import com.raddware.flaremap.core.data.people.Relation
import com.raddware.flaremap.core.data.sleep.Weekday
import com.raddware.flaremap.core.data.treatments.TreatmentDetails
import com.raddware.flaremap.core.data.treatments.TreatmentKind
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.core.mvi.StoreLogic
import com.raddware.flaremap.core.testing.FakeActivePerson
import com.raddware.flaremap.core.testing.FakeIllnessRepository
import com.raddware.flaremap.core.testing.FakePersonRepository
import com.raddware.flaremap.core.testing.FakeTreatmentRepository
import com.raddware.flaremap.core.testing.StoreHarness
import com.raddware.flaremap.core.testing.TestClock
import com.raddware.flaremap.feature.treatments.impl.FakeTreatmentsNavigation
import com.raddware.flaremap.feature.treatments.impl.FakeTreatmentsNavigation.Call
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Instant

/** The list's Processor, Reducer and policy on a real Store, reading the repository fakes through the rows source. */
@OptIn(ExperimentalCoroutinesApi::class)
class TreatmentsProcessorTest {
    private val clock = TestClock(Instant.parse("2026-12-23T10:00:00Z"))
    private val people = FakePersonRepository(clock = clock)
    private val activePerson = FakeActivePerson(people)
    private val illnesses = FakeIllnessRepository(clock = clock)
    private val treatments = FakeTreatmentRepository(clock)
    private val navigation = FakeTreatmentsNavigation()
    private val day = MutableStateFlow<Long?>(TODAY)
    private val source = RepositoryTreatmentRowsSource(
        activePerson,
        treatments,
        illnesses,
        object : LocalToday {
            override fun days(): Flow<Long?> = day
        },
    )

    private fun TestScope.harness() = StoreHarness(
        this,
        TreatmentsState(),
        StoreLogic(TreatmentsProcessor(source, navigation), TreatmentsReducer, ::treatmentsPolicy),
        startIntents = listOf(TreatmentsIntent.Load, TreatmentsIntent.ObserveOpenTreatment),
    )

    private suspend fun person(): String =
        people.create(PersonDetails("Sam", Accent.Blue, IdentityShape.Square, Relation.Me)).value().id

    /** A daily 8:00 med in use for ten days, as [change] leaves it. */
    private suspend fun treatment(
        personId: String,
        name: String,
        change: TreatmentDetails.() -> TreatmentDetails = { this },
    ): String {
        val daily = TreatmentDetails(
            name = name,
            kind = TreatmentKind.Med,
            times = listOf(480),
            weekdays = Weekday.entries.toSet(),
            startDay = TODAY - 10,
        )
        return treatments.create(personId, daily.change()).value().id
    }

    @Test
    fun nobodyAndNoTreatmentAreBothEmpty() = runTest {
        val harness = harness()
        advanceUntilIdle()
        assertEquals(ScreenPhase.Empty, harness.state.phase)

        person()
        advanceUntilIdle()
        assertEquals(ScreenPhase.Empty, harness.state.phase)
        harness.cancel()
    }

    @Test
    fun rowsSayWhatIsStoppedWhatCanBeLoggedAndWhichIllnessesAreLinked() = runTest {
        val sam = person()
        val details = IllnessDetails("Eczema", Accent.Olive, IdentityShape.Arch)
        val eczemaId = assertIs<MetricSave.Saved<Illness>>(illnesses.create(sam, details, emptyList()).value()).value.id
        treatment(sam, "Antihistamine") { copy(asNeeded = true, illnessIds = listOf(eczemaId)) }
        treatment(sam, "Balm") { copy(stopDay = TODAY - 1) }
        treatment(sam, "Cream") { copy(stopDay = TODAY) }
        treatment(sam, "Drops") { copy(asNeeded = true, stopDay = TODAY - 1) }
        treatment(sam, "Elixir") { copy(asNeeded = true, startDay = TODAY + 1) }

        val harness = harness()
        advanceUntilIdle()

        val rows = harness.state.treatments
        assertEquals(listOf("Antihistamine", "Balm", "Cream", "Drops", "Elixir"), rows.map { it.name })
        assertEquals(listOf(false, true, false, true, false), rows.map { it.stopped })
        assertEquals(listOf(true, false, false, false, false), rows.map { it.canLog })
        assertEquals(listOf(LinkedIllness("Eczema", Accent.Olive, IdentityShape.Arch)), rows.first().illnesses)
        assertEquals(emptyList(), rows[1].illnesses)
        harness.cancel()
    }

    @Test
    fun aNewDayStopsATreatmentThatEndedTheDayBefore() = runTest {
        treatment(person(), "Cream") { copy(stopDay = TODAY) }
        val harness = harness()
        advanceUntilIdle()

        day.value = TODAY + 1
        advanceUntilIdle()

        assertEquals(listOf(true), harness.state.treatments.map { it.stopped })
        harness.cancel()
    }

    @Test
    fun aFailedLoadIsTheListsOwnErrorAndRetryLoads() = runTest {
        treatment(person(), "Cream")
        treatments.failure = AppError.Storage
        val harness = harness()
        advanceUntilIdle()
        assertEquals(ScreenPhase.Error(TreatmentsFailure.DidNotLoad), harness.state.phase)

        treatments.failure = null
        harness.dispatch(TreatmentsIntent.Retry)
        advanceUntilIdle()

        assertEquals(ScreenPhase.Content(), harness.state.phase)
        harness.cancel()
    }

    @Test
    fun aFailedRefreshKeepsTheRowsAndItsNoticeGoesOnRetry() = runTest {
        treatment(person(), "Cream")
        val harness = harness()
        advanceUntilIdle()

        treatments.failure = AppError.Storage
        harness.dispatch(TreatmentsIntent.Retry)
        advanceUntilIdle()
        assertEquals(TreatmentsNotice.RefreshFailed, harness.state.notice)
        assertEquals(1, harness.state.treatments.size)

        treatments.failure = null
        harness.dispatch(TreatmentsIntent.Retry)
        advanceUntilIdle()
        assertEquals(null, harness.state.notice)
        harness.cancel()
    }

    @Test
    fun tapsGoWhereTheyAsk() = runTest {
        val sam = person()
        val cream = treatment(sam, "Cream")
        val pill = treatment(sam, "Pill") { copy(asNeeded = true) }
        val harness = harness()
        advanceUntilIdle()

        harness.dispatch(TreatmentsIntent.Open(cream))
        harness.dispatch(TreatmentsIntent.LogUse(pill))
        harness.dispatch(TreatmentsIntent.Add)
        harness.dispatch(TreatmentsIntent.Back)
        advanceUntilIdle()

        assertEquals(
            listOf(Call.OpenTreatment(cream), Call.OpenAsNeeded(pill), Call.AddTreatment, Call.CloseTreatments),
            navigation.calls,
        )
        harness.cancel()
    }

    /** UI-16: the row is still listed, so it is not "removed"; it says why no log opens. */
    @Test
    fun aUseOfATreatmentStoppedSinceTheListWasDrawnSaysItIsNotInUse() = runTest {
        val pill = treatment(person(), "Pill") { copy(asNeeded = true, stopDay = TODAY) }
        val harness = harness()
        advanceUntilIdle()

        day.value = TODAY + 1
        advanceUntilIdle()
        harness.dispatch(TreatmentsIntent.LogUse(pill))
        advanceUntilIdle()

        assertEquals(emptyList(), navigation.calls)
        assertEquals(TreatmentsNotice.NotInUse, harness.state.notice)
        harness.cancel()
    }

    @Test
    fun tappingARemovedTreatmentSaysSoAndTheNoticeClears() = runTest {
        person()
        val harness = harness()
        advanceUntilIdle()

        listOf(TreatmentsIntent.Open("gone"), TreatmentsIntent.LogUse("gone")).forEach { tap ->
            harness.dispatch(tap)
            advanceUntilIdle()
            assertEquals(TreatmentsNotice.TreatmentGone, harness.state.notice)

            harness.dispatch(TreatmentsIntent.DismissNotice)
            advanceUntilIdle()
            assertEquals(null, harness.state.notice)
        }
        assertEquals(emptyList(), navigation.calls)
        harness.cancel()
    }

    @Test
    fun theOpenTreatmentIsFollowed() = runTest {
        val harness = harness()

        navigation.openTreatment.value = "t9"
        advanceUntilIdle()

        assertEquals("t9", harness.state.openTreatmentId)
        harness.cancel()
    }

    private fun <T> Outcome<T>.value(): T = (this as Outcome.Success).value

    private companion object {
        /** 2026-12-23, in days since 1970-01-01. */
        const val TODAY = 20810L
    }
}
