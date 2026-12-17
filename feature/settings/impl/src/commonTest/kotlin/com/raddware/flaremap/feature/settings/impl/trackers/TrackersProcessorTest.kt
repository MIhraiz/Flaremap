package com.raddware.flaremap.feature.settings.impl.trackers

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.UnitKey
import com.raddware.flaremap.core.data.people.Person
import com.raddware.flaremap.core.data.people.PersonDetails
import com.raddware.flaremap.core.data.people.Relation
import com.raddware.flaremap.core.data.trackers.InputStyle
import com.raddware.flaremap.core.data.trackers.TrackerDefinition
import com.raddware.flaremap.core.data.trackers.TrackerKey
import com.raddware.flaremap.core.data.trackers.TrackerRepository
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.core.mvi.StoreLogic
import com.raddware.flaremap.core.testing.FakeActivePerson
import com.raddware.flaremap.core.testing.FakePersonRepository
import com.raddware.flaremap.core.testing.FakeTrackerDefinitionRepository
import com.raddware.flaremap.core.testing.FakeTrackerRepository
import com.raddware.flaremap.core.testing.StoreHarness
import com.raddware.flaremap.core.toast.Toast
import com.raddware.flaremap.core.toast.ToastEnd
import com.raddware.flaremap.feature.settings.impl.FakeSettingsNavigation
import com.raddware.flaremap.feature.settings.impl.NoticeEntry
import com.raddware.flaremap.feature.settings.impl.RecordingToaster
import com.raddware.flaremap.feature.settings.impl.SettingsToasts
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull

/** Trackers' Processor, Reducer and policy on a real Store (StoreHarness), with the fakes and the recording toaster. */
class TrackersProcessorTest {
    /** Offered in an order that is not the order of `TrackerKey`, so the screen's order is the file's. */
    private val definitions = FakeTrackerDefinitionRepository(
        listOf(
            TrackerDefinition(TrackerKey.Water, InputStyle.Counter, UnitKey.Glasses),
            TrackerDefinition(TrackerKey.Stress, InputStyle.ShapeScale, null),
            TrackerDefinition(TrackerKey.Exercise, InputStyle.Duration, UnitKey.Minutes),
        ),
    )
    private val people = FakePersonRepository()
    private val active = FakeActivePerson(people)
    private val repository = FakeTrackerRepository(definitions, people = people)
    private val navigation = FakeSettingsNavigation()
    private val offered = listOf(TrackerKey.Water, TrackerKey.Stress, TrackerKey.Exercise)

    private lateinit var sam: Person
    private lateinit var ann: Person

    private suspend fun create(name: String, relation: Relation): Person {
        val made = people.create(PersonDetails(name, Accent.Blue, IdentityShape.Square, relation))
        return assertIs<Outcome.Success<Person>>(made).value
    }

    private suspend fun everyone() {
        sam = create("Sam", Relation.Me)
        ann = create("Ann", Relation.CaredFor)
    }

    private fun change(key: TrackerKey, on: Boolean = true, person: Person = sam) = TrackerChange(person.id, key, on)

    private fun TestScope.harness(
        trackers: TrackerRepository = repository,
        toaster: RecordingToaster = RecordingToaster(),
        toasts: SettingsToasts<TrackersIntent> = SettingsToasts(toaster),
    ) = StoreHarness(
        this,
        TrackersState(),
        StoreLogic(
            TrackersProcessor(RepositoryTrackerSwitches(active, trackers, definitions), trackers, navigation, toasts),
            TrackersReducer,
            ::trackersPolicy,
        ),
        startIntents = listOf<TrackersIntent>(TrackersIntent.Load),
    )

    private fun content(person: Person, enabled: Set<TrackerKey> = emptySet()) = TrackersState(
        phase = ScreenPhase.Content(),
        person = TrackersPerson(person.id, person.name),
        trackers = offered,
        enabled = enabled,
    )

