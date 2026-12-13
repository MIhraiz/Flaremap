package com.raddware.flaremap.feature.settings.impl.appearance

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.SettingKey
import com.raddware.flaremap.core.data.SettingsStore
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.core.mvi.StoreLogic
import com.raddware.flaremap.core.testing.FakeSettingsStore
import com.raddware.flaremap.core.testing.StoreHarness
import com.raddware.flaremap.core.toast.Toast
import com.raddware.flaremap.core.toast.ToastEnd
import com.raddware.flaremap.feature.settings.impl.FakeSettingsNavigation
import com.raddware.flaremap.feature.settings.impl.NoticeEntry
import com.raddware.flaremap.feature.settings.impl.RecordingToaster
import com.raddware.flaremap.feature.settings.impl.SettingDidNotChange
import com.raddware.flaremap.feature.settings.impl.SettingsToasts
import com.raddware.flaremap.feature.settings.impl.choice.DisplaySizeChoice
import com.raddware.flaremap.feature.settings.impl.choice.LanguageChoice
import com.raddware.flaremap.feature.settings.impl.choice.MotionChoice
import com.raddware.flaremap.feature.settings.impl.choice.SettingChange
import com.raddware.flaremap.feature.settings.impl.choice.ThemeChoice
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull

/** Appearance's Processor, Reducer and policy on a real Store (StoreHarness), with the fake store and navigation. */
class AppearanceProcessorTest {
    private val store = FakeSettingsStore()
    private val navigation = FakeSettingsNavigation()
    private val dark = SettingChange.Theme(ThemeChoice.Dark)

    private fun TestScope.harness(
        settings: SettingsStore = store,
        toaster: RecordingToaster = RecordingToaster(),
        toasts: SettingsToasts<AppearanceIntent> = SettingsToasts(toaster),
    ) = StoreHarness(
        this,
        AppearanceState(),
        StoreLogic(AppearanceProcessor(settings, navigation, toasts), AppearanceReducer, ::appearancePolicy),
        startIntents = listOf<AppearanceIntent>(AppearanceIntent.Load),
    )

    private val defaults = AppearanceState(phase = ScreenPhase.Content())

    @Test
    fun theChoicesAreLoadingUntilTheyArrive() = runTest {
        val harness = harness()

        assertEquals(AppearanceState(), harness.state)
    }

    @Test
    fun nothingStoredIsContentWithEveryDefault() = runTest {
        val harness = harness()
        advanceUntilIdle()

        assertEquals(defaults, harness.state)
    }

    @Test
    fun theStoredChoicesAreShown() = runTest {
        val stored = FakeSettingsStore(
            mapOf(
                SettingKey.ThemeMode to "dark",
                SettingKey.Language to "ar",
                SettingKey.DisplaySize to "compact",
                SettingKey.MotionMode to "reduced",
            ),
        )
        val harness = harness(stored)
        advanceUntilIdle()

        assertEquals(
            AppearanceState(
                phase = ScreenPhase.Content(),
                theme = ThemeChoice.Dark,
                language = LanguageChoice.Arabic,
                displaySize = DisplaySizeChoice.Compact,
                motion = MotionChoice.Reduced,
            ),
            harness.state,
        )
    }

    /** A text that is none of the choices is the default (ARCH-04). */
    @Test
    fun anUnknownStoredTextIsTheDefault() = runTest {
        val stored = FakeSettingsStore(mapOf(SettingKey.ThemeMode to "Dark!", SettingKey.MotionMode to ""))
        val harness = harness(stored)
        advanceUntilIdle()

        assertEquals(defaults, harness.state)
    }

    @Test
    fun aChoiceMadeElsewhereShowsWithoutAReload() = runTest {
        val harness = harness()
        advanceUntilIdle()

        store.put(SettingKey.MotionMode, "full")
        advanceUntilIdle()

        assertEquals(MotionChoice.Full, harness.state.motion)
    }

    @Test
    fun aFailedLoadIsAnErrorAndRetryLoadsAgain() = runTest {
        store.readFailure = AppError.Storage
        val harness = harness()
        advanceUntilIdle()
        assertEquals(AppearanceState(phase = ScreenPhase.Error(AppearanceFailure.DidNotLoad)), harness.state)

        store.readFailure = null
        harness.dispatch(AppearanceIntent.Retry)
        advanceUntilIdle()

        assertEquals(defaults, harness.state)
    }

