package com.raddware.flaremap.feature.onboarding.impl

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.illnesses.IllnessDetails
import com.raddware.flaremap.core.data.illnesses.MetricDetails
import com.raddware.flaremap.core.data.illnesses.MetricDirection
import com.raddware.flaremap.core.data.illnesses.MetricType
import com.raddware.flaremap.core.data.onboarding.OnboardingStep
import com.raddware.flaremap.core.data.onboarding.StartPoint
import com.raddware.flaremap.core.data.people.Person
import com.raddware.flaremap.core.data.people.PersonDetails
import com.raddware.flaremap.core.data.people.Relation
import com.raddware.flaremap.core.logging.LogTag
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import com.raddware.flaremap.core.mvi.Output
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.core.mvi.StoreLogic
import com.raddware.flaremap.core.testing.FakeActivePerson
import com.raddware.flaremap.core.testing.FakeIllnessRepository
import com.raddware.flaremap.core.testing.FakeMetricRepository
import com.raddware.flaremap.core.testing.FakeOnboardingProgress
import com.raddware.flaremap.core.testing.FakePersonRepository
import com.raddware.flaremap.core.testing.FakeSettingsStore
import com.raddware.flaremap.core.testing.RecordingLogger
import com.raddware.flaremap.core.testing.StoreHarness
import com.raddware.flaremap.core.toast.Toast
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

private val ITCH = MetricDetails(MetricType.Scale, "Itch", required = true, MetricDirection.Lower, unit = null)

/** Onboarding's Processor, Reducer and policy on a real Store (StoreHarness), with the data fakes (ADR 0014). */
class OnboardingProcessorTest {
    private val people = FakePersonRepository()
    private val settings = FakeSettingsStore()
    private val progress = FakeOnboardingProgress(people, settings)
    private val illnesses = FakeIllnessRepository(people = people)
    private val metrics = FakeMetricRepository(illnesses)
    private val logger = RecordingLogger()
    private val navigation = FakeOnboardingNavigation()
    private val toaster = RecordingToaster()
    private val toasts = OnboardingToasts(toaster)

    private fun processor() = OnboardingProcessor(
        OnboardingWork(progress, FakeActivePerson(people), illnesses, metrics, logger),
        navigation,
        toasts,
    )

    private fun TestScope.harness() = StoreHarness(
        this,
        OnboardingState(),
        StoreLogic(
            processor(),
            OnboardingReducer,
            ::onboardingPolicy,
        ),
        startIntents = listOf<OnboardingIntent>(OnboardingIntent.Load),
    )

    private suspend fun sam(): Person {
        val made = people.create(PersonDetails("Sam", Accent.Blue, IdentityShape.Square, Relation.Me))
        return assertIs<Outcome.Success<Person>>(made).value
    }

    /** A person stopped at [step]. */
    private suspend fun stoppedAt(step: OnboardingStep): Person {
        val person = sam()
        assertEquals(Outcome.Success(Unit), progress.moveTo(step))
        return person
    }

    private suspend fun illness(person: Person, withMetric: Boolean) {
        val details = IllnessDetails(if (withMetric) "Eczema" else "Sinusitis", Accent.Olive, IdentityShape.Square)
        illnesses.create(person.id, details, metrics = if (withMetric) listOf(ITCH) else emptyList())
    }

    /** Where the app would start now, which names the stored step. */
    private suspend fun stored(): StartPoint =
        assertIs<Outcome.Success<StartPoint>>(progress.observeStart().first()).value

    private fun shown(step: OnboardingStep, showsMetrics: Boolean = false) =
        OnboardingState(phase = ScreenPhase.Content(), step = step, showsMetrics = showsMetrics)

    @Test
    fun withNobodyItStartsAtTheNameStep() = runTest {
        val store = harness()
        advanceUntilIdle()

        assertEquals(shown(OnboardingStep.Name), store.state)
    }

    @Test
    fun itStartsAtTheStoredStepWithWhatDecidesTheMetricsStep() = runTest {
        illness(stoppedAt(OnboardingStep.Trackers), withMetric = true)
        val store = harness()
        advanceUntilIdle()

        assertEquals(shown(OnboardingStep.Trackers, showsMetrics = true), store.state)
    }

