package com.raddware.flaremap.feature.settings.impl.privacy

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.SettingKey
import com.raddware.flaremap.core.data.people.Person
import com.raddware.flaremap.core.data.people.PersonDetails
import com.raddware.flaremap.core.data.people.Relation
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.localization.LanguageSource
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.core.mvi.StoreLogic
import com.raddware.flaremap.core.platform.DeviceLock
import com.raddware.flaremap.core.platform.LockAvailability
import com.raddware.flaremap.core.platform.MaskingCoverage
import com.raddware.flaremap.core.platform.UnlockResult
import com.raddware.flaremap.core.testing.FakeDeviceLock
import com.raddware.flaremap.core.testing.FakePersonRepository
import com.raddware.flaremap.core.testing.FakeScreenMasking
import com.raddware.flaremap.core.testing.FakeSettingsStore
import com.raddware.flaremap.core.testing.FakeShowEveryone
import com.raddware.flaremap.core.testing.StoreHarness
import com.raddware.flaremap.core.toast.Toast
import com.raddware.flaremap.core.toast.ToastEnd
import com.raddware.flaremap.feature.settings.impl.ArabicSettingsStrings
import com.raddware.flaremap.feature.settings.impl.EnglishSettingsStrings
import com.raddware.flaremap.feature.settings.impl.FakeSettingsNavigation
import com.raddware.flaremap.feature.settings.impl.NoticeEntry
import com.raddware.flaremap.feature.settings.impl.RecordingToaster
import com.raddware.flaremap.feature.settings.impl.SettingsToasts
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

private typealias PrivacyHarness = StoreHarness<PrivacyState, PrivacyIntent, PrivacyPartial, Nothing>

/** Privacy's Processor, Reducer and policy on a real Store (StoreHarness), with the fakes and the recording toaster. */
class PrivacyProcessorTest {
    private val store = FakeSettingsStore()
    private val people = FakePersonRepository()
    private val lock = FakeDeviceLock()
    private val masking = FakeScreenMasking(MaskingCoverage.AppSwitcher)
    private val navigation = FakeSettingsNavigation()
    private val languages = object : LanguageSource {
        override val language = MutableStateFlow(AppLanguage.English)
    }
    private val strings = EnglishSettingsStrings.privacy

    private lateinit var sam: Person
    private lateinit var noor: Person
    private lateinit var ann: Person

    private suspend fun create(name: String, relation: Relation): Person {
        val made = people.create(PersonDetails(name, Accent.Blue, IdentityShape.Square, relation))
        return assertIs<Outcome.Success<Person>>(made).value
    }

    private suspend fun everyone() {
        sam = create("Sam", Relation.Me)
        noor = create("Noor", Relation.CaredFor)
        ann = create("Ann", Relation.CaredFor)
    }

    private fun stored(deviceLock: DeviceLock = lock, texts: FakeSettingsStore = store) =
        StoredPrivacySettings(texts, people, FakeShowEveryone(people, texts), deviceLock, masking)

    private fun TestScope.harness(
        toaster: RecordingToaster = RecordingToaster(),
        deviceLock: DeviceLock = lock,
        settings: PrivacySettings = stored(deviceLock),
    ) = StoreHarness(
        this,
        PrivacyState(),
        StoreLogic(
            PrivacyProcessor(
                settings,
                deviceLock,
                languages,
                navigation,
                SettingsToasts(toaster),
            ),
            PrivacyReducer,
            ::privacyPolicy,
        ),
        startIntents = listOf<PrivacyIntent>(PrivacyIntent.Load),
    )

    private fun Person.shown(hidden: Boolean = this.hidden) =
        PrivacyPerson(id, name, accent, shape, isMe = relation == Relation.Me, hidden = hidden)

    /** The Store with the lock stored on; its write is the first in `store.writes`. */
    private suspend fun TestScope.lockedOn(toaster: RecordingToaster = RecordingToaster()): PrivacyHarness {
        store.put(SettingKey.LockOn, PRIVACY_ON)
        return harness(toaster)
    }