    @Test
    fun theSwitchesAreLoadingUntilTheyArrive() = runTest {
        everyone()
        val harness = harness()

        assertEquals(TrackersState(), harness.state)
    }

    /** Every tracker starts off, and the order is the definition file's. */
    @Test
    fun nothingStoredIsEveryOfferedTrackerOffForTheActivePerson() = runTest {
        everyone()
        val harness = harness()
        advanceUntilIdle()

        assertEquals(content(sam), harness.state)
    }

    @Test
    fun theStoredSwitchesOfTheActivePersonAreShown() = runTest {
        everyone()
        repository.setEnabled(sam.id, "stress", true)
        repository.setEnabled(sam.id, "water", true)
        repository.setEnabled(ann.id, "exercise", true)
        val harness = harness()
        advanceUntilIdle()

        assertEquals(content(sam, setOf(TrackerKey.Stress, TrackerKey.Water)), harness.state)
    }

    @Test
    fun aSwitchChangedElsewhereShowsWithoutAReload() = runTest {
        everyone()
        val harness = harness()
        advanceUntilIdle()

        repository.setEnabled(sam.id, "exercise", true)
        advanceUntilIdle()

        assertEquals(setOf(TrackerKey.Exercise), harness.state.enabled)
    }

    /** SPEC B4: the switches are per active person, and a change of the active person shows hers. */
    @Test
    fun anotherActivePersonShowsHerOwnSwitchesAndName() = runTest {
        everyone()
        repository.setEnabled(sam.id, "stress", true)
        repository.setEnabled(ann.id, "water", true)
        val harness = harness()
        advanceUntilIdle()

        active.select(ann.id)
        advanceUntilIdle()

        assertEquals(content(ann, setOf(TrackerKey.Water)), harness.state)
    }

    /** A stored key the app does not offer is not a switch. */
    @Test
    fun aStoredKeyThatIsNotOfferedIsLeftOut() = runTest {
        everyone()
        val caffeine = TrackerDefinition(TrackerKey.Caffeine, InputStyle.Counter, UnitKey.Glasses)
        definitions.offered += caffeine
        repository.setEnabled(sam.id, "caffeine", true)
        definitions.offered -= caffeine
        val harness = harness()
        advanceUntilIdle()

        assertEquals(content(sam), harness.state)
    }

    @Test
    fun aFailedLoadIsAnErrorAndRetryLoadsAgain() = runTest {
        everyone()
        repository.failure = AppError.Storage
        val harness = harness()
        advanceUntilIdle()
        assertEquals(TrackersState(phase = ScreenPhase.Error(TrackersFailure.DidNotLoad)), harness.state)

        repository.failure = null
        harness.dispatch(TrackersIntent.Retry)
        advanceUntilIdle()

        assertEquals(content(sam), harness.state)
    }

    @Test
    fun theDefinitionsThatDoNotLoadAreTheOwnFailureToo() = runTest {
        everyone()
        definitions.failure = AppError.Unexpected
        val harness = harness()
        advanceUntilIdle()

        assertEquals(TrackersState(phase = ScreenPhase.Error(TrackersFailure.DidNotLoad)), harness.state)
    }

    /** Every store error is Trackers' own "did not load", never the generic message (UI-16). */
    @Test
    fun everyStoreErrorIsTrackersOwnDidNotLoad() = runTest {
        val errors = listOf(
            AppError.NotFound,
            AppError.Invalid,
            AppError.Storage,
            AppError.NotAvailable,
            AppError.Unexpected,
        )
        everyone()
        for (error in errors) {
            repository.failure = error
            val harness = harness()
            advanceUntilIdle()

            assertEquals(TrackersState(phase = ScreenPhase.Error(TrackersFailure.DidNotLoad)), harness.state, "$error")
            repository.failure = null
            active.failure = error
            val again = harness()
            advanceUntilIdle()
            assertEquals(TrackersState(phase = ScreenPhase.Error(TrackersFailure.DidNotLoad)), again.state, "$error")
            active.failure = null
        }
    }

