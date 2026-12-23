package com.raddware.flaremap.feature.treatments.impl.asneeded

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.ApplicationScope
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.people.PersonDetails
import com.raddware.flaremap.core.data.people.Relation
import com.raddware.flaremap.core.data.treatments.TreatmentDetails
import com.raddware.flaremap.core.data.treatments.TreatmentKind
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.core.mvi.StoreLogic
import com.raddware.flaremap.core.testing.FakeActivePerson
import com.raddware.flaremap.core.testing.FakePersonRepository
import com.raddware.flaremap.core.testing.FakeTimeZoneSource
import com.raddware.flaremap.core.testing.FakeTreatmentRepository
import com.raddware.flaremap.core.testing.StoreHarness
import com.raddware.flaremap.core.testing.TestAppDispatchers
import com.raddware.flaremap.core.testing.TestClock
import com.raddware.flaremap.core.toast.Toast
import com.raddware.flaremap.feature.treatments.api.AsNeededRoute
import com.raddware.flaremap.feature.treatments.impl.FakeTreatmentsNavigation
import com.raddware.flaremap.feature.treatments.impl.FakeTreatmentsNavigation.Call
import com.raddware.flaremap.feature.treatments.impl.RecordingToaster
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Instant

/** The log's Processor, Reducer and policy on a real Store, on the repository fakes and the fake navigation. */
@OptIn(ExperimentalCoroutinesApi::class)
class AsNeededProcessorTest {
    private val clock = TestClock(Instant.parse("2026-12-23T10:00:00Z"))
    private val zones = FakeTimeZoneSource("UTC")
    private val people = FakePersonRepository(clock = clock)
    private val activePerson = FakeActivePerson(people)
    private val treatments = FakeTreatmentRepository(clock)
    private val navigation = FakeTreatmentsNavigation()
    private val toaster = RecordingToaster()

    private fun TestScope.harness(id: String): StoreHarness<AsNeededState, AsNeededIntent, AsNeededPartial, Nothing> {
        val application = ApplicationScope(CoroutineScope(SupervisorJob() + StandardTestDispatcher(testScheduler))) {}
        val saves = UseSaves(treatments, application, TestAppDispatchers(testScheduler), toaster)
        val log = UseLog(treatments, clock, zones, saves)
        val route = AsNeededRoute(id, opening = 4)
        return StoreHarness(
            this,
            AsNeededState(),
            StoreLogic(AsNeededProcessor(route, activePerson, log, navigation), AsNeededReducer, ::asNeededPolicy),
            startIntents = listOf(AsNeededIntent.Load),
        )
    }

    private suspend fun pill(): String {
        val sam = people.create(PersonDetails("Sam", Accent.Blue, IdentityShape.Square, Relation.Me)).value().id
        val details = TreatmentDetails("Pill", TreatmentKind.Med, asNeeded = true, startDay = TODAY - 1)
        return treatments.create(sam, details).value().id
    }

    @Test
    fun aUseIsLoggedNowWithItsReasonAndTheLogCloses() = runTest {
        val id = pill()
        val harness = harness(id)
        advanceUntilIdle()
        assertEquals("Pill", harness.state.name)

        harness.dispatch(AsNeededIntent.ReasonChanged("  Itch "))
        advanceUntilIdle()
        harness.dispatch(AsNeededIntent.Save)
        harness.dispatch(AsNeededIntent.Save)
        advanceUntilIdle()

        val dose = treatments.doses.single()
        assertEquals(clock.now, dose.markedAt)
        assertEquals("UTC", dose.zoneId)
        assertEquals("Itch", dose.reason)
        assertEquals(listOf<Call>(Call.CloseAsNeeded(4)), navigation.calls)
        assertEquals(UseMessage.Logged, assertIs<Toast.Undo>(toaster.shown.single()).message)
        harness.cancel()
    }

    @Test
    fun undoRemovesTheUse() = runTest {
        val harness = harness(pill())
        advanceUntilIdle()
        harness.dispatch(AsNeededIntent.Save)
        advanceUntilIdle()

        assertIs<Toast.Undo>(toaster.shown.single()).onUndo()
        advanceUntilIdle()

        assertEquals(emptyList(), treatments.doses)
        assertEquals(1, toaster.shown.size)
        harness.cancel()
    }

    @Test
    fun aFailedUndoSaysSoAndCanBeTriedAgain() = runTest {
        val harness = harness(pill())
        advanceUntilIdle()
        harness.dispatch(AsNeededIntent.Save)
        advanceUntilIdle()

        treatments.failure = AppError.Storage
        assertIs<Toast.Undo>(toaster.shown.single()).onUndo()
        advanceUntilIdle()
        val failed = assertIs<Toast.Error>(toaster.shown.last())
        assertEquals(UseMessage.NotRemoved, failed.message)

        treatments.failure = null
        failed.action?.onAction?.invoke()
        advanceUntilIdle()
        assertEquals(emptyList(), treatments.doses)
        harness.cancel()
    }