    @Test
    fun nothingStoredIsTheLockOffAfterOneMinuteUnmaskedWithEveryone() = runTest {
        everyone()
        val harness = harness()
        advanceUntilIdle()

        assertEquals(
            PrivacyState(
                phase = ScreenPhase.Content(),
                lock = LockAvailability.Available,
                masking = MaskingCoverage.AppSwitcher,
                lockOn = false,
                timeout = LockTimeout.OneMinute,
                masked = false,
                people = listOf(sam.shown(), noor.shown(), ann.shown()),
            ),
            harness.state,
        )
        assertEquals(listOf(true, false, false), harness.state.people.map { it.isMe })
    }

    /** S775: only the stored texts count; anything else is the default. */
    @Test
    fun theStoredSettingsAreShownAndAnUnknownTextIsTheDefault() = runTest {
        everyone()
        for ((stored, timeout) in listOf("0" to LockTimeout.AtOnce, "15" to LockTimeout.FifteenMinutes, "2" to null)) {
            val texts = FakeSettingsStore(
                mapOf(SettingKey.LockOn to "on", SettingKey.LockTimeout to stored, SettingKey.MaskScreens to "on"),
            )
            val settings = stored(texts = texts)

            val values = assertIs<Outcome.Success<PrivacyValues>>(firstOf(settings)).value

            assertEquals(timeout ?: LockTimeout.OneMinute, values.timeout, "Stored: $stored")
            assertEquals(listOf(true, true), listOf(values.lockOn, values.masked))
        }
        val upper = FakeSettingsStore(mapOf(SettingKey.LockOn to "ON", SettingKey.MaskScreens to "yes"))
        val settings = stored(texts = upper)
        val values = assertIs<Outcome.Success<PrivacyValues>>(firstOf(settings)).value
        assertEquals(listOf(false, false), listOf(values.lockOn, values.masked))
    }

    @Test
    fun whatTheDeviceOffersIsShown() = runTest {
        for (availability in listOf(LockAvailability.NoCredential, LockAvailability.NotAvailable)) {
            val harness = harness(deviceLock = FakeDeviceLock(availability))
            advanceUntilIdle()

            assertEquals(availability, harness.state.lock)
            harness.cancel()
        }
    }

    @Test
    fun aChangeMadeElsewhereShowsWithoutAReload() = runTest {
        everyone()
        val harness = harness()
        advanceUntilIdle()

        store.put(SettingKey.LockOn, PRIVACY_ON)
        people.setHidden(noor.id, hidden = true)
        advanceUntilIdle()

        assertEquals(true, harness.state.lockOn)
        assertEquals(listOf(noor.shown(hidden = true)), harness.state.hiddenPeople)
    }

    @Test
    fun aFailedLoadIsItsOwnErrorAndRetryLoadsAgain() = runTest {
        for (failing in listOf({ store.readFailure = AppError.Storage }, { people.failure = AppError.Storage })) {
            failing()
            val harness = harness()
            advanceUntilIdle()
            assertEquals(ScreenPhase.Error(PrivacyFailure.DidNotLoad), harness.state.phase)

            store.readFailure = null
            people.failure = null
            harness.dispatch(PrivacyIntent.Retry)
            advanceUntilIdle()

            assertEquals(ScreenPhase.Content(), harness.state.phase)
            harness.cancel()
        }
    }

    /** S528: the lock turns on only after the device's own unlock, asked with the reason in the app's language. */
    @Test
    fun turningTheLockOnAsksForTheUnlockThenStoresIt() = runTest {
        everyone()
        val harness = harness()
        advanceUntilIdle()

        harness.dispatch(PrivacyIntent.Change(PrivacyChange.Lock(on = true)))
        advanceUntilIdle()

        assertEquals(listOf(strings.unlockToTurnOn), lock.reasons)
        assertEquals(listOf(SettingKey.LockOn to PRIVACY_ON), store.writes)
        assertEquals(true, harness.state.shownLockOn)

        languages.language.value = AppLanguage.Arabic
        harness.dispatch(PrivacyIntent.AskLockOff)
        advanceUntilIdle()
        assertEquals(ArabicSettingsStrings.privacy.unlockToTurnOff, lock.reasons.last())
    }

