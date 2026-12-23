package com.raddware.flaremap.feature.settings.impl.list

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.SettingKey
import com.raddware.flaremap.core.data.SettingsStore
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.core.mvi.StoreLogic
import com.raddware.flaremap.core.testing.FakeSettingsStore
import com.raddware.flaremap.core.testing.StoreHarness
import com.raddware.flaremap.core.toast.ToastEnd
import com.raddware.flaremap.feature.settings.api.SettingsSectionId
import com.raddware.flaremap.feature.settings.impl.FakeSettingsNavigation
import com.raddware.flaremap.feature.settings.impl.NoticeEntry
import com.raddware.flaremap.feature.settings.impl.RecordingToaster
import com.raddware.flaremap.feature.settings.impl.SettingsToasts
import com.raddware.flaremap.feature.settings.impl.choice.SettingChange
import com.raddware.flaremap.feature.settings.impl.choice.ThemeChoice
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

/** The Settings list's Processor, Reducer and policy on a real Store (StoreHarness), with the fakes. */
class SettingsListProcessorTest {
    private val store = FakeSettingsStore()
    private val navigation = FakeSettingsNavigation()
    private val defaults =
        SettingsListState(phase = ScreenPhase.Content(), hapticsAvailable = true, logOn = true)

    private fun TestScope.harness(
        settings: SettingsStore = store,
        toaster: RecordingToaster = RecordingToaster(),
        toasts: SettingsToasts<SettingsListIntent> = SettingsToasts(toaster),
    ) = StoreHarness(
        this,
        SettingsListState(hapticsAvailable = true),
        StoreLogic(SettingsListProcessor(settings, navigation, toasts), SettingsListReducer, ::settingsListPolicy),
        startIntents = listOf(SettingsListIntent.Load, SettingsListIntent.WatchSection),
    )

    @Test
    fun theSettingsAreLoadingUntilTheyArrive() = runTest {
        val harness = harness()

        assertEquals(SettingsListState(hapticsAvailable = true), harness.state)
    }

    @Test
    fun nothingStoredIsContentWithTheSystemThemeAndHapticsOn() = runTest {
        val harness = harness()
        advanceUntilIdle()

        assertEquals(defaults, harness.state)
        assertEquals(true, harness.state.shownHaptics)
    }

    @Test
    fun theStoredThemeAndHapticsAreShown() = runTest {
        val stored = FakeSettingsStore(mapOf(SettingKey.ThemeMode to "dark", SettingKey.Haptics to "off"))
        val harness = harness(stored)
        advanceUntilIdle()

        assertEquals(defaults.copy(theme = ThemeChoice.Dark, haptics = false), harness.state)
    }

    /** The Privacy row's value: only "on" stored is the lock on, anything else, or nothing, is off (S775). */
    @Test
    fun onlyAStoredOnIsTheLockOnAndAChangeShows() = runTest {
        for ((text, on) in listOf("on" to true, "off" to false, "" to false, "ON" to false)) {
            val harness = harness(FakeSettingsStore(mapOf(SettingKey.LockOn to text)))
            advanceUntilIdle()

            assertEquals(on, harness.state.lockOn, "Stored: $text")
        }
        val harness = harness()
        advanceUntilIdle()

        store.put(SettingKey.LockOn, "on")
        advanceUntilIdle()

        assertEquals(true, harness.state.lockOn)
    }

    /** Only "off" turns haptics off: anything else stored, or nothing, is on (SPEC H4). */
    @Test
    fun anyOtherStoredHapticsTextIsOn() = runTest {
        for (text in listOf("on", "", "OFF", "nope")) {
            val harness = harness(FakeSettingsStore(mapOf(SettingKey.Haptics to text)))
            advanceUntilIdle()

            assertEquals(true, harness.state.haptics, "Stored: $text")
        }
    }