    /** Nobody is active: there is no one to switch trackers for, which is the same failure. */
    @Test
    fun nobodyActiveIsTheOwnFailure() = runTest {
        val harness = harness()
        advanceUntilIdle()

        assertEquals(TrackersState(phase = ScreenPhase.Error(TrackersFailure.DidNotLoad)), harness.state)
    }

    /** MVI-02: a failure while the switches are shown keeps them and is the refresh notice. */
    @Test
    fun aFailedRetryWithTheSwitchesShownKeepsThemAndIsTheRefreshNotice() = runTest {
        everyone()
        repository.setEnabled(sam.id, "stress", true)
        val harness = harness()
        advanceUntilIdle()

        repository.failure = AppError.Storage
        harness.dispatch(TrackersIntent.Retry)
        advanceUntilIdle()

        assertEquals(
            content(sam, setOf(TrackerKey.Stress)).copy(
                notices = listOf(NoticeEntry<TrackersNotice>(0, TrackersNotice.RefreshFailed)),
                noticeCount = 1,
            ),
            harness.state,
        )
    }

    @Test
    fun retryClearsTheNoticeAndDismissingClearsIt() = runTest {
        everyone()
        val harness = harness()
        advanceUntilIdle()
        repository.failure = AppError.Storage
        harness.dispatch(TrackersIntent.Retry)
        advanceUntilIdle()
        repository.failure = null
        harness.dispatch(TrackersIntent.Retry)
        advanceUntilIdle()
        assertEquals(content(sam).copy(noticeCount = 1), harness.state)

        repository.failure = AppError.Storage
        harness.dispatch(TrackersIntent.Retry)
        advanceUntilIdle()
        harness.dispatch(TrackersIntent.DismissNotice(1))
        advanceUntilIdle()

        assertEquals(content(sam).copy(noticeCount = 2), harness.state)
    }

    /** A new load ends the earlier subscription, so one change is not reduced twice (MVI-12). */
    @Test
    fun retryEndsTheEarlierSubscriptions() = runTest {
        everyone()
        val counting = CountingTrackers(repository)
        val harness = harness(counting)
        advanceUntilIdle()

        harness.dispatch(TrackersIntent.Retry)
        advanceUntilIdle()

        assertEquals(2, counting.subscriptions)
        assertEquals(1, counting.active)
        repository.setEnabled(sam.id, "stress", true)
        advanceUntilIdle()
        assertEquals(setOf(TrackerKey.Stress), harness.state.enabled)
    }

    /** SPEC B4, 05-b5: each switch is stored at once, under its person and its own key, on or off. */
    @Test
    fun eachFlipIsStoredAtOnceUnderItsPersonAndItsKey() = runTest {
        everyone()
        val harness = harness()
        advanceUntilIdle()

        harness.dispatch(TrackersIntent.Switch(change(TrackerKey.Stress)))
        advanceUntilIdle()
        harness.dispatch(TrackersIntent.Switch(change(TrackerKey.Water, person = ann)))
        advanceUntilIdle()

        assertEquals(setOf("stress"), repository.observeEnabled(sam.id).stored())
        assertEquals(setOf("water"), repository.observeEnabled(ann.id).stored())
        assertEquals(content(sam, setOf(TrackerKey.Stress)), harness.state)

        harness.dispatch(TrackersIntent.Switch(change(TrackerKey.Stress, on = false)))
        advanceUntilIdle()

        assertEquals(emptySet(), repository.observeEnabled(sam.id).stored())
        assertEquals(content(sam), harness.state)
    }

