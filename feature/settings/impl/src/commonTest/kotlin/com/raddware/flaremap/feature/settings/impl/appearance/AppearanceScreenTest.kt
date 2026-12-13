package com.raddware.flaremap.feature.settings.impl.appearance

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.feature.settings.impl.EnglishSettingsStrings
import com.raddware.flaremap.feature.settings.impl.choice.DisplaySizeChoice
import com.raddware.flaremap.feature.settings.impl.choice.LanguageChoice
import com.raddware.flaremap.feature.settings.impl.choice.MotionChoice
import com.raddware.flaremap.feature.settings.impl.choice.SettingChange
import com.raddware.flaremap.feature.settings.impl.choice.ThemeChoice
import kotlin.test.Test
import kotlin.test.assertEquals

/** Appearance draws its groups and sends a choice for each tap (UI-06, UI-16); the texts are the English strings. */
class AppearanceScreenTest {
    private val strings = EnglishSettingsStrings
    private val content = AppearanceState(phase = ScreenPhase.Content())
    private val intents = mutableListOf<AppearanceIntent>()

    @Test
    fun theThreeGroupsAndTheLanguageRowAreShownWithTheirLines() = runComposeUiTest {
        show(content)

        listOf(strings.appearance, strings.theme, strings.language, strings.displaySize, strings.motion)
            .forEach { onNodeWithText(it).assertIsDisplayed() }
        onNodeWithText(strings.displaySizeAutomaticLine).assertIsDisplayed()
        // Below the fold of the test window, so only its presence is checked.
        onNodeWithText(strings.motionHelper).assertExists()
        onNodeWithText(strings.themeLight).assertIsDisplayed()
        onNodeWithText(strings.displaySizeCompact).assertIsDisplayed()
        onNodeWithText(strings.motionReduced).assertIsDisplayed()
        // The language row says the current language: the device's by default.
        onNodeWithText(strings.languageSystem).assertIsDisplayed()
    }

    @Test
    fun theStoredChoiceOfEachGroupIsTheSelectedRow() = runComposeUiTest {
        show(
            content.copy(
                theme = ThemeChoice.Dark,
                displaySize = DisplaySizeChoice.Compact,
                motion = MotionChoice.Reduced,
            ),
        )

        onNodeWithText(strings.themeDark).assertIsSelected()
        onNodeWithText(strings.themeLight).assertIsNotSelected()
        onNodeWithText(strings.displaySizeCompact).assertIsSelected()
        onNodeWithText(strings.displaySizeDefault).assertIsNotSelected()
        onNodeWithText(strings.motionReduced).assertIsSelected()
        onNodeWithText(strings.motionFull).assertIsNotSelected()
    }

    /** S520: while the failure toast is open each group shows the kept choice, not the stored one. */
    @Test
    fun aKeptChoiceIsSelectedInsteadOfTheStoredOne() = runComposeUiTest {
        show(content.copy(motion = MotionChoice.System, kept = keptOf(SettingChange.Motion(MotionChoice.Reduced))))
        onNodeWithText(strings.motionReduced).assertIsSelected()
        onNodeWithText(strings.motionFull).assertIsNotSelected()
    }

    @Test
    fun aKeptThemeAndDisplaySizeAreSelectedToo() = runComposeUiTest {
        show(content.copy(kept = keptOf(SettingChange.Theme(ThemeChoice.Dark))))
        onNodeWithText(strings.themeDark).assertIsSelected()
        onNodeWithText(strings.themeLight).assertIsNotSelected()
    }

    @Test
    fun aKeptDisplaySizeIsSelectedInsteadOfTheStoredOne() = runComposeUiTest {
        show(content.copy(kept = keptOf(SettingChange.DisplaySize(DisplaySizeChoice.Compact))))
        onNodeWithText(strings.displaySizeCompact).assertIsSelected()
        onNodeWithText(strings.displaySizeAutomatic).assertIsNotSelected()
    }