    @Test
    fun aCancelledUnlockChangesNothingAndSaysNothing() = runTest {
        everyone()
        val toaster = RecordingToaster()
        val harness = harness(toaster)
        advanceUntilIdle()
        lock.nextUnlock = UnlockResult.Cancelled

        harness.dispatch(PrivacyIntent.Change(PrivacyChange.Lock(on = true)))
        advanceUntilIdle()

        assertEquals(emptyList(), store.writes)
        assertEquals(emptyList(), toaster.shown)
        assertEquals(false, harness.state.shownLockOn)
    }

    /** S766: no screen lock, or no lock the app can use, each has its own Error toast; the lock stays as it was. */
    @Test
    fun anUnlockThatCannotBeUsedHasItsOwnToastAndTheLockStays() = runTest {
        everyone()
        val answers = listOf(
            LockAvailability.NoCredential to PrivacyMessage.NoScreenLock,
            LockAvailability.NotAvailable to PrivacyMessage.LockNotAvailable,
        )
        for ((availability, message) in answers) {
            val toaster = RecordingToaster()
            val harness = harness(toaster, FakeDeviceLock(availability))
            advanceUntilIdle()

            harness.dispatch(PrivacyIntent.Change(PrivacyChange.Lock(on = true)))
            advanceUntilIdle()

            assertEquals(listOf<Toast>(Toast.Error(message)), toaster.shown, "$availability")
            assertEquals(emptyList(), store.writes, "$availability")
            assertEquals(false, harness.state.shownLockOn, "$availability")
            assertEquals(emptyMap(), harness.state.kept, "$availability")
            harness.cancel()
        }
    }

    /** S761: with nobody hidden there is no question, but turning the lock off still asks for the unlock. */
    @Test
    fun withNobodyHiddenTurningTheLockOffAsksOnlyForTheUnlock() = runTest {
        everyone()
        val harness = lockedOn()
        advanceUntilIdle()

        harness.dispatch(PrivacyIntent.AskLockOff)
        advanceUntilIdle()

        assertNull(harness.state.lockOffQuestion)
        assertEquals(listOf(strings.unlockToTurnOff), lock.reasons)
        assertEquals(SettingKey.LockOn to PRIVACY_OFF, store.writes.last())
        assertEquals(false, harness.state.shownLockOn)
    }

    /** F3: with someone hidden the question comes first, naming them; nothing is asked of the device yet. */
    @Test
    fun withSomeoneHiddenTheQuestionComesFirstAndKeepLockOnChangesNothing() = runTest {
        everyone()
        people.setHidden(noor.id, hidden = true)
        people.setHidden(ann.id, hidden = true)
        val harness = lockedOn()
        advanceUntilIdle()

        harness.dispatch(PrivacyIntent.AskLockOff)
        advanceUntilIdle()
        assertEquals(LockOffQuestion(listOf("Noor", "Ann")), harness.state.lockOffQuestion)
        assertEquals(emptyList(), lock.reasons)

        harness.dispatch(PrivacyIntent.KeepLockOn)
        advanceUntilIdle()

        assertNull(harness.state.lockOffQuestion)
        assertEquals(emptyList(), lock.reasons)
        assertEquals(listOf(SettingKey.LockOn to PRIVACY_ON), store.writes)
        assertEquals(listOf(true, true), people.people.drop(1).map { it.hidden })
    }

