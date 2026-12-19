package com.raddware.flaremap.feature.today.impl.today

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.lifecycle.ViewModelStore
import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.mvi.StoreConfig
import com.raddware.flaremap.core.testing.TestAppDispatchers
import com.raddware.flaremap.core.toast.Toast
import com.raddware.flaremap.core.toast.ToastActionIcon
import com.raddware.flaremap.feature.today.impl.ArabicTodayStrings
import com.raddware.flaremap.feature.today.impl.EnglishTodayStrings
import com.raddware.flaremap.feature.today.impl.FakeTodayNavigation
import com.raddware.flaremap.feature.today.impl.RecordingToaster
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull

/** The refresh failure is an Error toast with "Try again", sent once and then cleared (MVI-10). */
class TodayNoticesTest {
    @Test
    fun theRefreshFailureIsAnErrorToastWhoseTryAgainIsRetry() {
        val intents = mutableListOf<TodayIntent>()
        val toast = TodayNotice.RefreshFailed.toast { intents += it }

        assertIs<Toast.Error>(toast)
        assertEquals(EnglishTodayStrings.didNotLoad, toast.message.resolve(AppLanguage.English))
        assertEquals(ArabicTodayStrings.didNotLoad, toast.message.resolve(AppLanguage.Arabic))
        val action = assertNotNull(toast.action)
        assertEquals(EnglishTodayStrings.tryAgain, action.label.resolve(AppLanguage.English))
        assertEquals(ArabicTodayStrings.tryAgain, action.label.resolve(AppLanguage.Arabic))
        assertEquals(ToastActionIcon.Retry, action.icon)

        action.onAction()
        assertEquals(listOf<TodayIntent>(TodayIntent.Retry), intents)
    }

    @Test
    fun aNoticeIsSentOnceAndThenDismissedAndNoNoticeSendsNothing() = runComposeUiTest {
        val toaster = RecordingToaster()
        val intents = mutableListOf<TodayIntent>()
        var notice by mutableStateOf<TodayNotice?>(null)
        val toasts = TodayToasts(toaster)
        setContent { SendTodayNotice(notice, toasts) { intents += it } }
        waitForIdle()
        assertEquals(emptyList(), toaster.shown)

        notice = TodayNotice.RefreshFailed
        waitForIdle()
        assertEquals(1, toaster.shown.size)
        assertEquals(listOf<TodayIntent>(TodayIntent.DismissNotice), intents)

        notice = null
        waitForIdle()
        assertEquals(1, toaster.shown.size)
        assertEquals(listOf<TodayIntent>(TodayIntent.DismissNotice), intents)
    }

    /** An Error toast stays until it is closed, so it is withdrawn when the person has loaded again, and not before. */
    @Test
    fun theToastIsWithdrawnOnlyOnceThePersonHasLoadedAgain() = runComposeUiTest {
        val toaster = RecordingToaster()
        val toasts = TodayToasts(toaster)
        val toast = TodayNotice.RefreshFailed.toast {}
        var isOutOfDate by mutableStateOf(true)
        setContent { WithdrawTodayNotice(isOutOfDate, toasts) }
        toasts.show(toast)
        waitForIdle()
        assertEquals(emptyList(), toaster.dismissed)

        isOutOfDate = false
        waitForIdle()
        assertEquals(listOf(toast), toaster.dismissed)
    }

    /** Both effects over the real Store, as the entry composes them: one toast, gone once the person loads (S972). */
    @Test
    fun aFailureAndARecoveryOfTheSourceShowOneToastAndWithdrawIt() = runComposeUiTest {
        val toaster = RecordingToaster()
        val source = BreakingActivePerson(person = null)
        val scheduler = TestCoroutineScheduler()
        val viewModel = TodayViewModel(
            source,
            FakeTodayNavigation(),
            StoreConfig(failFast = true) {},
            TestAppDispatchers(scheduler),
            toaster,
        )
        val store = ViewModelStore().apply { put("today", viewModel) }
        setContent {
            val state by viewModel.state.collectAsState()
            SendTodayNotice(state.notice, viewModel.toasts, viewModel::dispatch)
            WithdrawTodayNotice(state.isOutOfDate, viewModel.toasts)
        }
        // The Store runs, the effects see its State, and the Store takes what they sent.
        fun settle() {
            scheduler.runCurrent()
            waitForIdle()
            scheduler.runCurrent()
            waitForIdle()
        }
        settle()

        source.result.value = Outcome.Failure(AppError.Storage)
        settle()
        scheduler.advanceTimeBy(ActivePersonReadPause)
        settle()
        assertEquals(1, toaster.shown.size)
        assertEquals(emptyList(), toaster.dismissed)

        source.result.value = Outcome.Success(null)
        scheduler.advanceTimeBy(ActivePersonReadPause)
        settle()
        assertEquals(1, toaster.shown.size)
        assertEquals(toaster.shown, toaster.dismissed)
        store.clear()
    }

    /** Today's entry stays as long as the app does, so its toasts would pile up. */
    @Test
    fun aNewToastTakesTheEarlierOnesPlace() {
        val toaster = RecordingToaster()
        val toasts = TodayToasts(toaster)
        val first = TodayNotice.RefreshFailed.toast {}
        val second = TodayNotice.RefreshFailed.toast {}

        toasts.show(first)
        assertEquals(emptyList(), toaster.dismissed)
        toasts.show(second)

        assertEquals(listOf(first, second), toaster.shown)
        assertEquals(listOf(first), toaster.dismissed)
    }
}