    /** A stored metrics step whose illnesses lost their metrics shows the trackers step, and stores nothing. */
    @Test
    fun aStoredMetricsStepWithNothingToConfirmShowsTheTrackersStep() = runTest {
        illness(stoppedAt(OnboardingStep.Metrics), withMetric = false)
        val store = harness()
        advanceUntilIdle()

        assertEquals(shown(OnboardingStep.Trackers), store.state)
        assertEquals(StartPoint.Onboarding(OnboardingStep.Metrics, nobody = false), stored())
    }

    /** ADR 0014, decision 4: the Store ended between `finish()` and the leave; a new one leaves and opens nothing. */
    @Test
    fun withOnboardingAlreadyFinishedItLeavesWithNoIllness() = runTest {
        sam()
        val store = harness()
        advanceUntilIdle()

        assertEquals(listOf<String?>(null), navigation.finished)
        assertTrue(store.state.isLeaving)
        assertEquals(ScreenPhase.Loading, store.state.phase)
    }

    @Test
    fun aStartThatCannotBeReadIsItsOwnFailureAndTryAgainReadsAgain() = runTest {
        stoppedAt(OnboardingStep.Illnesses)
        progress.readFailure = AppError.Storage
        val store = harness()
        advanceUntilIdle()
        assertEquals(ScreenPhase.Error(OnboardingFailure.DidNotLoad), store.state.phase)

        progress.readFailure = null
        store.dispatch(OnboardingIntent.Retry)
        advanceUntilIdle()

        assertEquals(shown(OnboardingStep.Illnesses), store.state)
    }

    @Test
    fun nextStoresTheStepAfterAndThenShowsIt() = runTest {
        stoppedAt(OnboardingStep.Trackers)
        val store = harness()
        advanceUntilIdle()

        store.dispatch(OnboardingIntent.Next(OnboardingStep.Trackers))
        advanceUntilIdle()

        assertEquals(shown(OnboardingStep.WorkDays), store.state)
        assertEquals(StartPoint.Onboarding(OnboardingStep.WorkDays, nobody = false), stored())
    }

    /** One key for "Next", "Skip" and Back: a double tap moves one step. */
    @Test
    fun aDoubleTapMovesOneStep() = runTest {
        stoppedAt(OnboardingStep.Trackers)
        val store = harness()
        advanceUntilIdle()

        store.dispatch(OnboardingIntent.Next(OnboardingStep.Trackers))
        store.dispatch(OnboardingIntent.Next(OnboardingStep.Trackers))
        store.dispatch(OnboardingIntent.Back(OnboardingStep.Trackers))
        advanceUntilIdle()
        store.dispatch(OnboardingIntent.Next(OnboardingStep.Trackers))
        advanceUntilIdle()

        assertEquals(shown(OnboardingStep.WorkDays), store.state)
        assertEquals(StartPoint.Onboarding(OnboardingStep.WorkDays, nobody = false), stored())
    }

    /** S1012: Back and "Next" tapped while the last step finishes are dropped; onboarding is finished and left once. */
    @Test
    fun whatIsTappedWhileTheLastStepFinishesIsDropped() = runTest {
        stoppedAt(OnboardingStep.Reminder)
        val store = harness()
        advanceUntilIdle()
        val writes = settings.writes.size
        val gate = CompletableDeferred<Unit>()
        progress.writeGate = gate

        store.dispatch(OnboardingIntent.Next(OnboardingStep.Reminder))
        runCurrent()
        store.dispatch(OnboardingIntent.Back(OnboardingStep.Reminder))
        store.dispatch(OnboardingIntent.Next(OnboardingStep.Reminder))
        runCurrent()
        assertTrue(store.state.isMoving)
        gate.complete(Unit)
        advanceUntilIdle()

        assertEquals(StartPoint.App, stored())
        assertEquals(writes + 1, settings.writes.size)
        assertEquals(listOf<String?>(null), navigation.finished)
    }

    /** S1012: the same while a step stores: one step is stored and shown. */
    @Test
    fun whatIsTappedWhileAStepStoresIsDropped() = runTest {
        stoppedAt(OnboardingStep.Trackers)
        val store = harness()
        advanceUntilIdle()
        val writes = settings.writes.size
        val gate = CompletableDeferred<Unit>()
        progress.writeGate = gate

        store.dispatch(OnboardingIntent.Next(OnboardingStep.Trackers))
        runCurrent()
        store.dispatch(OnboardingIntent.Back(OnboardingStep.Trackers))
        store.dispatch(OnboardingIntent.Skip(OnboardingStep.Trackers))
        runCurrent()
        gate.complete(Unit)
        advanceUntilIdle()

        assertEquals(shown(OnboardingStep.WorkDays), store.state)
        assertEquals(StartPoint.Onboarding(OnboardingStep.WorkDays, nobody = false), stored())
        assertEquals(writes + 1, settings.writes.size)
    }

