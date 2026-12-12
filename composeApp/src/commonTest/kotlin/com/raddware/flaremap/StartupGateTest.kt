package com.raddware.flaremap

import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.SideEffect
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
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The logo while the settings are read, then the app (owner, 2026-12-12: never a blank screen). */
@OptIn(ExperimentalTestApi::class)
class StartupGateTest {
    @Test
    fun theLogoShowsUntilReadyThenTheApp() = runComposeUiTest {
        var ready by mutableStateOf(false)
        setContent {
            StartupGate(ready, AppLanguage.English, onContentCompose = {}) { BasicText(APP_TEXT) }
        }

        onNodeWithContentDescription(EnglishAppStrings.designSystem.appLogo).assertIsDisplayed()
        onNodeWithText(APP_TEXT).assertDoesNotExist()

        ready = true
        waitForIdle()

        onNodeWithText(APP_TEXT).assertIsDisplayed()
        onNodeWithContentDescription(EnglishAppStrings.designSystem.appLogo).assertDoesNotExist()
    }

    /** The Android hold reads this: false while the logo shows, true only once the app's content has composed. */
    @Test
    fun theContentIsReportedComposedOnlyAfterItComposes() = runComposeUiTest {
        var ready by mutableStateOf(false)
        var reported = false
        var contentComposed = false
        setContent {
            StartupGate(ready, AppLanguage.English, onContentCompose = { reported = true }) {
                SideEffect { contentComposed = true }
                BasicText(APP_TEXT)
            }
        }
        waitForIdle()
        assertFalse(reported, "Not while the logo shows")

        ready = true
        waitForIdle()

        assertTrue(contentComposed)
        assertTrue(reported, "Once the content has composed")
    }

    private companion object {
        const val APP_TEXT = "The app"
    }
}