    /** S528, S767: "Turn off lock" closes the question, asks for the unlock, shows everyone again, then stores off. */
    @Test
    fun confirmingTurnsTheLockOffAfterTheUnlockAndShowsEveryoneAgain() = runTest {
        everyone()
        people.setHidden(noor.id, hidden = true)
        val harness = lockedOn()
        advanceUntilIdle()
        harness.dispatch(PrivacyIntent.AskLockOff)
        advanceUntilIdle()

        harness.dispatch(PrivacyIntent.ConfirmLockOff)
        advanceUntilIdle()

        assertNull(harness.state.lockOffQuestion)
        assertEquals(listOf(strings.unlockToTurnOff), lock.reasons)
        assertEquals(listOf(false, false, false), people.people.map { it.hidden })
        assertEquals(SettingKey.LockOn to PRIVACY_OFF, store.writes.last())
        assertEquals(false, harness.state.shownLockOn)
        assertEquals(emptyList(), harness.state.hiddenPeople)
    }

    @Test
    fun aCancelledUnlockAfterTheQuestionLeavesTheLockOnAndEveryoneHidden() = runTest {
        everyone()
        people.setHidden(noor.id, hidden = true)
        val harness = lockedOn()
        advanceUntilIdle()
        lock.nextUnlock = UnlockResult.Cancelled

        harness.dispatch(PrivacyIntent.ConfirmLockOff)
        advanceUntilIdle()

        assertEquals(listOf(SettingKey.LockOn to PRIVACY_ON), store.writes)
        assertEquals(true, people.people.single { it.id == noor.id }.hidden)
        assertEquals(true, harness.state.shownLockOn)
    }

    /** S767: when everyone cannot be shown again the lock stays on, nobody is shown, and the toast names the lock. */
    @Test
    fun whenEveryoneCannotBeShownTheLockStaysOnAndItsToastOffersTryAgain() = runTest {
        everyone()
        people.setHidden(noor.id, hidden = true)
        val toaster = RecordingToaster()
        val harness = lockedOn(toaster)
        advanceUntilIdle()
        people.failure = AppError.Storage

        harness.dispatch(PrivacyIntent.ConfirmLockOff)
        advanceUntilIdle()

        assertEquals(listOf(SettingKey.LockOn to PRIVACY_ON), store.writes)
        assertEquals(PrivacyDidNotChange(PrivacyChange.Lock(on = false)), toaster.shown.single().message)
        assertEquals(false, harness.state.shownLockOn, "kept while the toast is open")

        toaster.end(ToastEnd.Closed)
        advanceUntilIdle()
        assertEquals(true, harness.state.shownLockOn)
        people.failure = null
        assertEquals(true, people.people.single { it.id == noor.id }.hidden)
    }

    @Test
    fun theTimeoutTheMaskingAndAHiddenPersonAreStored() = runTest {
        everyone()
        val harness = lockedOn()
        advanceUntilIdle()

        harness.dispatch(PrivacyIntent.Change(PrivacyChange.Timeout(LockTimeout.FiveMinutes)))
        harness.dispatch(PrivacyIntent.Change(PrivacyChange.Mask(on = true)))
        harness.dispatch(PrivacyIntent.Change(PrivacyChange.Hide(noor.id, "Noor", hidden = true)))
        advanceUntilIdle()

        assertEquals(
            listOf(SettingKey.LockTimeout to "5", SettingKey.MaskScreens to PRIVACY_ON),
            store.writes.drop(1),
        )
        assertEquals(true, people.people.single { it.id == noor.id }.hidden)
        assertEquals(LockTimeout.FiveMinutes, harness.state.shownTimeout)
        assertEquals(true, harness.state.shownMasked)
        assertEquals(emptyList(), lock.reasons)
    }

    /** S520, ADR 0011: a failed save keeps the choice while its toast is open; any end but "Try again" releases it. */
    @Test
    fun everyEndOfTheToastButActedReturnsTheControlToTheStoredValue() = runTest {
        everyone()
        for (reason in ToastEnd.entries.filter { it != ToastEnd.Acted }) {
            val toaster = RecordingToaster()
            val harness = harness(toaster)
            advanceUntilIdle()
            store.writeFailure = AppError.Storage

            harness.dispatch(PrivacyIntent.Change(PrivacyChange.Timeout(LockTimeout.AtOnce)))
            advanceUntilIdle()
            assertEquals(LockTimeout.AtOnce, harness.state.shownTimeout, "kept while the toast is open ($reason)")
            assertEquals(
                PrivacyDidNotChange(PrivacyChange.Timeout(LockTimeout.AtOnce)),
                toaster.shown.single().message,
            )

            toaster.end(reason)
            advanceUntilIdle()

            assertEquals(LockTimeout.OneMinute, harness.state.shownTimeout, "$reason")
            assertEquals(emptyMap(), harness.state.kept, "$reason")
            store.writeFailure = null
            harness.cancel()
        }
    }