    /** Every store error is Appearance's own "did not load", never the generic message (UI-16). */
    @Test
    fun everyStoreErrorIsAppearancesOwnDidNotLoad() = runTest {
        val errors = listOf(
            AppError.NotFound,
            AppError.Invalid,
            AppError.Storage,
            AppError.NotAvailable,
            AppError.Unexpected,
        )
        for (error in errors) {
            val failing = FakeSettingsStore().apply { readFailure = error }
            val harness = harness(failing)
            advanceUntilIdle()

            assertEquals(
                AppearanceState(phase = ScreenPhase.Error(AppearanceFailure.DidNotLoad)),
                harness.state,
                "$error",
            )
        }
    }

    /** MVI-02: a failure while the choices are shown keeps them and is the refresh notice. */
    @Test
    fun aFailedRetryWithTheChoicesShownKeepsThemAndIsTheRefreshNotice() = runTest {
        store.put(SettingKey.ThemeMode, "dark")
        val harness = harness()
        advanceUntilIdle()

        store.readFailure = AppError.Storage
        harness.dispatch(AppearanceIntent.Retry)
        advanceUntilIdle()

        assertEquals(
            AppearanceState(
                phase = ScreenPhase.Content(),
                theme = ThemeChoice.Dark,
                notices = listOf(NoticeEntry<AppearanceNotice>(0, AppearanceNotice.RefreshFailed)),
                noticeCount = 1,
            ),
            harness.state,
        )
    }

    @Test
    fun retryClearsTheNoticeAndLoadsAgain() = runTest {
        val harness = harness()
        advanceUntilIdle()
        store.readFailure = AppError.Storage
        harness.dispatch(AppearanceIntent.Retry)
        advanceUntilIdle()

        store.readFailure = null
        harness.dispatch(AppearanceIntent.Retry)
        advanceUntilIdle()

        assertEquals(defaults.copy(noticeCount = 1), harness.state)
    }

    @Test
    fun dismissingTheNoticeClearsIt() = runTest {
        val harness = harness()
        advanceUntilIdle()
        store.readFailure = AppError.Storage
        harness.dispatch(AppearanceIntent.Retry)
        advanceUntilIdle()

        harness.dispatch(AppearanceIntent.DismissNotice(0))
        advanceUntilIdle()

        assertEquals(defaults.copy(noticeCount = 1), harness.state)
    }

    /** A new load ends the earlier subscription, so one change is not reduced twice (MVI-12). */
    @Test
    fun retryEndsTheEarlierSubscriptions() = runTest {
        val counting = CountingStore(store)
        val harness = harness(counting)
        advanceUntilIdle()

        harness.dispatch(AppearanceIntent.Retry)
        advanceUntilIdle()
        store.put(SettingKey.ThemeMode, "light")
        advanceUntilIdle()

        assertEquals(8, counting.subscriptions)
        assertEquals(4, counting.active)
        assertEquals(ThemeChoice.Light, harness.state.theme)
    }

    @Test
    fun eachChoiceIsStoredUnderItsOwnKeyAsItsOwnText() = runTest {
        val harness = harness()
        advanceUntilIdle()

        val changes = listOf(
            SettingChange.Theme(ThemeChoice.Light) to (SettingKey.ThemeMode to "light"),
            SettingChange.Theme(ThemeChoice.Dark) to (SettingKey.ThemeMode to "dark"),
            SettingChange.Theme(ThemeChoice.System) to (SettingKey.ThemeMode to "system"),
            SettingChange.DisplaySize(DisplaySizeChoice.Compact) to (SettingKey.DisplaySize to "compact"),
            SettingChange.DisplaySize(DisplaySizeChoice.Default) to (SettingKey.DisplaySize to "default"),
            SettingChange.DisplaySize(DisplaySizeChoice.Automatic) to (SettingKey.DisplaySize to "automatic"),
            SettingChange.Motion(MotionChoice.Reduced) to (SettingKey.MotionMode to "reduced"),
            SettingChange.Motion(MotionChoice.Full) to (SettingKey.MotionMode to "full"),
            SettingChange.Motion(MotionChoice.System) to (SettingKey.MotionMode to "system"),
            SettingChange.Language(LanguageChoice.English) to (SettingKey.Language to "en"),
            SettingChange.Language(LanguageChoice.Arabic) to (SettingKey.Language to "ar"),
            SettingChange.Language(LanguageChoice.System) to (SettingKey.Language to "system"),
        )
        for ((change, written) in changes) {
            harness.dispatch(AppearanceIntent.Choose(change))
            advanceUntilIdle()
            assertEquals(written, store.writes.last(), "$change")
        }
        assertEquals(changes.size, store.writes.size)
    }