    @Test
    fun aKeptLanguageIsTheRowsLine() = runComposeUiTest {
        show(content.copy(kept = keptOf(SettingChange.Language(LanguageChoice.Arabic))))
        onNodeWithText(AppLanguage.Arabic.ownName).assertIsDisplayed()
    }

    @Test
    fun eachRowSendsItsOwnChoice() = runComposeUiTest {
        show(content)

        onNodeWithText(strings.themeDark).performClick()
        onNodeWithText(strings.displaySizeCompact).performClick()
        onNodeWithText(strings.motionFull).performClick()

        assertEquals(
            listOf<AppearanceIntent>(
                AppearanceIntent.Choose(SettingChange.Theme(ThemeChoice.Dark)),
                AppearanceIntent.Choose(SettingChange.DisplaySize(DisplaySizeChoice.Compact)),
                AppearanceIntent.Choose(SettingChange.Motion(MotionChoice.Full)),
            ),
            intents.toList(),
        )
    }

    @Test
    fun theLanguageRowOpensTheSheetAndBackGoesBack() = runComposeUiTest {
        show(content)

        onNodeWithText(strings.language).performClick()
        onNodeWithContentDescription(strings.back).performClick()

        assertEquals(listOf(AppearanceIntent.OpenLanguageSheet, AppearanceIntent.Back), intents.toList())
    }

    /** The sheet names each language in its own script, the same in every language (SPEC; ADR 0012). */
    @Test
    fun theSheetOffersSystemDefaultEnglishAndArabicAndSendsTheChoice() = runComposeUiTest {
        show(content.copy(languageSheetOpen = true))

        // The row's line says "System default" too, so each language's name is only the sheet's.
        onAllNodesWithTextCount(strings.languageSystem, expected = 2)
        onAllNodesWithTextCount(AppLanguage.English.ownName, expected = 1)
        onNodeWithText(AppLanguage.Arabic.ownName).assertIsDisplayed()
        onNodeWithContentDescription(strings.close).assertExists()
        onNodeWithText(AppLanguage.Arabic.ownName).performClick()

        assertEquals(
            listOf<AppearanceIntent>(AppearanceIntent.Choose(SettingChange.Language(LanguageChoice.Arabic))),
            intents.toList(),
        )
    }

    @Test
    fun whileLoadingTheBarStaysAndNoGroupShows() = runComposeUiTest {
        show(AppearanceState(phase = ScreenPhase.Loading))

        onNodeWithText(strings.appearance).assertIsDisplayed()
        onNodeWithText(strings.theme).assertDoesNotExist()
    }

    /** Appearance's own failure has its own message, and "Try again" is Retry (UI-16). */
    @Test
    fun theOwnFailureIsWordedAndTryAgainIsRetry() = runComposeUiTest {
        show(AppearanceState(phase = ScreenPhase.Error(AppearanceFailure.DidNotLoad)))

        onNodeWithText(strings.didNotLoad).assertIsDisplayed()
        onNodeWithText(strings.theme).assertDoesNotExist()
        onNodeWithText(strings.tryAgain).performClick()

        assertEquals(listOf<AppearanceIntent>(AppearanceIntent.Retry), intents.toList())
    }

    @Test
    fun anUnknownFailureIsNotWordedAsTheOwnAndStillRetries() = runComposeUiTest {
        show(AppearanceState(phase = ScreenPhase.Error(ScreenError.Unexpected)))

        onNodeWithText(strings.didNotLoad).assertDoesNotExist()
        onAllNodes(hasClickAction()).assertCountEquals(2)
    }

    private fun ComposeUiTest.onAllNodesWithTextCount(text: String, expected: Int) {
        onAllNodes(hasText(text)).assertCountEquals(expected)
    }

    private fun ComposeUiTest.show(state: AppearanceState) {
        setContent {
            AppTheme(darkTheme = false) { AppearanceScreen(state, onIntent = { intents += it }) }
        }
        waitForIdle()
    }
}
