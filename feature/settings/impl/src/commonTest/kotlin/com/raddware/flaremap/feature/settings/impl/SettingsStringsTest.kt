package com.raddware.flaremap.feature.settings.impl

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import com.raddware.flaremap.core.data.dataStrings
import com.raddware.flaremap.core.data.trackers.TrackerKey
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.localization.isolate
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.core.platform.DataPlace
import com.raddware.flaremap.feature.settings.impl.about.AboutScreen
import com.raddware.flaremap.feature.settings.impl.about.AboutState
import com.raddware.flaremap.feature.settings.impl.appearance.AppearanceFailure
import com.raddware.flaremap.feature.settings.impl.appearance.AppearanceScreen
import com.raddware.flaremap.feature.settings.impl.appearance.AppearanceState
import com.raddware.flaremap.feature.settings.impl.choice.SettingChange
import com.raddware.flaremap.feature.settings.impl.choice.ThemeChoice
import com.raddware.flaremap.feature.settings.impl.list.SettingsListFailure
import com.raddware.flaremap.feature.settings.impl.list.SettingsListScreen
import com.raddware.flaremap.feature.settings.impl.list.SettingsListState
import com.raddware.flaremap.feature.settings.impl.logs.LogPreview
import com.raddware.flaremap.feature.settings.impl.logs.LogsScreen
import com.raddware.flaremap.feature.settings.impl.logs.LogsState
import com.raddware.flaremap.feature.settings.impl.stored.StoredFailure
import com.raddware.flaremap.feature.settings.impl.stored.StoredScreen
import com.raddware.flaremap.feature.settings.impl.stored.StoredState
import com.raddware.flaremap.feature.settings.impl.trackers.TrackersFailure
import com.raddware.flaremap.feature.settings.impl.trackers.TrackersPerson
import com.raddware.flaremap.feature.settings.impl.trackers.TrackersScreen
import com.raddware.flaremap.feature.settings.impl.trackers.TrackersState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

/** The screens' texts in each language (ADR 0012, L10N-02). */
class SettingsStringsTest {
    private val english = EnglishSettingsStrings
    private val arabic = ArabicSettingsStrings

    @Test
    fun theSelectorGivesEachLanguageItsOwnObject() {
        assertSame(EnglishSettingsStrings, settingsStrings(AppLanguage.English))
        assertSame(ArabicSettingsStrings, settingsStrings(AppLanguage.Arabic))
    }

    @Test
    fun theFailureTextNamesTheSettingAndTheValueInBothLanguages() {
        assertEquals("Theme did not change to Dark", english.didNotChange(english.theme, english.themeDark))
        assertEquals("Version 1.2.3", english.version("1.2.3"))
        assertEquals(
            arabic.didNotChange(arabic.theme, arabic.themeDark),
            SettingDidNotChange(SettingChange.Theme(ThemeChoice.Dark)).resolve(AppLanguage.Arabic),
        )
    }

    /** L10N-04: a value the app did not write sits inside bidirectional isolates in the Arabic text. */
    @Test
    fun theArabicTextIsolatesTheValuesInIt() {
        assertEquals(true, arabic.version("1.2.3").contains(isolate("1.2.3")))
        val failure = arabic.didNotChange(arabic.theme, "English")
        assertEquals(true, failure.contains(isolate("English")))
        assertEquals(true, failure.contains(isolate(arabic.theme)))
        assertEquals(true, arabic.aboutLine.startsWith(isolate("Flaremap")))
        assertEquals(isolate("Flaremap"), arabic.appName)
    }

    @Test
    fun theListSpeaksArabicWhenTheThemeIsArabic() = runComposeUiTest {
        var state by mutableStateOf(SettingsListState(phase = ScreenPhase.Content(), hapticsAvailable = true))
        setContent {
            AppTheme(darkTheme = false, language = AppLanguage.Arabic) { SettingsListScreen(state, onIntent = {}) }
        }

        assertShown(arabic.title, instead = english.title)
        assertShown(arabic.appearance, instead = english.appearance)
        assertShown(arabic.haptics, instead = english.haptics)
        assertShown(arabic.trackers, instead = english.trackers)
        assertShown(arabic.about, instead = english.about)
        onNodeWithContentDescription(arabic.back).assertExists()

        state = SettingsListState(phase = ScreenPhase.Error(SettingsListFailure.DidNotLoad))
        assertShown(arabic.didNotLoad, instead = english.didNotLoad)
        assertShown(arabic.tryAgain, instead = english.tryAgain)
    }

    @Test
    fun appearanceSpeaksArabicWhenTheThemeIsArabic() = runComposeUiTest {
        var state by mutableStateOf(AppearanceState(phase = ScreenPhase.Content()))
        setContent {
            AppTheme(darkTheme = false, language = AppLanguage.Arabic) { AppearanceScreen(state, onIntent = {}) }
        }

        assertShown(arabic.appearance, instead = english.appearance)
        assertShown(arabic.theme, instead = english.theme)
        assertShown(arabic.language, instead = english.language)
        assertShown(arabic.displaySizeAutomaticLine, instead = english.displaySizeAutomaticLine)
        assertShown(arabic.motionHelper, instead = english.motionHelper)

        state = AppearanceState(phase = ScreenPhase.Error(AppearanceFailure.DidNotLoad))
        assertShown(arabic.didNotLoad, instead = english.didNotLoad)
    }

