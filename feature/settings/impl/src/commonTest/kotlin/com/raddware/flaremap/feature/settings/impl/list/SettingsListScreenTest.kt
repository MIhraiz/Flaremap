package com.raddware.flaremap.feature.settings.impl.list

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.feature.settings.impl.EnglishSettingsStrings
import com.raddware.flaremap.feature.settings.impl.choice.ThemeChoice
import kotlin.test.Test
import kotlin.test.assertEquals

/** The list draws each phase and sends its intents (UI-06, UI-16); the texts are the English strings. */
class SettingsListScreenTest {
    private val strings = EnglishSettingsStrings
    private val content = SettingsListState(phase = ScreenPhase.Content(), hapticsAvailable = true)
    private val intents = mutableListOf<SettingsListIntent>()

    /** Only the built rows show (owner, 2026-12-13): Appearance and its theme, Haptics, Trackers and the rest. */
    @Test
    fun theBuiltRowsAreShownAndNoOther() = runComposeUiTest {
        show(content.copy(theme = ThemeChoice.Dark))

        onNodeWithText(strings.title).assertIsDisplayed()
        onNodeWithText(strings.appearance).assertIsDisplayed()
        onNodeWithText(strings.themeDark).assertIsDisplayed()
        onNodeWithText(strings.haptics).assertIsDisplayed()
        onNodeWithText(strings.trackers).assertIsDisplayed()
        onNodeWithText(strings.privacy.title).assertIsDisplayed()
        onNodeWithText(strings.privacy.lockOff).assertIsDisplayed()
        onNodeWithText(strings.about).assertIsDisplayed()
        onNodeWithText(strings.stored.title).assertIsDisplayed()
        onNodeWithText(strings.logs.title).assertIsDisplayed()
        // Back, Appearance, the Haptics switch row, Trackers, Privacy and lock, What is stored, Logs, About.
        onAllNodes(hasClickAction()).assertCountEquals(8)
    }

    @Test
    fun theRowsAndBackSendTheirIntents() = runComposeUiTest {
        show(content)

        onNodeWithText(strings.appearance).performClick()
        onNodeWithText(strings.trackers).performClick()
        onNodeWithText(strings.privacy.title).performClick()
        onNodeWithText(strings.stored.title).performClick()
        onNodeWithText(strings.logs.title).performClick()
        onNodeWithText(strings.about).performClick()
        onNodeWithContentDescription(strings.back).performClick()

        assertEquals(
            listOf(
                SettingsListIntent.OpenAppearance,
                SettingsListIntent.OpenTrackers,
                SettingsListIntent.OpenPrivacy,
                SettingsListIntent.OpenStored,
                SettingsListIntent.OpenLogs,
                SettingsListIntent.OpenAbout,
                SettingsListIntent.Back,
            ),
            intents.toList(),
        )
    }

    /** S526: "On" or "Off", and no value while the setting cannot be read. */
    @Test
    fun theLogsRowShowsWhetherTheLogIsKept() = runComposeUiTest {
        var state by mutableStateOf(content.copy(logOn = true))
        setContent {
            AppTheme(darkTheme = false) { SettingsListScreen(state, onIntent = {}) }
        }
        onNodeWithText(strings.logs.rowOn).assertExists()

        state = content.copy(logOn = false)
        waitForIdle()
        onNodeWithText(strings.logs.rowOff).assertExists()

        state = content.copy(logOn = null)
        waitForIdle()
        onNodeWithText(strings.logs.rowOn).assertDoesNotExist()
        onNodeWithText(strings.logs.rowOff).assertDoesNotExist()
    }

    /** The Privacy and lock row reads the lock's position as its value (handoff: "Privacy and lock, Lock off"). */
    @Test
    fun thePrivacyRowShowsTheLocksPosition() = runComposeUiTest {
        show(content.copy(lockOn = true))

        onNodeWithText(strings.privacy.lockOn).assertIsDisplayed()
        onAllNodesWithText(strings.privacy.lockOff).assertCountEquals(0)
    }

    @Test
    fun theSwitchShowsTheStoredPositionAndSendsTheOppositeOnATap() = runComposeUiTest {
        show(content.copy(haptics = true))

        onNodeWithText(strings.haptics).assertIsOn()
        onNodeWithText(strings.haptics).performClick()

        assertEquals(listOf<SettingsListIntent>(SettingsListIntent.SetHaptics(on = false)), intents.toList())
    }

    /** S520: while the failure toast is open the switch keeps the position the user chose. */
    @Test
    fun aKeptPositionIsShownInsteadOfTheStoredOne() = runComposeUiTest {
        show(content.copy(haptics = true, keptHaptics = false))

        onNodeWithText(strings.haptics).assertIsOff()
    }

    /** A device without haptics has no switch (SPEC; ARCH-02). */
    @Test
    fun noHapticsOnTheDeviceMeansNoSwitch() = runComposeUiTest {
        show(content.copy(hapticsAvailable = false))

        onNodeWithText(strings.haptics).assertDoesNotExist()
        onNodeWithText(strings.appearance).assertIsDisplayed()
        onNodeWithText(strings.about).assertIsDisplayed()
    }

    @Test
    fun whileLoadingTheBarStaysAndNoRowShows() = runComposeUiTest {
        show(SettingsListState(phase = ScreenPhase.Loading, hapticsAvailable = true))

        onNodeWithText(strings.title).assertIsDisplayed()
        onNodeWithText(strings.appearance).assertDoesNotExist()
    }

    /** The list's own failure has its own message, and "Try again" is Retry (UI-16). */
    @Test
    fun theListsOwnFailureIsWordedAndTryAgainIsRetry() = runComposeUiTest {
        show(SettingsListState(phase = ScreenPhase.Error(SettingsListFailure.DidNotLoad)))

        onNodeWithText(strings.didNotLoad).assertIsDisplayed()
        onNodeWithText(strings.appearance).assertDoesNotExist()
        onNodeWithText(strings.tryAgain).performClick()

        assertEquals(listOf<SettingsListIntent>(SettingsListIntent.Retry), intents.toList())
    }

    @Test
    fun anUnknownFailureIsNotWordedAsTheListsOwnAndStillRetries() = runComposeUiTest {
        show(SettingsListState(phase = ScreenPhase.Error(ScreenError.Unexpected)))

        onNodeWithText(strings.didNotLoad).assertDoesNotExist()
        // Back and the default slot's retry: the only two buttons.
        onAllNodes(hasClickAction()).assertCountEquals(2)
    }

    private fun ComposeUiTest.show(state: SettingsListState) {
        setContent {
            AppTheme(darkTheme = false) { SettingsListScreen(state, onIntent = { intents += it }) }
        }
        waitForIdle()
    }
}