    /** S526: the row's value follows the stored text; one the app does not write gives no value. */
    @Test
    fun theStoredLoggingTextIsTheRowsValue() = runTest {
        for ((text, on) in listOf("true" to true, "false" to false, "" to null, "off" to null)) {
            val harness = harness(FakeSettingsStore(mapOf(SettingKey.LoggingEnabled to text)))
            advanceUntilIdle()

            assertEquals(on, harness.state.logOn, "Stored: $text")
        }
    }

    @Test
    fun aChangeMadeElsewhereShowsWithoutAReload() = runTest {
        val harness = harness()
        advanceUntilIdle()

        store.put(SettingKey.ThemeMode, "light")
        advanceUntilIdle()

        assertEquals(ThemeChoice.Light, harness.state.theme)
    }

    @Test
    fun aFailedLoadIsAnErrorAndRetryLoadsAgain() = runTest {
        store.readFailure = AppError.Storage
        val harness = harness()
        advanceUntilIdle()
        assertEquals(
            SettingsListState(phase = ScreenPhase.Error(SettingsListFailure.DidNotLoad), hapticsAvailable = true),
            harness.state,
        )

        store.readFailure = null
        harness.dispatch(SettingsListIntent.Retry)
        advanceUntilIdle()

        assertEquals(defaults, harness.state)
    }

    /** Every store error is the list's own "did not load", never the generic message (UI-16). */
    @Test
    fun everyStoreErrorIsTheListsOwnDidNotLoad() = runTest {
        val errors = listOf(
            AppError.NotFound,
            AppError.Invalid,
            AppError.Storage,
            AppError.NotAvailable,
            AppError.Unexpected,
        )
        for (error in errors) {
            val harness = harness(FakeSettingsStore().apply { readFailure = error })
            advanceUntilIdle()

            assertEquals(
                SettingsListState(phase = ScreenPhase.Error(SettingsListFailure.DidNotLoad), hapticsAvailable = true),
                harness.state,
                "$error",
            )
        }
    }

    /** MVI-02: a failure while the settings are shown keeps them and is the refresh notice. */
    @Test
    fun aFailedRetryWithTheSettingsShownKeepsThemAndIsTheRefreshNotice() = runTest {
        store.put(SettingKey.ThemeMode, "dark")
        val harness = harness()
        advanceUntilIdle()

        store.readFailure = AppError.Storage
        harness.dispatch(SettingsListIntent.Retry)
        advanceUntilIdle()

        assertEquals(
            defaults.copy(
                theme = ThemeChoice.Dark,
                notices = listOf(NoticeEntry<SettingsListNotice>(0, SettingsListNotice.RefreshFailed)),
                noticeCount = 1,
            ),
            harness.state,
        )
    }

    @Test
    fun retryClearsTheNoticeAndDismissingClearsIt() = runTest {
        val harness = harness()
        advanceUntilIdle()
        store.readFailure = AppError.Storage
        harness.dispatch(SettingsListIntent.Retry)
        advanceUntilIdle()
        harness.dispatch(SettingsListIntent.DismissNotice(0))
        advanceUntilIdle()
        assertEquals(defaults.copy(noticeCount = 1), harness.state)

        harness.dispatch(SettingsListIntent.Retry)
        advanceUntilIdle()
        store.readFailure = null
        harness.dispatch(SettingsListIntent.Retry)
        advanceUntilIdle()

        assertEquals(defaults.copy(noticeCount = 2), harness.state)
    }

    /** A new load ends the earlier subscription, so one change is not reduced twice (MVI-12). */
    @Test
    fun retryEndsTheEarlierSubscriptions() = runTest {
        val counting = CountingStore(store)
        val harness = harness(counting)
        advanceUntilIdle()

        harness.dispatch(SettingsListIntent.Retry)
        advanceUntilIdle()
        store.put(SettingKey.Haptics, "off")
        advanceUntilIdle()

        // Each load reads four keys: the theme, Haptics, the lock and logging.
        assertEquals(8, counting.subscriptions)
        assertEquals(4, counting.active)
        assertEquals(false, harness.state.haptics)
    }