    /** MVI-02, UI-12, S520: a failed save keeps the position and sends its toast; nothing is stored. */
    @Test
    fun aFailedSaveKeepsThePositionSendsItsToastAndStoresNothing() = runTest {
        everyone()
        val toaster = RecordingToaster()
        val harness = harness(toaster = toaster)
        advanceUntilIdle()
        repository.failure = AppError.Storage

        harness.dispatch(TrackersIntent.Switch(change(TrackerKey.Stress)))
        advanceUntilIdle()
        repository.failure = null

        assertEquals(true, harness.state.isShownOn(TrackerKey.Stress))
        assertEquals(setOf(change(TrackerKey.Stress).slot), harness.state.kept.keys)
        assertEquals(emptySet(), harness.state.enabled)
        assertEquals(emptySet(), repository.observeEnabled(sam.id).stored())
        val toast = assertIs<Toast.Error>(toaster.shown.single())
        assertEquals(TrackerDidNotChange(change(TrackerKey.Stress)), toast.message)
    }

    /** "Try again" sends the same change again: it saves and the keeping ends (S520). */
    @Test
    fun tryAgainSavesTheSameChangeAndEndsTheKeeping() = runTest {
        everyone()
        val toaster = RecordingToaster()
        val toasts = SettingsToasts<TrackersIntent>(toaster)
        val harness = harness(toaster = toaster, toasts = toasts)
        advanceUntilIdle()
        repository.failure = AppError.Storage
        harness.dispatch(TrackersIntent.Switch(change(TrackerKey.Stress)))
        advanceUntilIdle()

        repository.failure = null
        val action = assertNotNull(toaster.action())
        toaster.end(ToastEnd.Acted)
        action.onAction()
        harness.dispatch(toasts.retries.first())
        advanceUntilIdle()

        assertEquals(content(sam, setOf(TrackerKey.Stress)), harness.state)
    }

    /** The retry writes to the person the switch was flipped for, even when another person is active by then. */
    @Test
    fun tryAgainAfterAnotherPersonBecameActiveStillSavesForTheFirstPerson() = runTest {
        everyone()
        val toaster = RecordingToaster()
        val toasts = SettingsToasts<TrackersIntent>(toaster)
        val harness = harness(toaster = toaster, toasts = toasts)
        advanceUntilIdle()
        repository.failure = AppError.Storage
        harness.dispatch(TrackersIntent.Switch(change(TrackerKey.Stress)))
        advanceUntilIdle()
        repository.failure = null
        active.select(ann.id)
        advanceUntilIdle()
        assertEquals(false, harness.state.isShownOn(TrackerKey.Stress))

        toaster.end(ToastEnd.Acted)
        assertNotNull(toaster.action()).onAction()
        harness.dispatch(toasts.retries.first())
        advanceUntilIdle()

        assertEquals(setOf("stress"), repository.observeEnabled(sam.id).stored())
        assertEquals(emptySet(), repository.observeEnabled(ann.id).stored())
    }

    private fun TestScope.fail(harness: StoreHarness<*, TrackersIntent, *, *>, change: TrackerChange) {
        repository.failure = AppError.Storage
        harness.dispatch(TrackersIntent.Switch(change))
        advanceUntilIdle()
    }

    /** S520, ADR 0011: every end of the toast but "Try again" shows the stored position again. */
    @Test
    fun everyEndOfTheToastButActedReturnsTheSwitchToTheStoredPosition() = runTest {
        everyone()
        for (reason in ToastEnd.entries.filter { it != ToastEnd.Acted }) {
            val toaster = RecordingToaster()
            val harness = harness(toaster = toaster)
            advanceUntilIdle()
            fail(harness, change(TrackerKey.Stress))
            assertEquals(true, harness.state.isShownOn(TrackerKey.Stress), "kept while the toast is open ($reason)")

            toaster.end(reason)
            advanceUntilIdle()

            assertEquals(false, harness.state.isShownOn(TrackerKey.Stress), "$reason")
            assertEquals(emptyMap(), harness.state.kept, "$reason")
            repository.failure = null
        }
    }

