package com.raddware.flaremap.feature.demodetail.impl

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.mvi.ScreenPhase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

/** The detail's texts in each language (ADR 0012, L10N-02); the screen tests read the English ones. */
class DemoDetailStringsTest {
    @Test
    fun theSelectorGivesEachLanguageItsOwnObject() {
        assertSame(EnglishDemoDetailStrings, demoDetailStrings(AppLanguage.English))
        assertSame(ArabicDemoDetailStrings, demoDetailStrings(AppLanguage.Arabic))
    }

    @Test
    fun theDetailSpeaksArabicWhenTheThemeIsArabic() = runComposeUiTest {
        val (english, arabic) = EnglishDemoDetailStrings to ArabicDemoDetailStrings
        val detail = sampleDemoDetails(AppLanguage.Arabic).first()
        var state by mutableStateOf(DemoDetailState(itemId = "4", phase = ScreenPhase.Empty, detail = detail))
        setContent {
            AppTheme(darkTheme = false, language = AppLanguage.Arabic) { DemoDetailScreen(state, onIntent = {}) }
        }

        assertShown(arabic.noText, instead = english.noText)
        onNodeWithContentDescription(arabic.back).assertExists()
        onNodeWithContentDescription(english.back).assertDoesNotExist()

        state = DemoDetailState(itemId = "1", phase = ScreenPhase.Error(DemoDetailFailure.DidNotLoad))
        assertShown(arabic.didNotLoad, instead = english.didNotLoad)
        assertShown(arabic.tryAgain, instead = english.tryAgain)

        state = DemoDetailState(itemId = "9", phase = ScreenPhase.Error(DemoDetailFailure.Removed))
        assertShown(arabic.removed, instead = english.removed)

        state = DemoDetailState(itemId = "1", phase = ScreenPhase.Content(isRefreshing = true), detail = detail)
        assertShown(arabic.updating, instead = english.updating)
        assertShown(arabic.samples.amberNote, instead = english.samples.amberNote)
    }

    @Test
    fun aShownDetailChangesLanguageWithTheTheme() = runComposeUiTest {
        var language by mutableStateOf(AppLanguage.English)
        val removed = DemoDetailState(itemId = "9", phase = ScreenPhase.Error(DemoDetailFailure.Removed))
        setContent {
            AppTheme(darkTheme = false, language = language) {
                DemoDetailScreen(removed, onIntent = {})
            }
        }
        assertShown(EnglishDemoDetailStrings.removed, instead = ArabicDemoDetailStrings.removed)

        language = AppLanguage.Arabic
        assertShown(ArabicDemoDetailStrings.removed, instead = EnglishDemoDetailStrings.removed)
    }

    @Test
    fun theSampleDetailsHaveTheSameIdsAndBlankTextInBothLanguages() {
        val english = sampleDemoDetails(AppLanguage.English)
        val arabic = sampleDemoDetails(AppLanguage.Arabic)

        assertEquals(english.map(DemoDetail::id), arabic.map(DemoDetail::id))
        assertEquals(english.map { it.note.isBlank() }, arabic.map { it.note.isBlank() })
    }

    private fun ComposeUiTest.assertShown(text: String, instead: String) {
        waitForIdle()
        onNodeWithText(text).assertExists()
        onNodeWithText(instead).assertDoesNotExist()
    }
}