    @Test
    fun theSwitchSavesItsPositionUnderTheHapticsKey() = runTest {
        val harness = harness()
        advanceUntilIdle()

        harness.dispatch(SettingsListIntent.SetHaptics(on = false))
        advanceUntilIdle()
        assertEquals(defaults.copy(haptics = false), harness.state)
        assertEquals(listOf(SettingKey.Haptics to "off"), store.writes)

        harness.dispatch(SettingsListIntent.SetHaptics(on = true))
        advanceUntilIdle()
        assertEquals(defaults, harness.state)
        assertEquals(SettingKey.Haptics to "on", store.writes.last())
    }

    /** MVI-02, UI-12, S520: a failed save keeps the switch where the user put it and sends its toast. */
    @Test
    fun aFailedSaveKeepsThePositionSendsItsToastAndStoresNothing() = runTest {
        val toaster = RecordingToaster()
        val harness = harness(toaster = toaster)
        advanceUntilIdle()
        store.writeFailure = AppError.Storage

        harness.dispatch(SettingsListIntent.SetHaptics(on = false))
        advanceUntilIdle()

        assertEquals(defaults.copy(keptHaptics = false, keptToast = harness.state.keptToast), harness.state)
        assertNotNull(harness.state.keptToast)
        assertEquals(false, harness.state.shownHaptics)
        assertEquals(true, harness.state.haptics)
        assertEquals(emptyList(), store.writes)
        assertEquals(1, toaster.shown.size)
    }

    @Test
    fun tryAgainSavesTheSamePositionAndEndsTheKeeping() = runTest {
        val toaster = RecordingToaster()
        val toasts = SettingsToasts<SettingsListIntent>(toaster)
        val harness = harness(toaster = toaster, toasts = toasts)
        advanceUntilIdle()
        store.writeFailure = AppError.Storage
        harness.dispatch(SettingsListIntent.SetHaptics(on = false))
        advanceUntilIdle()

        store.writeFailure = null
        val action = assertNotNull(toaster.action())
        toaster.end(ToastEnd.Acted)
        action.onAction()
        harness.dispatch(toasts.retries.first())
        advanceUntilIdle()

        assertEquals(defaults.copy(haptics = false), harness.state)
    }

    /** Fails a save, which sends its toast on its own, and lets it settle. */
    private fun TestScope.fail(harness: StoreHarness<*, SettingsListIntent, *, *>) {
        store.writeFailure = AppError.Storage
        harness.dispatch(SettingsListIntent.SetHaptics(on = false))
        advanceUntilIdle()
    }

    /** S520, ADR 0011: every end of the toast but "Try again" shows the stored value again. */
    @Test
    fun everyEndOfTheToastButActedReturnsTheSwitchToTheStoredValue() = runTest {
        for (reason in ToastEnd.entries.filter { it != ToastEnd.Acted }) {
            val toaster = RecordingToaster()
            val harness = harness(toaster = toaster)
            advanceUntilIdle()
            fail(harness)
            assertEquals(false, harness.state.shownHaptics, "kept while the toast is open ($reason)")

            toaster.end(reason)
            advanceUntilIdle()

            assertEquals(true, harness.state.shownHaptics, "$reason")
            assertEquals(null, harness.state.keptHaptics, "$reason")
        }
    }

    @Test
    fun actedChangesNothing() = runTest {
        val toaster = RecordingToaster()
        val harness = harness(toaster = toaster)
        advanceUntilIdle()
        fail(harness)

        toaster.end(ToastEnd.Acted)
        advanceUntilIdle()

        assertEquals(false, harness.state.keptHaptics)
    }

    /** The wait runs on the Store's scope: when the Store ends, nothing is left waiting (MVI-10). */
    @Test
    fun endingTheStoreEndsTheWaitForAToast() = runTest {
        val toaster = RecordingToaster()
        val harness = harness(toaster = toaster)
        advanceUntilIdle()
        fail(harness)
        assertEquals(1, toaster.waiting)

        harness.cancel()
        advanceUntilIdle()

        assertEquals(0, toaster.waiting)
    }

