package com.raddware.flaremap.feature.settings.impl.privacy

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.v2.runComposeUiTest
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.localization.isolate
import com.raddware.flaremap.core.toast.Toast
import com.raddware.flaremap.core.toast.ToastActionIcon
import com.raddware.flaremap.feature.settings.impl.ArabicSettingsStrings
import com.raddware.flaremap.feature.settings.impl.EnglishSettingsStrings
import com.raddware.flaremap.feature.settings.impl.NoticeEntry
import com.raddware.flaremap.feature.settings.impl.RecordingToaster
import com.raddware.flaremap.feature.settings.impl.SettingsToasts
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull

/** Privacy's toasts are Error toasts with "Try again" (owner, 2026-12-13, S520; S408), in both languages. */
class PrivacyNoticesTest {
    private val lockOn = PrivacyChange.Lock(on = true)
    private val hideNoor = PrivacyChange.Hide("noor", "Noor", hidden = true)

    @Test
    fun theRefreshFailureIsAnErrorToastWhoseTryAgainIsRetry() {
        val intents = mutableListOf<PrivacyIntent>()
        val toast = assertIs<Toast.Error>(PrivacyNotice.RefreshFailed.toast { intents += it })

        assertEquals(EnglishSettingsStrings.didNotUpdate, toast.message.resolve(AppLanguage.English))
        val action = assertNotNull(toast.action)
        assertEquals(ToastActionIcon.Retry, action.icon)
        action.onAction()
        assertEquals(listOf<PrivacyIntent>(PrivacyIntent.Retry), intents)
    }

    /** Each change names itself and whether it was turning on or off, in the app's language. */
    @Test
    fun eachFailedChangeNamesWhatDidNotChange() {
        val english = mapOf(
            lockOn to "App lock did not turn on",
            PrivacyChange.Lock(on = false) to "App lock did not turn off",
            PrivacyChange.Timeout(LockTimeout.FiveMinutes) to
                EnglishSettingsStrings.didNotChange("Lock after", "5 min"),
            PrivacyChange.Mask(on = false) to "Mask the app preview did not turn off",
            hideNoor to "${isolate("Noor")} was not hidden",
            hideNoor.copy(hidden = false) to "${isolate("Noor")} was not shown",
        )
        for ((change, text) in english) {
            assertEquals(text, PrivacyDidNotChange(change).resolve(AppLanguage.English))
        }
        val arabic = ArabicSettingsStrings.privacy
        assertEquals(
            arabic.switchDidNotTurnOn(arabic.appLock),
            PrivacyDidNotChange(lockOn).resolve(AppLanguage.Arabic),
        )
        assertEquals(arabic.personNotHidden("Noor"), PrivacyDidNotChange(hideNoor).resolve(AppLanguage.Arabic))
    }

    /** S766: the two answers of an unlock that cannot be used, each its own text. */
    @Test
    fun theUnusableUnlockHasATextForEachCase() {
        assertEquals("No screen lock on this device", PrivacyMessage.NoScreenLock.resolve(AppLanguage.English))
        assertEquals(
            "App lock is not available on this device",
            PrivacyMessage.LockNotAvailable.resolve(AppLanguage.English),
        )
        assertEquals(
            ArabicSettingsStrings.privacy.noScreenLock,
            PrivacyMessage.NoScreenLock.resolve(AppLanguage.Arabic),
        )
    }

    @Test
    fun tryAgainOnAFailedSaveSendsTheSameChangeAgain() = runTest {
        val toasts = SettingsToasts<PrivacyIntent>(RecordingToaster())
        val toast = assertIs<Toast.Error>(didNotSaveToast(lockOn, toasts))

        val action = assertNotNull(toast.action)
        assertEquals(EnglishSettingsStrings.tryAgain, action.label.resolve(AppLanguage.English))
        assertEquals(ToastActionIcon.Retry, action.icon)
        action.onAction()

        assertEquals(PrivacyIntent.Change(lockOn), toasts.retries.first())
    }

    /** A save that threw is a notice: the same toast, sent once, and its "Try again" tries the change again. */
    @Test
    fun aSaveThatThrewIsSentAsAToastOnceAndDismissed() = runComposeUiTest {
        val toaster = RecordingToaster()
        val intents = mutableListOf<PrivacyIntent>()
        var notices by mutableStateOf<List<NoticeEntry<PrivacyNotice>>>(emptyList())
        setContent { SendPrivacyNotices(notices, SettingsToasts(toaster)) { intents += it } }
        waitForIdle()
        assertEquals(emptyList(), toaster.shown)

        notices = listOf(NoticeEntry<PrivacyNotice>(0, PrivacyNotice.DidNotSave(hideNoor)))
        waitForIdle()

        val toast = assertIs<Toast.Error>(toaster.shown.single())
        assertEquals(PrivacyDidNotChange(hideNoor), toast.message)
        assertEquals(listOf<PrivacyIntent>(PrivacyIntent.DismissNotice(0)), intents)
        assertNotNull(toast.action).onAction()
        assertEquals(PrivacyIntent.Change(hideNoor), intents.last())

        notices = emptyList()
        waitForIdle()
        assertEquals(1, toaster.shown.size)
    }

    /** MVI-10: two notices in one frame are each sent once and each dismissed by its number. */
    @Test
    fun twoNoticesInOneFrameAreEachSentOnceAndDismissedByNumber() = runComposeUiTest {
        val toaster = RecordingToaster()
        val intents = mutableListOf<PrivacyIntent>()
        val notices by mutableStateOf(
            listOf(
                NoticeEntry<PrivacyNotice>(0, PrivacyNotice.DidNotSave(lockOn)),
                NoticeEntry<PrivacyNotice>(1, PrivacyNotice.RefreshFailed),
            ),
        )
        setContent { SendPrivacyNotices(notices, SettingsToasts(toaster)) { intents += it } }
        waitForIdle()

        assertEquals(2, toaster.shown.size)
        assertEquals(listOf<PrivacyIntent>(PrivacyIntent.DismissNotice(0), PrivacyIntent.DismissNotice(1)), intents)
    }
}