    /** S1012: a second "Next" during a write that fails is dropped, not a second try: one toast. */
    @Test
    fun aDoubleTapOnAStepThatDoesNotStoreSendsOneToast() = runTest {
        stoppedAt(OnboardingStep.Trackers)
        val store = harness()
        advanceUntilIdle()
        val gate = CompletableDeferred<Unit>()
        progress.writeGate = gate
        progress.writeFailure = AppError.Storage

        store.dispatch(OnboardingIntent.Next(OnboardingStep.Trackers))
        runCurrent()
        store.dispatch(OnboardingIntent.Next(OnboardingStep.Trackers))
        runCurrent()
        gate.complete(Unit)
        advanceUntilIdle()

        assertEquals(shown(OnboardingStep.Trackers), store.state)
        assertEquals(1, toaster.shown.size)
    }

    /**
     * S1012: a "Next" while Back stores is dropped like any tap during a write, so the step stored is the step shown,
     * however slow Back's write is.
     */
    @Test
    fun aNextWhileBackStoresIsDroppedAndTheStepStoredIsTheStepShown() = runTest {
        stoppedAt(OnboardingStep.WorkDays)
        val store = harness()
        advanceUntilIdle()
        val gate = CompletableDeferred<Unit>()
        progress.writeGate = gate

        store.dispatch(OnboardingIntent.Back(OnboardingStep.WorkDays))
        runCurrent()
        assertEquals(shown(OnboardingStep.Trackers), store.state)
        // Only Back's write waits; a "Next" run beside it would store first and then be overwritten.
        progress.writeGate = null
        store.dispatch(OnboardingIntent.Next(OnboardingStep.Trackers))
        runCurrent()
        gate.complete(Unit)
        advanceUntilIdle()

        assertEquals(shown(OnboardingStep.Trackers), store.state)
        assertEquals(StartPoint.Onboarding(OnboardingStep.Trackers, nobody = false), stored())
    }

    /** A "Next" or "Skip" that throws despite MVI-07 keeps the step with the same toast as a failed write. */
    @Test
    fun anUnexpectedFailureOfAStepKeepsItWithTheSameToast() = runTest {
        val output = processor().failureOutput(OnboardingIntent.Skip(OnboardingStep.Trackers), IllegalStateException())

        assertEquals(Output.Partial(OnboardingPartial.MoveFailed), output)
        assertEquals(OnboardingMessage.DidNotSave, assertIs<Toast.Error>(toaster.shown.single()).message)
        toaster.action()?.onAction?.invoke()
        assertEquals(OnboardingIntent.Skip(OnboardingStep.Trackers), toasts.retries.first())
    }

    /** A failed write keeps the step; the toast's "Try again" sends the same "Next", which then moves (UI-12). */
    @Test
    fun aStepThatDidNotStoreStaysWithAToastWhoseTryAgainMovesOn() = runTest {
        stoppedAt(OnboardingStep.Trackers)
        val store = harness()
        advanceUntilIdle()
        progress.writeFailure = AppError.Storage

        store.dispatch(OnboardingIntent.Next(OnboardingStep.Trackers))
        advanceUntilIdle()

        assertEquals(shown(OnboardingStep.Trackers), store.state)
        assertEquals(StartPoint.Onboarding(OnboardingStep.Trackers, nobody = false), stored())
        assertEquals(OnboardingMessage.DidNotSave, assertIs<Toast.Error>(toaster.shown.single()).message)

        progress.writeFailure = null
        assertEquals(OnboardingMessage.TryAgain, toaster.action()?.label)
        toaster.action()?.onAction?.invoke()
        store.dispatch(assertIs<OnboardingIntent.Next>(toasts.retries.first()))
        advanceUntilIdle()

        assertEquals(shown(OnboardingStep.WorkDays), store.state)
    }

