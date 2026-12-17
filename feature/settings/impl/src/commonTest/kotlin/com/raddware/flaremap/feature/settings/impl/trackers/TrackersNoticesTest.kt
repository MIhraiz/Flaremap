package com.raddware.flaremap.feature.settings.impl.trackers

import com.raddware.flaremap.core.data.dataStrings
import com.raddware.flaremap.core.data.trackers.TrackerKey
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.localization.isolate
import com.raddware.flaremap.core.toast.Toast
import com.raddware.flaremap.core.toast.ToastActionIcon
import com.raddware.flaremap.feature.settings.impl.ArabicSettingsStrings
import com.raddware.flaremap.feature.settings.impl.EnglishSettingsStrings
import com.raddware.flaremap.feature.settings.impl.RecordingToaster
import com.raddware.flaremap.feature.settings.impl.SettingsToasts
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull

/** Trackers' toasts are Error toasts with "Try again" (owner, 2026-12-13, S520; S408), in both languages. */
class TrackersNoticesTest {
    private val stressOn = TrackerChange("sam", TrackerKey.Stress, on = true)
    private val waterOff = TrackerChange("sam", TrackerKey.Water, on = false)

    @Test
    fun theRefreshFailureIsAnErrorToastWhoseTryAgainIsRetry() {
        val intents = mutableListOf<TrackersIntent>()
        val toast = TrackersNotice.RefreshFailed.toast { intents += it }

        assertIs<Toast.Error>(toast)
        assertEquals(EnglishSettingsStrings.didNotUpdate, toast.message.resolve(AppLanguage.English))
        assertEquals(ArabicSettingsStrings.didNotUpdate, toast.message.resolve(AppLanguage.Arabic))
        val action = assertNotNull(toast.action)
        assertEquals(EnglishSettingsStrings.tryAgain, action.label.resolve(AppLanguage.English))
        assertEquals(ToastActionIcon.Retry, action.icon)

        action.onAction()
        assertEquals(listOf<TrackersIntent>(TrackersIntent.Retry), intents)
    }

    /** "Stress did not turn on" and "Water did not turn off": the name is the tracker's, in the app's language. */
    @Test
    fun aFailedSaveNamesTheTrackerAndWhetherItWasTurningOnOrOff() = runTest {
        val toasts = SettingsToasts<TrackersIntent>(RecordingToaster())

        val on = assertIs<Toast.Error>(didNotSaveToast(stressOn, toasts))
        val off = assertIs<Toast.Error>(didNotSaveToast(waterOff, toasts))

        assertEquals("Stress did not turn on", on.message.resolve(AppLanguage.English))
        assertEquals("Water did not turn off", off.message.resolve(AppLanguage.English))
        val stress = dataStrings(AppLanguage.Arabic).trackers.tracker(TrackerKey.Stress)
        val water = dataStrings(AppLanguage.Arabic).trackers.tracker(TrackerKey.Water)
        assertEquals(ArabicSettingsStrings.trackerDidNotTurnOn(stress), on.message.resolve(AppLanguage.Arabic))
        assertEquals(ArabicSettingsStrings.trackerDidNotTurnOff(water), off.message.resolve(AppLanguage.Arabic))
        assertEquals(true, on.message.resolve(AppLanguage.Arabic).contains(isolate(stress)))
    }

    @Test
    fun tryAgainOnAFailedSaveSendsTheSameChangeAgain() = runTest {
        val toasts = SettingsToasts<TrackersIntent>(RecordingToaster())
        val toast = assertIs<Toast.Error>(didNotSaveToast(stressOn, toasts))

        val action = assertNotNull(toast.action)
        assertEquals(EnglishSettingsStrings.tryAgain, action.label.resolve(AppLanguage.English))
        assertEquals(ToastActionIcon.Retry, action.icon)
        action.onAction()

        assertEquals(TrackersIntent.Switch(stressOn), toasts.retries.first())
    }

    /** A save that threw is a notice whose toast is the same toast. */
    @Test
    fun aSaveThatThrewIsANoticeWhoseToastNamesTheTrackerAndTriesAgain() {
        val intents = mutableListOf<TrackersIntent>()
        val toast = assertIs<Toast.Error>(TrackersNotice.DidNotSave(waterOff).toast { intents += it })

        assertEquals("Water did not turn off", toast.message.resolve(AppLanguage.English))
        assertNotNull(toast.action).onAction()
        assertEquals(listOf<TrackersIntent>(TrackersIntent.Switch(waterOff)), intents)
    }
}