    @Test
    fun aSavedChoiceIsTheStoredOneAndNothingIsKept() = runTest {
        val harness = harness()
        advanceUntilIdle()

        harness.dispatch(AppearanceIntent.Choose(dark))
        advanceUntilIdle()

        assertEquals(defaults.copy(theme = ThemeChoice.Dark), harness.state)
    }

    /** MVI-02, UI-12, S520: a failed save keeps the user's choice and sends its toast; nothing is stored. */
    @Test
    fun aFailedSaveKeepsTheChoiceSendsItsToastAndStoresNothing() = runTest {
        val toaster = RecordingToaster()
        val harness = harness(toaster = toaster)
        advanceUntilIdle()
        store.writeFailure = AppError.Storage

        harness.dispatch(AppearanceIntent.Choose(dark))
        advanceUntilIdle()

        assertEquals(dark, harness.state.keptChange(SettingKey.ThemeMode))
        assertEquals(defaults.copy(kept = harness.state.kept), harness.state)
        assertEquals(ThemeChoice.Dark, harness.state.shownTheme)
        assertEquals(ThemeChoice.System, harness.state.theme)
        assertEquals(emptyList(), store.writes)
        assertEquals(SettingDidNotChange(dark), assertIs<Toast.Error>(toaster.shown.single()).message)
    }

    /** "Try again" sends the same change again: it saves and the keeping ends (S520). */
    @Test
    fun tryAgainSavesTheSameChangeAndEndsTheKeeping() = runTest {
        val toaster = RecordingToaster()
        val toasts = SettingsToasts<AppearanceIntent>(toaster)
        val harness = harness(toaster = toaster, toasts = toasts)
        advanceUntilIdle()
        store.writeFailure = AppError.Storage
        harness.dispatch(AppearanceIntent.Choose(dark))
        advanceUntilIdle()

        store.writeFailure = null
        val action = assertNotNull(toaster.action())
        toaster.end(ToastEnd.Acted)
        action.onAction()
        harness.dispatch(toasts.retries.first())
        advanceUntilIdle()

        assertEquals(defaults.copy(theme = ThemeChoice.Dark), harness.state)
        assertEquals(listOf(SettingKey.ThemeMode to "dark"), store.writes)
    }

    private val reduced = SettingChange.Motion(MotionChoice.Reduced)

    /** Fails a save of [change], which sends its toast on its own, and lets it settle. */
    private fun TestScope.fail(harness: StoreHarness<*, AppearanceIntent, *, *>, change: SettingChange) {
        store.writeFailure = AppError.Storage
        harness.dispatch(AppearanceIntent.Choose(change))
        advanceUntilIdle()
    }

    /** S520, ADR 0011: every end of the toast but "Try again" shows the stored value again. */
    @Test
    fun everyEndOfTheToastButActedReturnsTheControlToTheStoredValue() = runTest {
        for (reason in ToastEnd.entries.filter { it != ToastEnd.Acted }) {
            val toaster = RecordingToaster()
            val harness = harness(toaster = toaster)
            advanceUntilIdle()
            fail(harness, dark)
            assertEquals(ThemeChoice.Dark, harness.state.shownTheme, "kept while the toast is open ($reason)")

            toaster.end(reason)
            advanceUntilIdle()

            assertEquals(ThemeChoice.System, harness.state.shownTheme, "$reason")
            assertEquals(emptyMap(), harness.state.kept, "$reason")
        }
    }

    /** "Try again" ended the toast: its retry reports its own result, so the choice stays until that. */
    @Test
    fun actedChangesNothingAndTheRetryReportsItsOwnResult() = runTest {
        val toaster = RecordingToaster()
        val harness = harness(toaster = toaster)
        advanceUntilIdle()
        fail(harness, dark)

        toaster.end(ToastEnd.Acted)
        advanceUntilIdle()

        assertEquals(dark, harness.state.keptChange(SettingKey.ThemeMode))
        store.writeFailure = null
        harness.dispatch(AppearanceIntent.Choose(dark))
        advanceUntilIdle()
        assertEquals(ThemeChoice.Dark, harness.state.theme)
        assertEquals(emptyMap(), harness.state.kept)
    }