    /** "Try again" ended the toast: its retry reports its own result, so the position stays until that. */
    @Test
    fun actedChangesNothingAndTheRetryReportsItsOwnResult() = runTest {
        everyone()
        val toaster = RecordingToaster()
        val harness = harness(toaster = toaster)
        advanceUntilIdle()
        fail(harness, change(TrackerKey.Stress))

        toaster.end(ToastEnd.Acted)
        advanceUntilIdle()

        assertEquals(true, harness.state.isShownOn(TrackerKey.Stress))
        repository.failure = null
        harness.dispatch(TrackersIntent.Switch(change(TrackerKey.Stress)))
        advanceUntilIdle()
        assertEquals(emptyMap(), harness.state.kept)
        assertEquals(setOf(TrackerKey.Stress), harness.state.enabled)
    }

    /** S602: a toast that still waits for a place, or shows, has not ended, so the position is kept. */
    @Test
    fun aToastThatHasNotEndedKeepsThePosition() = runTest {
        everyone()
        val toaster = RecordingToaster()
        val harness = harness(toaster = toaster)
        advanceUntilIdle()
        fail(harness, change(TrackerKey.Stress))

        advanceTimeBy(60_000)
        advanceUntilIdle()

        assertEquals(true, harness.state.isShownOn(TrackerKey.Stress))
        assertEquals(1, toaster.waiting)
    }

    /** The wait runs on the Store's scope: when the Store ends, nothing is left waiting (MVI-10). */
    @Test
    fun endingTheStoreEndsTheWaitForAToast() = runTest {
        everyone()
        val toaster = RecordingToaster()
        val harness = harness(toaster = toaster)
        advanceUntilIdle()
        fail(harness, change(TrackerKey.Stress))
        assertEquals(1, toaster.waiting)

        harness.cancel()
        advanceUntilIdle()

        assertEquals(0, toaster.waiting)
    }

    /** Each switch's toast ends on its own; neither releases the other's position. */
    @Test
    fun twoSwitchesFailingAreReleasedEachByItsOwnToast() = runTest {
        everyone()
        val toaster = RecordingToaster()
        val harness = harness(toaster = toaster)
        advanceUntilIdle()
        fail(harness, change(TrackerKey.Stress))
        fail(harness, change(TrackerKey.Water))

        toaster.end(ToastEnd.Closed, nth = 1)
        advanceUntilIdle()
        assertEquals(setOf(change(TrackerKey.Stress).slot), harness.state.kept.keys)

        toaster.end(ToastEnd.TimedOut, nth = 0)
        advanceUntilIdle()
        assertEquals(emptyMap(), harness.state.kept)
    }

    /** Two failures inside one frame each get their toast and their own release (S520, ADR 0011). */
    @Test
    fun twoFailuresInOneFrameAreBothSentAndBothReleasedOnTheirOwnEnds() = runTest {
        everyone()
        val toaster = RecordingToaster()
        val harness = harness(toaster = toaster)
        advanceUntilIdle()
        repository.failure = AppError.Storage

        harness.dispatch(TrackersIntent.Switch(change(TrackerKey.Stress)))
        harness.dispatch(TrackersIntent.Switch(change(TrackerKey.Water)))
        advanceUntilIdle()

        assertEquals(2, toaster.shown.size)
        assertEquals(2, harness.state.kept.size)
        toaster.end(ToastEnd.Closed, nth = 0)
        advanceUntilIdle()
        assertEquals(setOf(change(TrackerKey.Water).slot), harness.state.kept.keys)
        toaster.end(ToastEnd.TimedOut, nth = 1)
        advanceUntilIdle()
        assertEquals(emptyMap(), harness.state.kept)
    }

    /** A failure that arrives while another failure's toast is being sent loses neither. */
    @Test
    fun aFailureArrivingWhileAnotherToastIsBeingSentLosesNeither() = runTest {
        everyone()
        val toaster = RecordingToaster()
        val harness = harness(toaster = toaster)
        advanceUntilIdle()
        repository.failure = AppError.Storage
        toaster.onShow = {
            if (toaster.shown.size == 1) harness.dispatch(TrackersIntent.Switch(change(TrackerKey.Water)))
        }

        harness.dispatch(TrackersIntent.Switch(change(TrackerKey.Stress)))
        advanceUntilIdle()

        assertEquals(2, toaster.shown.size)
        assertEquals(2, harness.state.kept.size)
    }