    /** A failure that arrives while another failure's toast is being sent loses neither toast (S520). */
    @Test
    fun aFailureArrivingWhileAnotherToastIsBeingSentLosesNeither() = runTest {
        val toaster = RecordingToaster()
        val harness = harness(toaster = toaster)
        advanceUntilIdle()
        store.writeFailure = AppError.Storage
        toaster.onShow = { if (toaster.shown.size == 1) harness.dispatch(SettingsListIntent.SetHaptics(on = true)) }

        harness.dispatch(SettingsListIntent.SetHaptics(on = false))
        advanceUntilIdle()

        assertEquals(2, toaster.shown.size)
        toaster.end(ToastEnd.Closed, nth = 0)
        advanceUntilIdle()
        assertEquals(true, harness.state.keptHaptics)
        toaster.end(ToastEnd.Closed, nth = 1)
        advanceUntilIdle()
        assertEquals(null, harness.state.keptHaptics)
    }

    /** A toast of an earlier failure that ends late must not release the position of a later failure (S568). */
    @Test
    fun aLateEndOfAnEarlierFailuresToastKeepsTheLaterOne() = runTest {
        val toaster = RecordingToaster()
        val harness = harness(toaster = toaster)
        advanceUntilIdle()
        fail(harness)
        fail(harness)

        toaster.end(ToastEnd.Closed, nth = 0)
        advanceUntilIdle()
        assertEquals(false, harness.state.keptHaptics)

        toaster.end(ToastEnd.Closed, nth = 1)
        advanceUntilIdle()
        assertEquals(null, harness.state.keptHaptics)
    }

    /** A store that throws on a save: [throws] says whether it does now. */
    private inner class ThrowingStore(var throws: Boolean) : SettingsStore by store {
        override suspend fun put(key: SettingKey, value: String?): Outcome<Unit> =
            if (throws) error("store") else store.put(key, value)
    }

    /** A save that throws is reported, kept for nothing, and shown as a notice with "Try again" (S520, MVI-07). */
    @Test
    fun aStoreThatThrowsOnASaveIsReportedAndShownAsANoticeWithTryAgain() = runTest {
        val harness = harness(ThrowingStore(throws = true))
        advanceUntilIdle()

        harness.dispatch(SettingsListIntent.SetHaptics(on = false))
        advanceUntilIdle()

        assertEquals(
            listOf(SettingsListNotice.DidNotSave(SettingChange.Haptics(on = false))),
            harness.state.notices.map { it.notice },
        )
        assertEquals(null, harness.state.keptHaptics)
        assertEquals(true, harness.state.shownHaptics)
        assertEquals(1, harness.failures.size)
        harness.dispatch(SettingsListIntent.OpenAbout)
        advanceUntilIdle()
        val open = FakeSettingsNavigation.Call.Open(SettingsSectionId.About)
        assertEquals(listOf<FakeSettingsNavigation.Call>(open), navigation.calls)
    }

    /** Failure, then "Try again" whose save throws: nothing stays kept on a position never stored (S520). */
    @Test
    fun aRetryThatThrowsAfterAFailedSaveClearsTheKeptPositionAndShowsTheNotice() = runTest {
        val toaster = RecordingToaster()
        val toasts = SettingsToasts<SettingsListIntent>(toaster)
        val flaky = ThrowingStore(throws = false)
        val harness = harness(flaky, toaster, toasts)
        advanceUntilIdle()
        store.writeFailure = AppError.Storage
        harness.dispatch(SettingsListIntent.SetHaptics(on = false))
        advanceUntilIdle()
        assertEquals(false, harness.state.keptHaptics)

        flaky.throws = true
        val action = assertNotNull(toaster.action())
        toaster.end(ToastEnd.Acted)
        action.onAction()
        harness.dispatch(toasts.retries.first())
        advanceUntilIdle()

        assertEquals(null, harness.state.keptHaptics)
        assertEquals(true, harness.state.shownHaptics)
        assertEquals(
            listOf(SettingsListNotice.DidNotSave(SettingChange.Haptics(on = false))),
            harness.state.notices.map { it.notice },
        )
        assertEquals(1, harness.failures.size)
    }

