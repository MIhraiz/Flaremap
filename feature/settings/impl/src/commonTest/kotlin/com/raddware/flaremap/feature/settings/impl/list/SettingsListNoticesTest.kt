package com.raddware.flaremap.feature.settings.impl.list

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
import com.raddware.flaremap.feature.settings.impl.choice.SettingChange
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull

/** The list's notices are Error toasts with "Try again" (owner, 2026-12-13, S520; S408), sent once and then cleared. */
class SettingsListNoticesTest {
    private val off = SettingChange.Haptics(on = false)

    @Test
    fun theRefreshFailureIsAnErrorToastWhoseTryAgainIsRetry() {
        val intents = mutableListOf<SettingsListIntent>()
        val toast = SettingsListNotice.RefreshFailed.toast { intents += it }

        assertIs<Toast.Error>(toast)
        assertEquals(EnglishSettingsStrings.didNotUpdate, toast.message.resolve(AppLanguage.English))
        val action = assertNotNull(toast.action)
        assertEquals(ToastActionIcon.Retry, action.icon)

        action.onAction()
        assertEquals(listOf<SettingsListIntent>(SettingsListIntent.Retry), intents)
    }

    @Test
    fun aFailedSaveNamesThePositionAndTryAgainSetsItAgain() = runTest {
        val toasts = SettingsToasts<SettingsListIntent>(RecordingToaster())
        val toast = didNotSaveToast(off, toasts)

        assertIs<Toast.Error>(toast)
        assertEquals(EnglishSettingsStrings.hapticsDidNotTurnOff, toast.message.resolve(AppLanguage.English))
        assertEquals(ArabicSettingsStrings.hapticsDidNotTurnOff, toast.message.resolve(AppLanguage.Arabic))
        assertNotNull(toast.action).onAction()
        assertEquals(SettingsListIntent.SetHaptics(on = false), toasts.retries.first())

        val on = didNotSaveToast(SettingChange.Haptics(on = true), toasts)
        assertEquals(
            EnglishSettingsStrings.hapticsDidNotTurnOn,
            assertIs<Toast.Error>(on).message.resolve(AppLanguage.English),
        )
    }

    /** A save that threw is a notice: the same toast, sent once, and its "Try again" tries the change again. */
    @Test
    fun aSaveThatThrewIsANoticeWhoseToastNamesTheChoiceAndTriesAgain() = runComposeUiTest {
        val toaster = RecordingToaster()
        val intents = mutableListOf<SettingsListIntent>()
        var notices by mutableStateOf<List<NoticeEntry<SettingsListNotice>>>(emptyList())
        setContent { SendSettingsListNotices(notices, SettingsToasts<SettingsListIntent>(toaster)) { intents += it } }

        notices = listOf(NoticeEntry<SettingsListNotice>(0, SettingsListNotice.DidNotSave(off)))
        waitForIdle()

        val toast = assertIs<Toast.Error>(toaster.shown.single())
        assertEquals(EnglishSettingsStrings.hapticsDidNotTurnOff, toast.message.resolve(AppLanguage.English))
        assertEquals(listOf<SettingsListIntent>(SettingsListIntent.DismissNotice(0)), intents)
        assertNotNull(toast.action).onAction()
        assertEquals(SettingsListIntent.SetHaptics(on = false), intents.last())
    }

    @Test
    fun aNoticeIsSentOnceAndThenDismissedAndNoNoticeSendsNothing() = runComposeUiTest {
        val toaster = RecordingToaster()
        val intents = mutableListOf<SettingsListIntent>()
        var notices by mutableStateOf<List<NoticeEntry<SettingsListNotice>>>(emptyList())
        val toasts = SettingsToasts<SettingsListIntent>(toaster)
        setContent { SendSettingsListNotices(notices, toasts) { intents += it } }
        waitForIdle()
        assertEquals(emptyList(), toaster.shown)

        notices = listOf(NoticeEntry<SettingsListNotice>(0, SettingsListNotice.RefreshFailed))
        waitForIdle()
        assertEquals(1, toaster.shown.size)
        assertEquals(listOf<SettingsListIntent>(SettingsListIntent.DismissNotice(0)), intents)

        notices = emptyList()
        waitForIdle()
        assertEquals(1, toaster.shown.size)
        assertEquals(listOf<SettingsListIntent>(SettingsListIntent.DismissNotice(0)), intents)
    }

    /** MVI-10: two notices in one frame are each sent once and each dismissed by its number. */
    @Test
    fun twoNoticesInOneFrameAreEachSentOnceAndDismissedByNumber() = runComposeUiTest {
        val toaster = RecordingToaster()
        val intents = mutableListOf<SettingsListIntent>()
        val notices by mutableStateOf(
            listOf(
                NoticeEntry<SettingsListNotice>(0, SettingsListNotice.DidNotSave(off)),
                NoticeEntry<SettingsListNotice>(1, SettingsListNotice.RefreshFailed),
            ),
        )
        setContent { SendSettingsListNotices(notices, SettingsToasts<SettingsListIntent>(toaster)) { intents += it } }
        waitForIdle()

        assertEquals(2, toaster.shown.size)
        assertEquals(
            listOf<SettingsListIntent>(SettingsListIntent.DismissNotice(0), SettingsListIntent.DismissNotice(1)),
            intents,
        )
    }

    /** MVI-10: a notice that arrives between a send and its dismissal is sent once, and the first is not sent again. */
    @Test
    fun aSecondNoticeBetweenTheSendAndTheDismissalIsSentAndTheFirstIsNotSentAgain() = runComposeUiTest {
        val toaster = RecordingToaster()
        val intents = mutableListOf<SettingsListIntent>()
        val first = SettingsListNotice.DidNotSave(off)
        var notices by mutableStateOf(listOf(NoticeEntry<SettingsListNotice>(0, first)))
        setContent { SendSettingsListNotices(notices, SettingsToasts<SettingsListIntent>(toaster)) { intents += it } }
        waitForIdle()
        assertEquals(1, toaster.shown.size)

        notices = listOf(NoticeEntry<SettingsListNotice>(0, first), NoticeEntry<SettingsListNotice>(1, first))
        waitForIdle()
        assertEquals(2, toaster.shown.size)
        assertEquals(
            listOf<SettingsListIntent>(SettingsListIntent.DismissNotice(0), SettingsListIntent.DismissNotice(1)),
            intents,
        )

        notices = listOf(NoticeEntry<SettingsListNotice>(1, first))
        waitForIdle()
        assertEquals(2, toaster.shown.size)
    }

    /** MVI-10: the removal of a sent notice and a new equal notice, reduced before the next composition, are two. */
    @Test
    fun aNoticeEqualToOneJustRemovedIsSentAgain() = runComposeUiTest {
        val toaster = RecordingToaster()
        val intents = mutableListOf<SettingsListIntent>()
        val first = SettingsListNotice.DidNotSave(off)
        var notices by mutableStateOf(listOf(NoticeEntry<SettingsListNotice>(0, first)))
        setContent { SendSettingsListNotices(notices, SettingsToasts<SettingsListIntent>(toaster)) { intents += it } }
        waitForIdle()
        assertEquals(1, toaster.shown.size)

        notices = listOf(NoticeEntry<SettingsListNotice>(1, first))
        waitForIdle()

        assertEquals(2, toaster.shown.size)
        assertEquals(
            listOf<SettingsListIntent>(SettingsListIntent.DismissNotice(0), SettingsListIntent.DismissNotice(1)),
            intents,
        )
    }
}
