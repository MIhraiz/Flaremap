package com.raddware.flaremap.feature.settings.impl.appearance

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.v2.runComposeUiTest
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.toast.Toast
import com.raddware.flaremap.core.toast.ToastActionIcon
import com.raddware.flaremap.feature.settings.impl.ArabicSettingsStrings
import com.raddware.flaremap.feature.settings.impl.EnglishSettingsStrings
import com.raddware.flaremap.feature.settings.impl.NoticeEntry
import com.raddware.flaremap.feature.settings.impl.RecordingToaster
import com.raddware.flaremap.feature.settings.impl.SettingsToasts
import com.raddware.flaremap.feature.settings.impl.choice.MotionChoice
import com.raddware.flaremap.feature.settings.impl.choice.SettingChange
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull

/**
 * Appearance's notices are Error toasts with "Try again" (owner, 2026-12-13, S520; S408), sent once and then cleared;
 * a failed save's toast has the same shape and is sent by the Processor.
 */
class AppearanceNoticesTest {
    private val reduced = SettingChange.Motion(MotionChoice.Reduced)

    @Test
    fun theRefreshFailureIsAnErrorToastWhoseTryAgainIsRetry() {
        val intents = mutableListOf<AppearanceIntent>()
        val toast = AppearanceNotice.RefreshFailed.toast { intents += it }

        assertIs<Toast.Error>(toast)
        assertEquals(EnglishSettingsStrings.didNotUpdate, toast.message.resolve(AppLanguage.English))
        assertEquals(ArabicSettingsStrings.didNotUpdate, toast.message.resolve(AppLanguage.Arabic))
        val action = assertNotNull(toast.action)
        assertEquals(EnglishSettingsStrings.tryAgain, action.label.resolve(AppLanguage.English))
        assertEquals(ToastActionIcon.Retry, action.icon)

        action.onAction()
        assertEquals(listOf<AppearanceIntent>(AppearanceIntent.Retry), intents)
    }

    /** F1: "Motion did not change to Reduced", and "Try again" sends the same choice again. */
    @Test
    fun aFailedSaveNamesTheChoiceAndTryAgainChoosesItAgain() = runTest {
        val toasts = SettingsToasts<AppearanceIntent>(RecordingToaster())
        val toast = didNotSaveToast(reduced, toasts)

        assertIs<Toast.Error>(toast)
        assertEquals("Motion did not change to Reduced", toast.message.resolve(AppLanguage.English))
        val action = assertNotNull(toast.action)
        assertEquals(EnglishSettingsStrings.tryAgain, action.label.resolve(AppLanguage.English))
        assertEquals(ToastActionIcon.Retry, action.icon)

        action.onAction()
        assertEquals(AppearanceIntent.Choose(reduced), toasts.retries.first())
    }

    /** A save that threw is a notice: the same toast, sent once, and its "Try again" tries the change again. */
    @Test
    fun aSaveThatThrewIsANoticeWhoseToastNamesTheChoiceAndTriesAgain() = runComposeUiTest {
        val toaster = RecordingToaster()
        val intents = mutableListOf<AppearanceIntent>()
        var notices by mutableStateOf<List<NoticeEntry<AppearanceNotice>>>(emptyList())
        setContent { SendAppearanceNotices(notices, SettingsToasts<AppearanceIntent>(toaster)) { intents += it } }

        notices = listOf(NoticeEntry<AppearanceNotice>(0, AppearanceNotice.DidNotSave(reduced)))
        waitForIdle()

        val toast = assertIs<Toast.Error>(toaster.shown.single())
        assertEquals("Motion did not change to Reduced", toast.message.resolve(AppLanguage.English))
        assertEquals(listOf<AppearanceIntent>(AppearanceIntent.DismissNotice(0)), intents)
        assertNotNull(toast.action).onAction()
        assertEquals(AppearanceIntent.Choose(reduced), intents.last())
    }