    /** S927: after the illnesses step the stored illnesses decide, for "Next" and for "Skip", and the count follows. */
    @Test
    fun afterTheIllnessesStepTheStoredIllnessesDecideWhetherTheMetricsStepFollows() = runTest {
        val person = stoppedAt(OnboardingStep.Illnesses)
        val store = harness()
        advanceUntilIdle()

        store.dispatch(OnboardingIntent.Skip(OnboardingStep.Illnesses))
        advanceUntilIdle()
        assertEquals(shown(OnboardingStep.Trackers), store.state)
        assertEquals(StartPoint.Onboarding(OnboardingStep.Trackers, nobody = false), stored())

        store.dispatch(OnboardingIntent.Back(OnboardingStep.Trackers))
        advanceUntilIdle()
        assertEquals(shown(OnboardingStep.Illnesses), store.state)
        illness(person, withMetric = true)

        store.dispatch(OnboardingIntent.Next(OnboardingStep.Illnesses))
        advanceUntilIdle()
        assertEquals(shown(OnboardingStep.Metrics, showsMetrics = true), store.state)
        assertEquals(StartPoint.Onboarding(OnboardingStep.Metrics, nobody = false), stored())
    }

    /** Back writes only the step it shows; a failed write still goes back and is logged (decision 2). */
    @Test
    fun backShowsTheStepBeforeAndStoresItAndAFailedWriteIsLogged() = runTest {
        stoppedAt(OnboardingStep.WorkDays)
        val store = harness()
        advanceUntilIdle()

        store.dispatch(OnboardingIntent.Back(OnboardingStep.WorkDays))
        advanceUntilIdle()
        assertEquals(shown(OnboardingStep.Trackers), store.state)
        assertEquals(StartPoint.Onboarding(OnboardingStep.Trackers, nobody = false), stored())
        assertEquals(emptyList(), logger.entries)

        progress.writeFailure = AppError.Storage
        store.dispatch(OnboardingIntent.Back(OnboardingStep.Trackers))
        advanceUntilIdle()
        assertEquals(shown(OnboardingStep.Illnesses), store.state)
        assertEquals(
            listOf(RecordingLogger.Entry(RecordingLogger.Level.Warn, LogTag.Data, OnboardingEvent.BackNotStored)),
            logger.entries,
        )
    }

    @Test
    fun theFirstStepHasNoBack() = runTest {
        val store = harness()
        advanceUntilIdle()

        store.dispatch(OnboardingIntent.Back(OnboardingStep.Name))
        advanceUntilIdle()

        assertEquals(shown(OnboardingStep.Name), store.state)
        assertEquals(StartPoint.Onboarding(OnboardingStep.Name, nobody = true), stored())
    }

    /** An intent made for a step no longer shown, such as a late "Try again", does nothing. */
    @Test
    fun anIntentForAnotherStepDoesNothing() = runTest {
        stoppedAt(OnboardingStep.Trackers)
        val store = harness()
        advanceUntilIdle()

        store.dispatch(OnboardingIntent.Next(OnboardingStep.Name))
        store.dispatch(OnboardingIntent.Skip(OnboardingStep.Illnesses))
        advanceUntilIdle()

        assertEquals(shown(OnboardingStep.Trackers), store.state)
        assertEquals(StartPoint.Onboarding(OnboardingStep.Trackers, nobody = false), stored())
    }

    /** The last step finishes onboarding, then leaves; after that no step changes. */
    @Test
    fun theLastStepFinishesThenLeavesAndNothingMovesAfter() = runTest {
        stoppedAt(OnboardingStep.Reminder)
        val store = harness()
        advanceUntilIdle()

        store.dispatch(OnboardingIntent.Next(OnboardingStep.Reminder))
        advanceUntilIdle()
        store.dispatch(OnboardingIntent.Back(OnboardingStep.Reminder))
        store.dispatch(OnboardingIntent.Skip(OnboardingStep.Reminder))
        advanceUntilIdle()

        assertEquals(StartPoint.App, stored())
        assertEquals(listOf<String?>(null), navigation.finished)
        assertEquals(OnboardingStep.Reminder, store.state.step)
        assertTrue(store.state.isLeaving)
    }

    /** "Finish" did not store: the last step stays, with the toast, and nothing leaves. */
    @Test
    fun aFinishThatDidNotStoreDoesNotLeave() = runTest {
        stoppedAt(OnboardingStep.Reminder)
        val store = harness()
        advanceUntilIdle()
        progress.writeFailure = AppError.Storage

        store.dispatch(OnboardingIntent.Next(OnboardingStep.Reminder))
        advanceUntilIdle()

        assertEquals(shown(OnboardingStep.Reminder), store.state)
        assertEquals(emptyList(), navigation.finished)
        assertEquals(1, toaster.shown.size)
    }
}