    /** S602: a toast that still waits for a place, or shows, has not ended, so the choice is kept. */
    @Test
    fun aToastThatHasNotEndedKeepsTheChoice() = runTest {
        val toaster = RecordingToaster()
        val harness = harness(toaster = toaster)
        advanceUntilIdle()
        fail(harness, dark)

        advanceTimeBy(60_000)
        advanceUntilIdle()

        assertEquals(dark, harness.state.keptChange(SettingKey.ThemeMode))
        assertEquals(1, toaster.waiting)
    }

    /** The wait runs on the Store's scope: when the Store ends, nothing is left waiting (MVI-10). */
    @Test
    fun endingTheStoreEndsTheWaitForAToast() = runTest {
        val toaster = RecordingToaster()
        val harness = harness(toaster = toaster)
        advanceUntilIdle()
        fail(harness, dark)
        assertEquals(1, toaster.waiting)

        harness.cancel()
        advanceUntilIdle()

        assertEquals(0, toaster.waiting)
    }

    /** Each setting's toast ends on its own; neither releases the other's choice (S572). */
    @Test
    fun twoSettingsFailingAreReleasedEachByItsOwnToast() = runTest {
        val toaster = RecordingToaster()
        val harness = harness(toaster = toaster)
        advanceUntilIdle()
        fail(harness, dark)
        fail(harness, reduced)

        toaster.end(ToastEnd.Closed, nth = 1)
        advanceUntilIdle()
        assertEquals(dark, harness.state.keptChange(SettingKey.ThemeMode))
        assertEquals(null, harness.state.keptChange(SettingKey.MotionMode))

        toaster.end(ToastEnd.TimedOut, nth = 0)
        advanceUntilIdle()
        assertEquals(emptyMap(), harness.state.kept)
    }

    /** Two settings failing inside one frame each get their toast and their own release (S520, ADR 0011). */
    @Test
    fun twoFailuresInOneFrameAreBothSentAndBothReleasedOnTheirOwnEnds() = runTest {
        val toaster = RecordingToaster()
        val harness = harness(toaster = toaster)
        advanceUntilIdle()
        store.writeFailure = AppError.Storage

        harness.dispatch(AppearanceIntent.Choose(dark))
        harness.dispatch(AppearanceIntent.Choose(reduced))
        advanceUntilIdle()

        assertEquals(2, toaster.shown.size)
        assertEquals(setOf(SettingKey.ThemeMode, SettingKey.MotionMode), harness.state.kept.keys)
        toaster.end(ToastEnd.Closed, nth = 0)
        advanceUntilIdle()
        assertEquals(setOf(SettingKey.MotionMode), harness.state.kept.keys)
        toaster.end(ToastEnd.TimedOut, nth = 1)
        advanceUntilIdle()
        assertEquals(emptyMap(), harness.state.kept)
    }

    /** A failure that arrives while another failure's toast is being sent loses neither (S520). */
    @Test
    fun aFailureArrivingWhileAnotherToastIsBeingSentLosesNeither() = runTest {
        val toaster = RecordingToaster()
        val harness = harness(toaster = toaster)
        advanceUntilIdle()
        store.writeFailure = AppError.Storage
        toaster.onShow = { if (toaster.shown.size == 1) harness.dispatch(AppearanceIntent.Choose(reduced)) }

        harness.dispatch(AppearanceIntent.Choose(dark))
        advanceUntilIdle()

        assertEquals(2, toaster.shown.size)
        assertEquals(setOf(SettingKey.ThemeMode, SettingKey.MotionMode), harness.state.kept.keys)
        toaster.end(ToastEnd.Closed, nth = 1)
        toaster.end(ToastEnd.Closed, nth = 0)
        advanceUntilIdle()
        assertEquals(emptyMap(), harness.state.kept)
    }

    /** A toast of an earlier failure that ends late must not release the choice of a later failure (S568). */
    @Test
    fun aLateEndOfAnEarlierFailuresToastKeepsTheLaterOne() = runTest {
        val toaster = RecordingToaster()
        val harness = harness(toaster = toaster)
        advanceUntilIdle()
        fail(harness, dark)
        fail(harness, dark)

        toaster.end(ToastEnd.Removed, nth = 0)
        advanceUntilIdle()
        assertEquals(dark, harness.state.keptChange(SettingKey.ThemeMode))

        toaster.end(ToastEnd.Closed, nth = 1)
        advanceUntilIdle()
        assertEquals(emptyMap(), harness.state.kept)
    }

