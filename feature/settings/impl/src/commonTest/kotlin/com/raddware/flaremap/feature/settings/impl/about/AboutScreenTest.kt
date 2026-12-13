package com.raddware.flaremap.feature.settings.impl.about

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.feature.settings.impl.EnglishSettingsStrings
import kotlin.test.Test
import kotlin.test.assertEquals

/** About draws the name, the version, the line and the licences button (settings design, part 2). */
class AboutScreenTest {
    private val strings = EnglishSettingsStrings
    private val intents = mutableListOf<AboutIntent>()

    @Test
    fun theNameTheVersionTheLineAndTheButtonAreShown() = runComposeUiTest {
        show(AboutState(ScreenPhase.Content(), "1.2.3"))

        onNodeWithText(strings.about).assertIsDisplayed()
        onNodeWithText(strings.appName).assertIsDisplayed()
        onNodeWithText("Version 1.2.3").assertIsDisplayed()
        onNodeWithText(strings.aboutLine).assertIsDisplayed()
        onNodeWithText(strings.licences).assertIsDisplayed()
    }

    @Test
    fun aBuildWithNoVersionLeavesTheVersionLineOut() = runComposeUiTest {
        show(AboutState(ScreenPhase.Content(), ""))

        onNodeWithText("Version", substring = true).assertDoesNotExist()
        onNodeWithText(strings.appName).assertIsDisplayed()
    }

    @Test
    fun theButtonAndBackSendTheirIntents() = runComposeUiTest {
        show(AboutState(ScreenPhase.Content(), "1.2.3"))

        onNodeWithText(strings.licences).performClick()
        onNodeWithContentDescription(strings.back).performClick()

        assertEquals(listOf(AboutIntent.OpenLicences, AboutIntent.Back), intents.toList())
    }

    @Test
    fun whileLoadingNothingButTheBarShows() = runComposeUiTest {
        show(AboutState(ScreenPhase.Loading))

        onNodeWithText(strings.about).assertIsDisplayed()
        onNodeWithText(strings.licences).assertDoesNotExist()
    }

    private fun ComposeUiTest.show(state: AboutState) {
        setContent {
            AppTheme(darkTheme = false) { AboutScreen(state, onIntent = { intents += it }) }
        }
        waitForIdle()
    }
}