    /** MVI-10: two saves that throw in one frame leave two notices, and neither replaces the other. */
    @Test
    fun twoThrownSavesInOneFrameAreBothKeptAsNotices() = runTest {
        val harness = harness(ThrowingStore(throws = true))
        advanceUntilIdle()

        harness.dispatch(SettingsListIntent.SetHaptics(on = false))
        harness.dispatch(SettingsListIntent.SetHaptics(on = true))
        advanceUntilIdle()

        assertEquals(
            setOf(
                SettingsListNotice.DidNotSave(SettingChange.Haptics(on = false)),
                SettingsListNotice.DidNotSave(SettingChange.Haptics(on = true)),
            ),
            harness.state.notices.map { it.notice }.toSet(),
        )
        assertEquals(2, harness.state.notices.size)
    }

    /** MVI-10: a throw and a refresh failure together are both kept. */
    @Test
    fun aThrownSaveAndARefreshFailureTogetherAreBothKept() = runTest {
        val harness = harness(ThrowingStore(throws = true))
        advanceUntilIdle()
        store.readFailure = AppError.Storage

        harness.dispatch(SettingsListIntent.SetHaptics(on = false))
        harness.dispatch(SettingsListIntent.Retry)
        advanceUntilIdle()

        assertEquals(
            setOf(SettingsListNotice.DidNotSave(SettingChange.Haptics(on = false)), SettingsListNotice.RefreshFailed),
            harness.state.notices.map { it.notice }.toSet(),
        )
        assertEquals(2, harness.state.notices.size)
    }

    /** MVI-10: a second throw dispatched with the first notice's dismissal keeps the second and removes the first. */
    @Test
    fun aSecondThrowBetweenTheSendAndTheDismissalIsKept() = runTest {
        val harness = harness(ThrowingStore(throws = true))
        advanceUntilIdle()
        harness.dispatch(SettingsListIntent.SetHaptics(on = false))
        advanceUntilIdle()
        assertEquals(
            listOf(SettingsListNotice.DidNotSave(SettingChange.Haptics(on = false))),
            harness.state.notices.map { it.notice },
        )

        harness.dispatch(SettingsListIntent.SetHaptics(on = true))
        harness.dispatch(
            SettingsListIntent.DismissNotice(0),
        )
        advanceUntilIdle()

        assertEquals(
            listOf(SettingsListNotice.DidNotSave(SettingChange.Haptics(on = true))),
            harness.state.notices.map { it.notice },
        )
    }

    /** MVI-10: two dismissals in one frame each remove their own notice; none is dropped. */
    @Test
    fun twoDismissalsInOneFrameEachRemoveTheirOwnNotice() = runTest {
        val harness = harness(ThrowingStore(throws = true))
        advanceUntilIdle()
        harness.dispatch(SettingsListIntent.SetHaptics(on = false))
        harness.dispatch(SettingsListIntent.SetHaptics(on = true))
        advanceUntilIdle()

        harness.dispatch(
            SettingsListIntent.DismissNotice(0),
        )
        harness.dispatch(
            SettingsListIntent.DismissNotice(1),
        )
        advanceUntilIdle()

        assertEquals(emptyList(), harness.state.notices)
    }

    @Test
    fun aStoreThatThrowsOnAReadIsTheUnknownFailure() = runTest {
        val throwing = object : SettingsStore by store {
            override fun observe(key: SettingKey): Flow<Outcome<String?>> = flow { error("store") }
        }
        val harness = harness(throwing)
        advanceUntilIdle()

        assertEquals(
            SettingsListState(phase = ScreenPhase.Error(ScreenError.Unexpected), hapticsAvailable = true),
            harness.state,
        )
    }

