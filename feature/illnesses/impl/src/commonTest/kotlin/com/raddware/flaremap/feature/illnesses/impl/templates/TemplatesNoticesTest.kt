package com.raddware.flaremap.feature.illnesses.impl.templates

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

/** The screen's notice is a toast whose action loads again, sent once and then cleared (MVI-10). */
class TemplatesNoticesTest {
    @Test
    fun theRefreshFailureIsAnErrorToastWhoseTryAgainIsRetry() {
        val intents = mutableListOf<TemplatesIntent>()
        val toast = TemplatesNotice.RefreshFailed.toast { intents += it }

        assertIs<Toast.Error>(toast)
        assertEquals(EnglishIllnessesStrings.templatesDidNotUpdate, toast.message.resolve(AppLanguage.English))
        assertEquals(ArabicIllnessesStrings.templatesDidNotUpdate, toast.message.resolve(AppLanguage.Arabic))
        val action = assertNotNull(toast.action)
        assertEquals(EnglishIllnessesStrings.tryAgain, action.label.resolve(AppLanguage.English))
        assertEquals(ArabicIllnessesStrings.tryAgain, action.label.resolve(AppLanguage.Arabic))
        assertEquals(ToastActionIcon.Retry, action.icon)

        action.onAction()
        assertEquals(listOf<TemplatesIntent>(TemplatesIntent.Retry), intents)
    }

    @Test
    fun aNoticeIsSentOnceAndThenClearedAndNoNoticeSendsNothing() = runComposeUiTest {
        val toaster = RecordingToaster()
        val intents = mutableListOf<TemplatesIntent>()
        var notice by mutableStateOf<TemplatesNotice?>(null)
        val toasts = TemplatesToasts(toaster)
        setContent { SendTemplatesNotice(notice, toasts) { intents += it } }
        waitForIdle()
        assertEquals(emptyList(), toaster.shown)

        notice = TemplatesNotice.RefreshFailed
        waitForIdle()
        assertEquals(1, toaster.shown.size)
        assertEquals(listOf<TemplatesIntent>(TemplatesIntent.DismissNotice), intents)

        notice = null
        waitForIdle()
        assertEquals(1, toaster.shown.size)
        assertEquals(listOf<TemplatesIntent>(TemplatesIntent.DismissNotice), intents)
    }
}