    @Test
    fun aNoticeIsSentOnceAndThenDismissedAndNoNoticeSendsNothing() = runComposeUiTest {
        val toaster = RecordingToaster()
        val intents = mutableListOf<AppearanceIntent>()
        var notices by mutableStateOf<List<NoticeEntry<AppearanceNotice>>>(emptyList())
        val toasts = SettingsToasts<AppearanceIntent>(toaster)
        setContent { SendAppearanceNotices(notices, toasts) { intents += it } }
        waitForIdle()
        assertEquals(emptyList(), toaster.shown)

        notices = listOf(NoticeEntry<AppearanceNotice>(0, AppearanceNotice.RefreshFailed))
        waitForIdle()
        assertEquals(1, toaster.shown.size)
        assertEquals(listOf<AppearanceIntent>(AppearanceIntent.DismissNotice(0)), intents)

        notices = emptyList()
        waitForIdle()
        assertEquals(1, toaster.shown.size)
        assertEquals(listOf<AppearanceIntent>(AppearanceIntent.DismissNotice(0)), intents)
    }

    /** MVI-10: two notices in one frame are each sent once and each dismissed by its number. */
    @Test
    fun twoNoticesInOneFrameAreEachSentOnceAndDismissedByNumber() = runComposeUiTest {
        val toaster = RecordingToaster()
        val intents = mutableListOf<AppearanceIntent>()
        val notices by mutableStateOf(
            listOf(
                NoticeEntry<AppearanceNotice>(0, AppearanceNotice.DidNotSave(reduced)),
                NoticeEntry<AppearanceNotice>(1, AppearanceNotice.RefreshFailed),
            ),
        )
        setContent { SendAppearanceNotices(notices, SettingsToasts<AppearanceIntent>(toaster)) { intents += it } }
        waitForIdle()

        assertEquals(2, toaster.shown.size)
        assertEquals(
            listOf<AppearanceIntent>(AppearanceIntent.DismissNotice(0), AppearanceIntent.DismissNotice(1)),
            intents,
        )
    }

    /** MVI-10: a notice that arrives between a send and its dismissal is sent once, and the first is not sent again. */
    @Test
    fun aSecondNoticeBetweenTheSendAndTheDismissalIsSentAndTheFirstIsNotSentAgain() = runComposeUiTest {
        val toaster = RecordingToaster()
        val intents = mutableListOf<AppearanceIntent>()
        val first = AppearanceNotice.DidNotSave(reduced)
        var notices by mutableStateOf(listOf(NoticeEntry<AppearanceNotice>(0, first)))
        setContent { SendAppearanceNotices(notices, SettingsToasts<AppearanceIntent>(toaster)) { intents += it } }
        waitForIdle()
        assertEquals(1, toaster.shown.size)

        notices = listOf(NoticeEntry<AppearanceNotice>(0, first), NoticeEntry<AppearanceNotice>(1, first))
        waitForIdle()
        assertEquals(2, toaster.shown.size)
        assertEquals(
            listOf<AppearanceIntent>(AppearanceIntent.DismissNotice(0), AppearanceIntent.DismissNotice(1)),
            intents,
        )

        notices = listOf(NoticeEntry<AppearanceNotice>(1, first))
        waitForIdle()
        assertEquals(2, toaster.shown.size)
    }

    /** MVI-10: the removal of a sent notice and a new equal notice, reduced before the next composition, are two. */
    @Test
    fun aNoticeEqualToOneJustRemovedIsSentAgain() = runComposeUiTest {
        val toaster = RecordingToaster()
        val intents = mutableListOf<AppearanceIntent>()
        val first = AppearanceNotice.DidNotSave(reduced)
        var notices by mutableStateOf(listOf(NoticeEntry<AppearanceNotice>(0, first)))
        setContent { SendAppearanceNotices(notices, SettingsToasts<AppearanceIntent>(toaster)) { intents += it } }
        waitForIdle()
        assertEquals(1, toaster.shown.size)

        notices = listOf(NoticeEntry<AppearanceNotice>(1, first))
        waitForIdle()

        assertEquals(2, toaster.shown.size)
        assertEquals(
            listOf<AppearanceIntent>(AppearanceIntent.DismissNotice(0), AppearanceIntent.DismissNotice(1)),
            intents,
        )
    }
}