    /** Saves of one setting are applied in the order they were made, even though a failed one waits (MVI-12). */
    @Test
    fun aWaitingFailureDoesNotHoldBackALaterSaveOfTheSameSetting() = runTest {
        val toaster = RecordingToaster()
        val harness = harness(toaster = toaster)
        advanceUntilIdle()
        fail(harness, dark)

        store.writeFailure = null
        harness.dispatch(AppearanceIntent.Choose(SettingChange.Theme(ThemeChoice.Light)))
        advanceUntilIdle()

        assertEquals(ThemeChoice.Light, harness.state.theme)
        assertEquals(emptyMap(), harness.state.kept)
    }

    @Test
    fun aFailedSaveOfOneSettingDoesNotMoveAnother() = runTest {
        val harness = harness()
        advanceUntilIdle()
        store.writeFailure = AppError.Storage
        harness.dispatch(AppearanceIntent.Choose(dark))
        advanceUntilIdle()
        store.writeFailure = null

        harness.dispatch(AppearanceIntent.Choose(SettingChange.Motion(MotionChoice.Reduced)))
        advanceUntilIdle()

        assertEquals(dark, harness.state.keptChange(SettingKey.ThemeMode))
        assertEquals(MotionChoice.Reduced, harness.state.motion)
    }

    @Test
    fun choosingALanguageClosesTheSheetWhetherOrNotItSaves() = runTest {
        val harness = harness()
        advanceUntilIdle()
        val arabic = SettingChange.Language(LanguageChoice.Arabic)

        harness.dispatch(AppearanceIntent.OpenLanguageSheet)
        advanceUntilIdle()
        assertEquals(true, harness.state.languageSheetOpen)
        harness.dispatch(AppearanceIntent.Choose(arabic))
        advanceUntilIdle()
        assertEquals(false, harness.state.languageSheetOpen)
        assertEquals(LanguageChoice.Arabic, harness.state.language)

        store.writeFailure = AppError.Storage
        harness.dispatch(AppearanceIntent.OpenLanguageSheet)
        advanceUntilIdle()
        harness.dispatch(AppearanceIntent.Choose(SettingChange.Language(LanguageChoice.English)))
        advanceUntilIdle()
        assertEquals(false, harness.state.languageSheetOpen)
        assertEquals(LanguageChoice.English, harness.state.shownLanguage)
    }

    @Test
    fun theSheetClosesOnItsOwn() = runTest {
        val harness = harness()
        advanceUntilIdle()
        harness.dispatch(AppearanceIntent.OpenLanguageSheet)
        advanceUntilIdle()

        harness.dispatch(AppearanceIntent.CloseLanguageSheet)
        advanceUntilIdle()

        assertEquals(defaults, harness.state)
    }

    /** Saves of one setting are applied in the order they were made (MVI-12). */
    @Test
    fun twoQuickSavesOfOneSettingEndOnTheLastOne() = runTest {
        val harness = harness()
        advanceUntilIdle()

        harness.dispatch(AppearanceIntent.Choose(SettingChange.Theme(ThemeChoice.Light)))
        harness.dispatch(AppearanceIntent.Choose(dark))
        advanceUntilIdle()

        assertEquals(ThemeChoice.Dark, harness.state.theme)
        assertEquals("dark", store.valueOf(SettingKey.ThemeMode))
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

        harness.dispatch(AppearanceIntent.Choose(dark))
        advanceUntilIdle()

        assertEquals(listOf(AppearanceNotice.DidNotSave(dark)), harness.state.notices.map { it.notice })
        assertEquals(emptyMap(), harness.state.kept)
        assertEquals(ThemeChoice.System, harness.state.shownTheme)
        assertEquals(1, harness.failures.size)

        harness.dispatch(AppearanceIntent.Back)
        advanceUntilIdle()
        assertEquals(listOf<FakeSettingsNavigation.Call>(FakeSettingsNavigation.Call.LeaveAppearance), navigation.calls)
    }

