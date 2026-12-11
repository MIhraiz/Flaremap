package com.raddware.flaremap.core.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase
import kotlin.test.Test
import kotlin.test.assertSame

/** The default slots' texts in each language (ADR 0012, L10N-02); the layout tests read the English ones. */
class UiStringsTest {
    @Test
    fun theSelectorGivesEachLanguageItsOwnObject() {
        assertSame(EnglishUiStrings, uiStrings(AppLanguage.English))
        assertSame(ArabicUiStrings, uiStrings(AppLanguage.Arabic))
    }

    @Test
    fun everyDefaultSlotSpeaksArabicWhenTheThemeIsArabic() = runComposeUiTest {
        val (english, arabic) = EnglishUiStrings to ArabicUiStrings
        var phase: ScreenPhase by mutableStateOf(ScreenPhase.Loading)
        setContent {
            AppTheme(darkTheme = false, language = AppLanguage.Arabic) { ScreenStateLayout(phase, onRetry = {}) {} }
        }

        mainClock.advanceTimeBy((LoadingIndicatorDelay * 2).inWholeMilliseconds)
        onNodeWithContentDescription(arabic.loading).assertExists()
        onNodeWithContentDescription(english.loading).assertDoesNotExist()

        phase = ScreenPhase.Empty
        assertShown(arabic.empty, instead = english.empty)

        phase = ScreenPhase.Error(ScreenError.Unexpected)
        assertShown(arabic.unexpectedError, instead = english.unexpectedError)
        assertShown(arabic.retry, instead = english.retry)

        phase = ScreenPhase.Error(ScreenError.Offline)
        assertShown(arabic.offlineError, instead = english.offlineError)
        assertShown(arabic.retry, instead = english.retry)
    }

    @Test
    fun aShownSlotChangesLanguageWithTheTheme() = runComposeUiTest {
        var language by mutableStateOf(AppLanguage.English)
        setContent {
            AppTheme(darkTheme = false, language = language) {
                ScreenStateLayout(ScreenPhase.Error(ScreenError.Offline), onRetry = {}) {}
            }
        }
        assertShown(EnglishUiStrings.offlineError, instead = ArabicUiStrings.offlineError)

        language = AppLanguage.Arabic
        assertShown(ArabicUiStrings.offlineError, instead = EnglishUiStrings.offlineError)
    }

    private fun ComposeUiTest.assertShown(text: String, instead: String) {
        waitForIdle()
        onNodeWithText(text).assertExists()
        onNodeWithText(instead).assertDoesNotExist()
    }
}
