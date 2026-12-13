package com.raddware.flaremap.feature.settings.impl.about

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

/** The licences placeholder can be left (owner, 2026-12-13). */
class LicencesScreenTest {
    @Test
    fun theTitleAndBackAreShownAndBackGoesBack() = runComposeUiTest {
        val intents = mutableListOf<AboutIntent>()
        setContent {
            AppTheme(darkTheme = false) {
                LicencesScreen(AboutState(ScreenPhase.Content()), onIntent = { intents += it })
            }
        }
        waitForIdle()

        onNodeWithText(EnglishSettingsStrings.licences).assertIsDisplayed()
        onNodeWithContentDescription(EnglishSettingsStrings.back).performClick()

        assertEquals(listOf(AboutIntent.BackFromLicences), intents.toList())
    }
}