    @Test
    fun theRowsAndBackGoWhereTheUserAsks() = runTest {
        val harness = harness()
        advanceUntilIdle()

        harness.dispatch(SettingsListIntent.OpenAppearance)
        advanceUntilIdle()
        harness.dispatch(SettingsListIntent.OpenTrackers)
        advanceUntilIdle()
        harness.dispatch(SettingsListIntent.OpenPrivacy)
        advanceUntilIdle()
        harness.dispatch(SettingsListIntent.OpenStored)
        advanceUntilIdle()
        harness.dispatch(SettingsListIntent.OpenLogs)
        advanceUntilIdle()
        harness.dispatch(SettingsListIntent.OpenAbout)
        advanceUntilIdle()
        harness.dispatch(SettingsListIntent.Back)
        advanceUntilIdle()

        assertEquals(
            listOf(
                FakeSettingsNavigation.Call.Open(SettingsSectionId.Appearance),
                FakeSettingsNavigation.Call.Open(SettingsSectionId.Trackers),
                FakeSettingsNavigation.Call.Open(SettingsSectionId.Privacy),
                FakeSettingsNavigation.Call.Open(SettingsSectionId.Stored),
                FakeSettingsNavigation.Call.Open(SettingsSectionId.Logs),
                FakeSettingsNavigation.Call.Open(SettingsSectionId.About),
                FakeSettingsNavigation.Call.LeaveList,
            ),
            navigation.calls,
        )
    }

    /** Taps in the same event navigate once. */
    @Test
    fun tapsInTheSameEventNavigateOnce() = runTest {
        val harness = harness()
        advanceUntilIdle()

        harness.dispatch(SettingsListIntent.OpenAppearance)
        harness.dispatch(SettingsListIntent.OpenAbout)
        advanceUntilIdle()

        val open = FakeSettingsNavigation.Call.Open(SettingsSectionId.Appearance)
        assertEquals(listOf<FakeSettingsNavigation.Call>(open), navigation.calls)
    }

    @Test
    fun theOpenSectionFollowsTheNavigation() = runTest {
        val harness = harness()
        advanceUntilIdle()
        assertEquals(null, harness.state.openSection)

        navigation.appearanceOpen.value = true
        advanceUntilIdle()
        assertEquals(SettingsSectionId.Appearance, harness.state.openSection)

        navigation.appearanceOpen.value = false
        navigation.trackersOpen.value = true
        advanceUntilIdle()
        assertEquals(SettingsSectionId.Trackers, harness.state.openSection)

        navigation.trackersOpen.value = false
        navigation.privacyOpen.value = true
        advanceUntilIdle()
        assertEquals(SettingsSectionId.Privacy, harness.state.openSection)

        navigation.privacyOpen.value = false
        navigation.storedOpen.value = true
        advanceUntilIdle()
        assertEquals(SettingsSectionId.Stored, harness.state.openSection)

        navigation.storedOpen.value = false
        navigation.logsOpen.value = true
        advanceUntilIdle()
        assertEquals(SettingsSectionId.Logs, harness.state.openSection)

        navigation.logsOpen.value = false
        navigation.aboutOpen.value = true
        advanceUntilIdle()
        assertEquals(SettingsSectionId.About, harness.state.openSection)

        navigation.aboutOpen.value = false
        advanceUntilIdle()
        assertEquals(null, harness.state.openSection)
    }

    /** The section is followed by one subscription, however often the intent is sent (MVI-12). */
    @Test
    fun theSectionIsFollowedByOneSubscription() = runTest {
        val harness = harness()
        advanceUntilIdle()
        val before = navigation.subscriptions

        harness.dispatch(SettingsListIntent.WatchSection)
        harness.dispatch(SettingsListIntent.Retry)
        advanceUntilIdle()

        assertEquals(before, navigation.subscriptions)
    }

    /** Counts the subscriptions to [settings]'s streams and how many are still collecting. */
    private class CountingStore(private val settings: SettingsStore) : SettingsStore by settings {
        var subscriptions = 0
        var active = 0

        override fun observe(key: SettingKey): Flow<Outcome<String?>> = flow {
            subscriptions++
            active++
            try {
                emitAll(settings.observe(key))
            } finally {
                active--
            }
        }
    }
}
