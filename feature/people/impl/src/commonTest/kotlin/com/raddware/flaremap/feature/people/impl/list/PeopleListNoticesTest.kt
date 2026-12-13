package com.raddware.flaremap.feature.people.impl.list

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.v2.runComposeUiTest
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.toast.Toast
import com.raddware.flaremap.core.toast.ToastActionIcon
import com.raddware.flaremap.feature.people.impl.ArabicPeopleStrings
import com.raddware.flaremap.feature.people.impl.EnglishPeopleStrings
import com.raddware.flaremap.feature.people.impl.RecordingToaster
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull

/**
 * The refresh failure is a toast with "Try again" (owner, 2026-12-13), of the Error kind (S408, integrator's choice),
 * sent once and then cleared.
 */
class PeopleListNoticesTest {
    @Test
    fun theRefreshFailureIsAnErrorToastWhoseTryAgainIsRetry() {
        val intents = mutableListOf<PeopleListIntent>()
        val toast = PeopleListNotice.RefreshFailed.toast { intents += it }

        assertIs<Toast.Error>(toast)
        assertEquals(EnglishPeopleStrings.didNotUpdate, toast.message.resolve(AppLanguage.English))
        assertEquals(ArabicPeopleStrings.didNotUpdate, toast.message.resolve(AppLanguage.Arabic))
        val action = assertNotNull(toast.action)
        assertEquals(EnglishPeopleStrings.tryAgain, action.label.resolve(AppLanguage.English))
        assertEquals(ArabicPeopleStrings.tryAgain, action.label.resolve(AppLanguage.Arabic))
        assertEquals(ToastActionIcon.Retry, action.icon)

        action.onAction()
        assertEquals(listOf<PeopleListIntent>(PeopleListIntent.Retry), intents)
    }

    @Test
    fun aNoticeIsSentOnceAndThenDismissedAndNoNoticeSendsNothing() = runComposeUiTest {
        val toaster = RecordingToaster()
        val intents = mutableListOf<PeopleListIntent>()
        var notice by mutableStateOf<PeopleListNotice?>(null)
        val toasts = PeopleListToasts(toaster)
        setContent { SendPeopleListNotice(notice, toasts) { intents += it } }
        waitForIdle()
        assertEquals(emptyList(), toaster.shown)

        notice = PeopleListNotice.RefreshFailed
        waitForIdle()
        assertEquals(1, toaster.shown.size)
        assertEquals(listOf<PeopleListIntent>(PeopleListIntent.DismissNotice), intents)

        notice = null
        waitForIdle()
        assertEquals(1, toaster.shown.size)
        assertEquals(listOf<PeopleListIntent>(PeopleListIntent.DismissNotice), intents)
    }
}