    /** A toast of an earlier failure that ends late must not release the position of a later failure (S568). */
    @Test
    fun aLateEndOfAnEarlierFailuresToastKeepsTheLaterOne() = runTest {
        everyone()
        val toaster = RecordingToaster()
        val harness = harness(toaster = toaster)
        advanceUntilIdle()
        fail(harness, change(TrackerKey.Stress))
        fail(harness, change(TrackerKey.Stress))

        toaster.end(ToastEnd.Removed, nth = 0)
        advanceUntilIdle()
        assertEquals(true, harness.state.isShownOn(TrackerKey.Stress))

        toaster.end(ToastEnd.Closed, nth = 1)
        advanceUntilIdle()
        assertEquals(emptyMap(), harness.state.kept)
    }

    /** A failed save waits for its toast and must not hold back a later save of the same switch (MVI-12). */
    @Test
    fun aWaitingFailureDoesNotHoldBackALaterSaveOfTheSameSwitch() = runTest {
        everyone()
        val harness = harness()
        advanceUntilIdle()
        fail(harness, change(TrackerKey.Stress))

        repository.failure = null
        harness.dispatch(TrackersIntent.Switch(change(TrackerKey.Stress)))
        advanceUntilIdle()

        assertEquals(setOf(TrackerKey.Stress), harness.state.enabled)
        assertEquals(emptyMap(), harness.state.kept)
    }

    @Test
    fun aFailedSaveOfOneSwitchDoesNotMoveAnother() = runTest {
        everyone()
        val harness = harness()
        advanceUntilIdle()
        fail(harness, change(TrackerKey.Stress))
        repository.failure = null

        harness.dispatch(TrackersIntent.Switch(change(TrackerKey.Water)))
        advanceUntilIdle()

        assertEquals(true, harness.state.isShownOn(TrackerKey.Stress))
        assertEquals(setOf(TrackerKey.Water), harness.state.enabled)
    }

    /** A save of a person that is gone is a failed save like another (the repository says NotFound). */
    @Test
    fun aSaveForAPersonWhoIsGoneIsAFailedSave() = runTest {
        everyone()
        val toaster = RecordingToaster()
        val harness = harness(toaster = toaster)
        advanceUntilIdle()

        harness.dispatch(TrackersIntent.Switch(TrackerChange("gone", TrackerKey.Stress, true)))
        advanceUntilIdle()

        assertEquals(1, toaster.shown.size)
        assertEquals(1, harness.state.kept.size)
    }

    /** A repository that throws on a save: [throws] says whether it does now. */
    private inner class ThrowingTrackers(var throws: Boolean) : TrackerRepository by repository {
        override suspend fun setEnabled(personId: String, trackerKey: String, enabled: Boolean): Outcome<Unit> =
            if (throws) error("trackers") else repository.setEnabled(personId, trackerKey, enabled)
    }

    /** A save that throws is reported, kept for nothing, and shown as a notice with "Try again" (S520, MVI-07). */
    @Test
    fun aRepositoryThatThrowsOnASaveIsReportedAndShownAsANoticeWithTryAgain() = runTest {
        everyone()
        val harness = harness(ThrowingTrackers(throws = true))
        advanceUntilIdle()

        harness.dispatch(TrackersIntent.Switch(change(TrackerKey.Stress)))
        advanceUntilIdle()

        assertEquals(
            listOf(TrackersNotice.DidNotSave(change(TrackerKey.Stress))),
            harness.state.notices.map { it.notice },
        )
        assertEquals(emptyMap(), harness.state.kept)
        assertEquals(false, harness.state.isShownOn(TrackerKey.Stress))
        assertEquals(1, harness.failures.size)

        harness.dispatch(TrackersIntent.Back)
        advanceUntilIdle()
        assertEquals(listOf<FakeSettingsNavigation.Call>(FakeSettingsNavigation.Call.LeaveTrackers), navigation.calls)
    }