    @Test
    fun aFailedSaveKeepsTheReasonAndSaysSo() = runTest {
        val harness = harness(pill())
        advanceUntilIdle()
        harness.dispatch(AsNeededIntent.ReasonChanged("Itch"))
        advanceUntilIdle()
        treatments.failure = AppError.Storage

        harness.dispatch(AsNeededIntent.Save)
        advanceUntilIdle()

        assertEquals("Itch", harness.state.reason)
        assertEquals(AsNeededError.SaveFailed, harness.state.error)
        assertEquals(false, harness.state.saving)
        assertEquals(emptyList(), navigation.calls)
        assertEquals(emptyList(), toaster.shown)
        harness.cancel()
    }

    @Test
    fun eachRefusalOfASaveHasItsOwnOutcome() = runTest {
        val harness = harness(pill())
        advanceUntilIdle()

        harness.dispatch(AsNeededIntent.ReasonChanged("x".repeat(201)))
        advanceUntilIdle()
        harness.dispatch(AsNeededIntent.Save)
        advanceUntilIdle()
        assertEquals(AsNeededError.ReasonTooLong, harness.state.error)

        harness.dispatch(AsNeededIntent.ReasonChanged(""))
        advanceUntilIdle()
        treatments.failure = AppError.Invalid
        harness.dispatch(AsNeededIntent.Save)
        advanceUntilIdle()
        assertEquals(AsNeededError.NotInUse, harness.state.error)

        treatments.failure = AppError.NotFound
        harness.dispatch(AsNeededIntent.Save)
        advanceUntilIdle()
        assertEquals(ScreenPhase.Error(AsNeededFailure.Removed), harness.state.phase)
        assertEquals(emptyList(), treatments.doses)
        harness.cancel()
    }

    @Test
    fun aFailedLoadIsItsOwnErrorAndTryAgainLoads() = runTest {
        val id = pill()
        treatments.failure = AppError.Storage
        val harness = harness(id)
        advanceUntilIdle()
        assertEquals(ScreenPhase.Error(AsNeededFailure.DidNotLoad), harness.state.phase)

        treatments.failure = null
        harness.dispatch(AsNeededIntent.Load)
        advanceUntilIdle()

        assertEquals(ScreenPhase.Content(), harness.state.phase)
        harness.cancel()
    }

    @Test
    fun aDeletedTreatmentIsRemoved() = runTest {
        val id = pill()
        val harness = harness(id)
        advanceUntilIdle()

        treatments.delete(id)
        advanceUntilIdle()

        assertEquals(ScreenPhase.Error(AsNeededFailure.Removed), harness.state.phase)
        harness.cancel()
    }

    @Test
    fun leavingAsksOnlyWhenSomethingWasTyped() = runTest {
        val harness = harness(pill())
        advanceUntilIdle()

        harness.dispatch(AsNeededIntent.Back(pendingInput = true))
        advanceUntilIdle()
        assertEquals(true, harness.state.confirmDiscard)

        harness.dispatch(AsNeededIntent.DismissConfirm)
        harness.dispatch(AsNeededIntent.ReasonChanged("Itch"))
        advanceUntilIdle()
        assertEquals(false, harness.state.confirmDiscard)

        harness.dispatch(AsNeededIntent.Back())
        advanceUntilIdle()
        assertEquals(true, harness.state.confirmDiscard)
        assertEquals(emptyList(), navigation.calls)

        harness.dispatch(AsNeededIntent.ConfirmDiscard)
        advanceUntilIdle()
        assertEquals(listOf<Call>(Call.CloseAsNeeded(4)), navigation.calls)
        harness.cancel()
    }

    /** Covered, the log stays a while after it asked to leave, and takes nothing more. */
    @Test
    fun aLogThatHasLeftSavesAndLeavesNoMore() = runTest {
        val harness = harness(pill())
        advanceUntilIdle()

        harness.dispatch(AsNeededIntent.Back())
        advanceUntilIdle()
        harness.dispatch(AsNeededIntent.ReasonChanged("Itch"))
        advanceUntilIdle()
        harness.dispatch(AsNeededIntent.Save)
        harness.dispatch(AsNeededIntent.ConfirmDiscard)
        advanceUntilIdle()

        assertEquals("", harness.state.reason)
        assertEquals(emptyList(), treatments.doses)
        assertEquals(listOf<Call>(Call.CloseAsNeeded(4)), navigation.calls)
        harness.cancel()
    }

    @Test
    fun leavingWaitsWhileSaving() {
        val saving = AsNeededState(ScreenPhase.Content(), saving = true)

        assertEquals(AsNeededBack.Wait, saving.backAction(pendingInput = false))
    }

    private fun <T> Outcome<T>.value(): T = (this as Outcome.Success).value

    private companion object {
        /** 2026-12-23, in days since 1970-01-01. */
        const val TODAY = 20810L
    }
}
