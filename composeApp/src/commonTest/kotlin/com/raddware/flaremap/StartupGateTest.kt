package com.raddware.flaremap

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import com.raddware.flaremap.core.designsystem.AppDurationChips
import com.raddware.flaremap.core.designsystem.AppDurationFieldTexts
import com.raddware.flaremap.core.designsystem.AppDurationInputTexts
import com.raddware.flaremap.core.designsystem.AppDurationTexts
import com.raddware.flaremap.core.designsystem.AppDurationValue
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.designsystem.after
import com.raddware.flaremap.core.localization.AppLanguage
import kotlin.test.Test
import kotlin.test.assertEquals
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

    /**
     * The root watches every press in the window (S1180): with the duration fields open, a mouse click on a control
     * below them lands at the first click, because the fields wait for its release (S1181).
     */
    @Test
    fun aClickBelowTheOpenDurationFieldsLandsUnderTheRoot() = runComposeUiTest {
        var value: AppDurationValue by mutableStateOf(AppDurationValue.None)
        var clicks = 0
        setContent {
            StartupGate(ready = true, AppLanguage.English, onContentCompose = {}) {
                AppTheme(language = AppLanguage.English) {
                    Column {
                        AppDurationChips(value, { value = value.after(it) }, DurationTexts)
                        BasicText(BELOW_TEXT, Modifier.clickable { clicks++ })
                    }
                }
            }
        }
        onNodeWithText(DurationTexts.chips.other).performClick()
        waitForIdle()
        onNode(isFocused()).performTextInput("1")
        waitForIdle()

        val below = onNodeWithText(BELOW_TEXT)
        below.performMouseInput {
            moveTo(center)
            press()
        }
        waitForIdle()
        onAllNodes(hasSetTextAction()).assertCountEquals(2)
        below.performMouseInput { release() }
        waitForIdle()

        assertEquals(1, clicks, "The first click lands")
        assertEquals(AppDurationValue.Chosen(60), value)
    }

    private companion object {
        const val APP_TEXT = "The app"
        const val BELOW_TEXT = "Below"
        val DurationTexts = AppDurationInputTexts(
            AppDurationTexts("Duration", "Other") { "$it min" },
            AppDurationFieldTexts(
                hours = "Hours",
                minutes = "Minutes",
                hoursError = "Hours go from 0 to 23",
                minutesError = "Minutes go from 0 to 59",
                tooShortError = "Enter 1 minute or more",
                placeholder = "0",
            ),
        )
    }
}