    /** Failure, then "Try again" whose save throws: nothing stays kept on a position that was never stored. */
    @Test
    fun aRetryThatThrowsAfterAFailedSaveClearsTheKeptPositionAndShowsTheNotice() = runTest {
        everyone()
        val toaster = RecordingToaster()
        val toasts = SettingsToasts<TrackersIntent>(toaster)
        val flaky = ThrowingTrackers(throws = false)
        val harness = harness(flaky, toaster, toasts)
        advanceUntilIdle()
        fail(harness, change(TrackerKey.Stress))

        flaky.throws = true
        val action = assertNotNull(toaster.action())
        toaster.end(ToastEnd.Acted)
        action.onAction()
        harness.dispatch(toasts.retries.first())
        advanceUntilIdle()

        assertEquals(emptyMap(), harness.state.kept)
        assertEquals(
            listOf(TrackersNotice.DidNotSave(change(TrackerKey.Stress))),
            harness.state.notices.map { it.notice },
        )
        assertEquals(1, harness.failures.size)
    }

    /** MVI-10: two saves that throw in one frame leave two notices; two dismissals each remove their own. */
    @Test
    fun twoThrownSavesInOneFrameAreBothKeptAndEachDismissedOnItsOwn() = runTest {
        everyone()
        val harness = harness(ThrowingTrackers(throws = true))
        advanceUntilIdle()

        harness.dispatch(TrackersIntent.Switch(change(TrackerKey.Stress)))
        harness.dispatch(TrackersIntent.Switch(change(TrackerKey.Water)))
        advanceUntilIdle()
        assertEquals(
            setOf(
                TrackersNotice.DidNotSave(change(TrackerKey.Stress)),
                TrackersNotice.DidNotSave(change(TrackerKey.Water)),
            ),
            harness.state.notices.map { it.notice }.toSet(),
        )
        assertEquals(2, harness.state.notices.size)

        harness.dispatch(TrackersIntent.DismissNotice(0))
        harness.dispatch(TrackersIntent.DismissNotice(1))
        advanceUntilIdle()

        assertEquals(emptyList(), harness.state.notices)
    }

    @Test
    fun aRepositoryThatThrowsOnAReadIsTheUnknownFailure() = runTest {
        everyone()
        val throwing = object : TrackerRepository by repository {
            override fun observeEnabled(personId: String): Flow<Outcome<Set<String>>> = error("trackers")
        }
        val harness = harness(throwing)
        advanceUntilIdle()

        assertEquals(
            TrackersState(phase = ScreenPhase.Error(com.raddware.flaremap.core.mvi.ScreenError.Unexpected)),
            harness.state,
        )
        assertEquals(1, harness.failures.size)
    }

    @Test
    fun backLeavesTheTrackersOnceEvenWhenTappedTwiceInOneEvent() = runTest {
        everyone()
        val harness = harness()
        advanceUntilIdle()

        harness.dispatch(TrackersIntent.Back)
        harness.dispatch(TrackersIntent.Back)
        advanceUntilIdle()

        assertEquals(listOf<FakeSettingsNavigation.Call>(FakeSettingsNavigation.Call.LeaveTrackers), navigation.calls)
    }

    /** The keys stored for a person, as the repository reports them. */
    private suspend fun Flow<Outcome<Set<String>>>.stored(): Set<String> =
        assertIs<Outcome.Success<Set<String>>>(first()).value

    /** Counts the subscriptions to a person's switches and how many are still collecting. */
    private class CountingTrackers(private val inner: TrackerRepository) : TrackerRepository by inner {
        var subscriptions = 0
        var active = 0

        override fun observeEnabled(personId: String): Flow<Outcome<Set<String>>> =
            inner.observeEnabled(personId).onStart {
                subscriptions++
                active++
            }.onCompletion { active-- }
    }
}
