package com.raddware.flaremap

import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import com.raddware.flaremap.core.localization.AppLanguage
import kotlin.test.Test

/** The logo while the settings are read, then the app (owner, 2026-12-12: never a blank screen). */
@OptIn(ExperimentalTestApi::class)
class StartupGateTest {
    @Test
    fun theLogoShowsUntilReadyThenTheApp() = runComposeUiTest {
        var ready by mutableStateOf(false)
        setContent {
            StartupGate(ready, AppLanguage.English) { BasicText(APP_TEXT) }
        }

        onNodeWithContentDescription(EnglishAppStrings.designSystem.appLogo).assertIsDisplayed()
        onNodeWithText(APP_TEXT).assertDoesNotExist()

        ready = true
        waitForIdle()

        onNodeWithText(APP_TEXT).assertIsDisplayed()
        onNodeWithContentDescription(EnglishAppStrings.designSystem.appLogo).assertDoesNotExist()
    }

    private companion object {
        const val APP_TEXT = "The app"
    }
}