    /** "Try again" ended the toast: its change reports its own result, so the choice stays until that. */
    @Test
    fun actedChangesNothingAndTheRetryReportsItsOwnResult() = runTest {
        everyone()
        val toaster = RecordingToaster()
        val harness = harness(toaster)
        advanceUntilIdle()
        store.writeFailure = AppError.Storage
        harness.dispatch(PrivacyIntent.Change(PrivacyChange.Mask(on = true)))
        advanceUntilIdle()

        toaster.end(ToastEnd.Acted)
        advanceUntilIdle()
        assertEquals(true, harness.state.shownMasked)

        store.writeFailure = null
        harness.dispatch(PrivacyIntent.Change(PrivacyChange.Mask(on = true)))
        advanceUntilIdle()
        assertEquals(emptyMap(), harness.state.kept)
        assertEquals(true, harness.state.masked)
    }

    /** A change that threw is the notice that names it, and its control keeps nothing. */
    @Test
    fun aLockChangeThatThrewIsTheNotice() = runTest {
        everyone()
        val throwing = object : DeviceLock by lock {
            override suspend fun unlock(reason: String): UnlockResult = error("unlock")
        }
        val harness = harness(deviceLock = throwing)
        advanceUntilIdle()

        harness.dispatch(PrivacyIntent.Change(PrivacyChange.Lock(on = true)))
        advanceUntilIdle()

        assertEquals(
            listOf(NoticeEntry<PrivacyNotice>(0, PrivacyNotice.DidNotSave(PrivacyChange.Lock(on = true)))),
            harness.state.notices,
        )
        assertEquals(emptyMap(), harness.state.kept)
    }

    /** S767: the lock's write failing after the unlock leaves everyone hidden and the lock on, as one write would. */
    @Test
    fun whenTheLockCannotBeStoredOffNobodyIsShownAgain() = runTest {
        everyone()
        people.setHidden(noor.id, hidden = true)
        val toaster = RecordingToaster()
        val harness = lockedOn(toaster)
        advanceUntilIdle()
        store.writeFailure = AppError.Storage

        harness.dispatch(PrivacyIntent.ConfirmLockOff)
        advanceUntilIdle()

        assertEquals(listOf(SettingKey.LockOn to PRIVACY_ON), store.writes)
        assertEquals(true, people.people.single { it.id == noor.id }.hidden)
        assertEquals(PrivacyDidNotChange(PrivacyChange.Lock(on = false)), toaster.shown.single().message)
    }

    /** S796: back from the system's settings with a screen lock set, the note gives way to the switch, and stays so. */
    @Test
    fun startingAgainReadsTheDeviceLockAgainAndALaterValueKeepsIt() = runTest {
        everyone()
        lock.availability = LockAvailability.NoCredential
        val harness = harness()
        advanceUntilIdle()
        assertEquals(LockAvailability.NoCredential, harness.state.lock)

        lock.availability = LockAvailability.Available
        harness.dispatch(PrivacyIntent.StartedAgain)
        advanceUntilIdle()
        assertEquals(LockAvailability.Available, harness.state.lock)

        store.put(SettingKey.MaskScreens, PRIVACY_ON)
        advanceUntilIdle()
        assertEquals(LockAvailability.Available, harness.state.lock)
        assertEquals(true, harness.state.masked)
    }

