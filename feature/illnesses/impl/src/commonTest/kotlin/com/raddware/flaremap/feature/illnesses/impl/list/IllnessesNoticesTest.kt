package com.raddware.flaremap.feature.illnesses.impl.list

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.v2.runComposeUiTest
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.toast.Toast
import com.raddware.flaremap.core.toast.ToastActionIcon
import com.raddware.flaremap.feature.illnesses.impl.ArabicIllnessesStrings
import com.raddware.flaremap.feature.illnesses.impl.EnglishIllnessesStrings
import com.raddware.flaremap.feature.illnesses.impl.RecordingToaster
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull

/** The list's notices are toasts whose action loads again (owner, 2026-12-13), sent once and then cleared. */
class IllnessesNoticesTest {
    @Test
    fun theRefreshFailureIsAnErrorToastWhoseTryAgainIsRetry() {
        val intents = mutableListOf<IllnessesIntent>()
        val toast = IllnessesNotice.RefreshFailed.toast { intents += it }

        assertIs<Toast.Error>(toast)
        assertEquals(EnglishIllnessesStrings.didNotUpdate, toast.message.resolve(AppLanguage.English))
        assertEquals(ArabicIllnessesStrings.didNotUpdate, toast.message.resolve(AppLanguage.Arabic))
        val action = assertNotNull(toast.action)
        assertEquals(EnglishIllnessesStrings.tryAgain, action.label.resolve(AppLanguage.English))
        assertEquals(ArabicIllnessesStrings.tryAgain, action.label.resolve(AppLanguage.Arabic))
        assertEquals(ToastActionIcon.Retry, action.icon)

        action.onAction()
        assertEquals(listOf<IllnessesIntent>(IllnessesIntent.Retry), intents)
    }

    @Test
    fun aRemovedIllnessIsAWarningToastWhoseReloadIsRetry() {
        val intents = mutableListOf<IllnessesIntent>()
        val toast = IllnessesNotice.IllnessGone.toast { intents += it }

        assertIs<Toast.Warning>(toast)
        assertEquals(EnglishIllnessesStrings.illnessRemoved, toast.message.resolve(AppLanguage.English))
        assertEquals(ArabicIllnessesStrings.illnessRemoved, toast.message.resolve(AppLanguage.Arabic))
        val action = assertNotNull(toast.action)
        assertEquals(EnglishIllnessesStrings.reload, action.label.resolve(AppLanguage.English))
        assertEquals(ArabicIllnessesStrings.reload, action.label.resolve(AppLanguage.Arabic))

        action.onAction()
        assertEquals(listOf<IllnessesIntent>(IllnessesIntent.Retry), intents)
    }

    @Test
    fun aNoticeIsSentOnceAndThenClearedAndNoNoticeSendsNothing() = runComposeUiTest {
        val toaster = RecordingToaster()
        val intents = mutableListOf<IllnessesIntent>()
        var notice by mutableStateOf<IllnessesNotice?>(null)
        val toasts = IllnessesToasts(toaster)
        setContent { SendIllnessesNotice(notice, toasts) { intents += it } }
        waitForIdle()
        assertEquals(emptyList(), toaster.shown)

        notice = IllnessesNotice.IllnessGone
        waitForIdle()
        assertEquals(1, toaster.shown.size)
        assertEquals(listOf<IllnessesIntent>(IllnessesIntent.DismissNotice), intents)

        notice = null
        waitForIdle()
        assertEquals(1, toaster.shown.size)
        assertEquals(listOf<IllnessesIntent>(IllnessesIntent.DismissNotice), intents)
    }
}