    /** L10N-04: the person's name, which the user wrote, sits inside isolates in the Arabic title. */
    @Test
    fun trackersSpeakArabicWithTheNamesAndThePersonIsolated() = runComposeUiTest {
        var state by mutableStateOf(
            TrackersState(
                phase = ScreenPhase.Content(),
                person = TrackersPerson("sam", "Sam"),
                trackers = TrackerKey.entries,
            ),
        )
        setContent {
            AppTheme(darkTheme = false, language = AppLanguage.Arabic) { TrackersScreen(state, onIntent = {}) }
        }

        assertShown(arabic.trackersOf("Sam"), instead = english.trackersOf("Sam"))
        assertShown(arabic.trackersLine, instead = english.trackersLine)
        for (key in TrackerKey.entries) {
            assertShown(
                dataStrings(AppLanguage.Arabic).trackers.tracker(key),
                instead = dataStrings(AppLanguage.English).trackers.tracker(key),
            )
        }

        state = TrackersState(phase = ScreenPhase.Error(TrackersFailure.DidNotLoad))
        assertShown(arabic.trackersDidNotLoad, instead = english.trackersDidNotLoad)
        assertShown(arabic.tryAgain, instead = english.tryAgain)
    }

    @Test
    fun theTrackersTextsIsolateTheValuesInThemInArabic() {
        assertEquals(true, arabic.trackersOf("Sam").contains(isolate("Sam")))
        assertEquals(true, arabic.trackerDidNotTurnOn("Stress").contains(isolate("Stress")))
        assertEquals(true, arabic.trackerDidNotTurnOff("Stress").contains(isolate("Stress")))
        assertEquals("${isolate("Sam")}'s trackers", english.trackersOf("Sam"))
        assertEquals(true, english.trackersOf("Sam").contains(isolate("Sam")))
        assertEquals("Water did not turn on", english.trackerDidNotTurnOn("Water"))
        assertEquals("Water did not turn off", english.trackerDidNotTurnOff("Water"))
    }

    @Test
    fun whatIsStoredSpeaksArabicWhenTheThemeIsArabic() = runComposeUiTest {
        val content = StoredState(DataPlace.PhoneOnly, canExport = true, phase = ScreenPhase.Content())
        var state by mutableStateOf(content)
        setContent {
            AppTheme(darkTheme = false, language = AppLanguage.Arabic) { StoredScreen(state, onIntent = {}) }
        }

        assertShown(arabic.stored.title, instead = english.stored.title)
        assertShown(arabic.stored.checkIns, instead = english.stored.checkIns)
        assertShown(arabic.stored.onPhoneOnly, instead = english.stored.onPhoneOnly)
        assertShown(arabic.stored.export, instead = english.stored.export)
        assertShown(arabic.stored.exportFormat, instead = english.stored.exportFormat)

        state = content.copy(phase = ScreenPhase.Error(StoredFailure.DidNotLoad))
        assertShown(arabic.stored.didNotLoad, instead = english.stored.didNotLoad)
    }

    @Test
    fun logsAndReportsSpeakArabicWhenTheThemeIsArabic() = runComposeUiTest {
        val content = LogsState(canShare = true, phase = ScreenPhase.Content())
        var state by mutableStateOf(content)
        setContent {
            AppTheme(darkTheme = false, language = AppLanguage.Arabic) { LogsScreen(state, onIntent = {}) }
        }

        assertShown(arabic.logs.title, instead = english.logs.title)
        assertShown(arabic.logs.keepLog, instead = english.logs.keepLog)
        assertShown(arabic.logs.keepLogOn, instead = english.logs.keepLogOn)
        assertShown(arabic.logs.reportProblemLine, instead = english.logs.reportProblemLine)
        assertShown(arabic.logs.deleteLogLine, instead = english.logs.deleteLogLine)
        assertShown(arabic.logs.footer, instead = english.logs.footer)

        state = content.copy(logOn = false, deleteAsked = true)
        assertShown(arabic.logs.keepLogOff, instead = english.logs.keepLogOff)
        assertShown(arabic.logs.deleteTitle, instead = english.logs.deleteTitle)
        assertShown(arabic.logs.deleteBody, instead = english.logs.deleteBody)

        state = content.copy(preview = LogPreview.Empty)
        assertShown(arabic.logs.empty, instead = english.logs.empty)
        state = content.copy(preview = LogPreview.Unreadable)
        assertShown(arabic.logs.unreadable, instead = english.logs.unreadable)
    }

    /** A banner's line is drawn left to right, so the Arabic sentences sit in an isolate. */
    @Test
    fun theArabicBannerLinesAreIsolated() {
        for (line in listOf(arabic.logs.noMailAppPhone, arabic.logs.noMailAppDesktop)) {
            assertEquals(isolate(line.drop(1).dropLast(1)), line)
        }
    }

    @Test
    fun aboutSpeaksArabicWhenTheThemeIsArabic() = runComposeUiTest {
        setContent {
            AppTheme(darkTheme = false, language = AppLanguage.Arabic) {
                AboutScreen(AboutState(ScreenPhase.Content(), "1.2.3"), onIntent = {})
            }
        }

        assertShown(arabic.about, instead = english.about)
        assertShown(arabic.version("1.2.3"), instead = english.version("1.2.3"))
        assertShown(arabic.aboutLine, instead = english.aboutLine)
        assertShown(arabic.licences, instead = english.licences)
    }

    private fun ComposeUiTest.assertShown(text: String, instead: String) {
        waitForIdle()
        onNodeWithText(text).assertExists()
        onNodeWithText(instead).assertDoesNotExist()
    }
}