    /** MVI-12: "Try again" ends the running load's subscription and takes its place, so one load runs. */
    @Test
    fun retryEndsTheEarlierSubscription() = runTest {
        everyone()
        val counted = CountedSettings(stored())
        val harness = harness(settings = counted)
        advanceUntilIdle()
        assertEquals(1, counted.running)

        harness.dispatch(PrivacyIntent.Retry)
        advanceUntilIdle()
        harness.dispatch(PrivacyIntent.Retry)
        advanceUntilIdle()

        assertEquals(3, counted.started)
        assertEquals(1, counted.running)
    }

    /** S794: a second tap made while the first prompt is open asks again, after the first, one prompt at a time. */
    @Test
    fun twoTapsGiveTwoPromptsOneAfterTheOther() = runTest {
        everyone()
        val gated = GatedLock()
        val harness = harness(deviceLock = gated)
        advanceUntilIdle()

        harness.dispatch(PrivacyIntent.Change(PrivacyChange.Lock(on = true)))
        harness.dispatch(PrivacyIntent.Change(PrivacyChange.Lock(on = true)))
        advanceUntilIdle()
        assertEquals(1, gated.prompts.size, "the second waits for the first")

        gated.prompts[0].complete(UnlockResult.Unlocked)
        advanceUntilIdle()
        assertEquals(2, gated.prompts.size)
        assertEquals(listOf(SettingKey.LockOn to PRIVACY_ON), store.writes)

        gated.prompts[1].complete(UnlockResult.Unlocked)
        advanceUntilIdle()
        assertEquals(listOf(SettingKey.LockOn to PRIVACY_ON, SettingKey.LockOn to PRIVACY_ON), store.writes)
        assertEquals(1, gated.mostOpen)
    }

    /** Back while the prompt is open leaves at once; the Store's end cancels the prompt and nothing is stored. */
    @Test
    fun leavingDuringTheUnlockCancelsItAndStoresNothing() = runTest {
        everyone()
        val gated = GatedLock()
        val harness = harness(deviceLock = gated)
        advanceUntilIdle()
        harness.dispatch(PrivacyIntent.Change(PrivacyChange.Lock(on = true)))
        advanceUntilIdle()

        harness.dispatch(PrivacyIntent.Back)
        advanceUntilIdle()
        assertEquals(listOf<FakeSettingsNavigation.Call>(FakeSettingsNavigation.Call.LeavePrivacy), navigation.calls)

        harness.cancel()
        advanceUntilIdle()

        assertEquals(1, gated.cancelled)
        assertEquals(emptyList(), store.writes)
    }

    @Test
    fun backLeavesPrivacy() = runTest {
        val harness = harness()
        advanceUntilIdle()

        harness.dispatch(PrivacyIntent.Back)
        advanceUntilIdle()

        assertEquals(listOf<FakeSettingsNavigation.Call>(FakeSettingsNavigation.Call.LeavePrivacy), navigation.calls)
    }

    private suspend fun firstOf(settings: PrivacySettings): Outcome<PrivacyValues> = settings.observe().first()
}

/** [PrivacySettings] that counts the subscriptions to its values: started, and running now. */
private class CountedSettings(private val settings: PrivacySettings) : PrivacySettings by settings {
    var started = 0
    var running = 0

    override fun observe(): Flow<Outcome<PrivacyValues>> = settings.observe()
        .onStart {
            started++
            running++
        }
        .onCompletion { running-- }
}

/** A device lock whose prompts stay open until the test answers them; it counts the open and cancelled ones. */
private class GatedLock : DeviceLock {
    val prompts = mutableListOf<CompletableDeferred<UnlockResult>>()
    var mostOpen = 0
    var cancelled = 0
    private var open = 0

    override suspend fun availability(): LockAvailability = LockAvailability.Available

    override suspend fun unlock(reason: String): UnlockResult {
        val answer = CompletableDeferred<UnlockResult>()
        prompts += answer
        open++
        mostOpen = maxOf(mostOpen, open)
        try {
            return answer.await()
        } catch (cancel: CancellationException) {
            cancelled++
            throw cancel
        } finally {
            open--
        }
    }
}