    /** Failure, then "Try again" whose save throws: nothing stays kept on a value that was never stored (S520). */
    @Test
    fun aRetryThatThrowsAfterAFailedSaveClearsTheKeptChoiceAndShowsTheNotice() = runTest {
        val toaster = RecordingToaster()
        val toasts = SettingsToasts<AppearanceIntent>(toaster)
        val flaky = ThrowingStore(throws = false)
        val harness = harness(flaky, toaster, toasts)
        advanceUntilIdle()
        store.writeFailure = AppError.Storage
        harness.dispatch(AppearanceIntent.Choose(dark))
        advanceUntilIdle()
        assertEquals(dark, harness.state.keptChange(SettingKey.ThemeMode))

        flaky.throws = true
        val action = assertNotNull(toaster.action())
        toaster.end(ToastEnd.Acted)
        action.onAction()
        harness.dispatch(toasts.retries.first())
        advanceUntilIdle()

        assertEquals(emptyMap(), harness.state.kept)
        assertEquals(ThemeChoice.System, harness.state.shownTheme)
        assertEquals(listOf(AppearanceNotice.DidNotSave(dark)), harness.state.notices.map { it.notice })
        assertEquals(1, harness.failures.size)
    }

    /** MVI-10: two saves that throw in one frame leave two notices, and neither replaces the other. */
    @Test
    fun twoThrownSavesInOneFrameAreBothKeptAsNotices() = runTest {
        val harness = harness(ThrowingStore(throws = true))
        advanceUntilIdle()

        harness.dispatch(AppearanceIntent.Choose(dark))
        harness.dispatch(AppearanceIntent.Choose(reduced))
        advanceUntilIdle()

        assertEquals(
            setOf(AppearanceNotice.DidNotSave(dark), AppearanceNotice.DidNotSave(reduced)),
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

        harness.dispatch(AppearanceIntent.Choose(dark))
        harness.dispatch(AppearanceIntent.Retry)
        advanceUntilIdle()

        assertEquals(
            setOf(AppearanceNotice.DidNotSave(dark), AppearanceNotice.RefreshFailed),
            harness.state.notices.map { it.notice }.toSet(),
        )
        assertEquals(2, harness.state.notices.size)
    }

    /** MVI-10: a second throw dispatched with the first notice's dismissal keeps the second and removes the first. */
    @Test
    fun aSecondThrowBetweenTheSendAndTheDismissalIsKept() = runTest {
        val harness = harness(ThrowingStore(throws = true))
        advanceUntilIdle()
        harness.dispatch(AppearanceIntent.Choose(dark))
        advanceUntilIdle()
        assertEquals(listOf(AppearanceNotice.DidNotSave(dark)), harness.state.notices.map { it.notice })

        harness.dispatch(AppearanceIntent.Choose(reduced))
        harness.dispatch(AppearanceIntent.DismissNotice(0))
        advanceUntilIdle()

        assertEquals(listOf(AppearanceNotice.DidNotSave(reduced)), harness.state.notices.map { it.notice })
    }

    /** MVI-10: two dismissals in one frame each remove their own notice; none is dropped. */
    @Test
    fun twoDismissalsInOneFrameEachRemoveTheirOwnNotice() = runTest {
        val harness = harness(ThrowingStore(throws = true))
        advanceUntilIdle()
        harness.dispatch(AppearanceIntent.Choose(dark))
        harness.dispatch(AppearanceIntent.Choose(reduced))
        advanceUntilIdle()

        harness.dispatch(AppearanceIntent.DismissNotice(0))
        harness.dispatch(AppearanceIntent.DismissNotice(1))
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

        assertEquals(AppearanceState(phase = ScreenPhase.Error(ScreenError.Unexpected)), harness.state)
        assertEquals(1, harness.failures.size)
    }

    @Test
    fun backGoesBack() = runTest {
        val harness = harness()
        advanceUntilIdle()

        harness.dispatch(AppearanceIntent.Back)
        advanceUntilIdle()

        assertEquals(listOf<FakeSettingsNavigation.Call>(FakeSettingsNavigation.Call.LeaveAppearance), navigation.calls)
    }

    /** Taps in the same event navigate once. */
    @Test
    fun backsInTheSameEventNavigateOnce() = runTest {
        val harness = harness()
        advanceUntilIdle()

        harness.dispatch(AppearanceIntent.Back)
        harness.dispatch(AppearanceIntent.Back)
        advanceUntilIdle()

        assertEquals(listOf<FakeSettingsNavigation.Call>(FakeSettingsNavigation.Call.LeaveAppearance), navigation.calls)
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
