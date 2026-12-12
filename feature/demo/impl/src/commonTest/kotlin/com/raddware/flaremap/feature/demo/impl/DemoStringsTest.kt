package com.raddware.flaremap.feature.demo.impl

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.feature.demo.impl.list.DemoItem
import com.raddware.flaremap.feature.demo.impl.list.DemoListFailure
import com.raddware.flaremap.feature.demo.impl.list.DemoListPlaceholder
import com.raddware.flaremap.feature.demo.impl.list.DemoListScreen
import com.raddware.flaremap.feature.demo.impl.list.DemoListState
import com.raddware.flaremap.feature.demo.impl.list.sampleDemoItems
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

/** The list's texts in each language (ADR 0012, L10N-02); the screen tests read the English ones. */
class DemoStringsTest {
    @Test
    fun theSelectorGivesEachLanguageItsOwnObject() {
        assertSame(EnglishDemoStrings, demoStrings(AppLanguage.English))
        assertSame(ArabicDemoStrings, demoStrings(AppLanguage.Arabic))
    }

    @Test
    fun theListSpeaksArabicWhenTheThemeIsArabic() = runComposeUiTest {
        val (english, arabic) = EnglishDemoStrings to ArabicDemoStrings
        var state by mutableStateOf(DemoListState(phase = ScreenPhase.Empty))
        setContent {
            AppTheme(darkTheme = false, language = AppLanguage.Arabic) { DemoListScreen(state, onIntent = {}) }
        }

        assertShown(arabic.title, instead = english.title)
        assertShown(arabic.empty, instead = english.empty)
        assertShown(arabic.reload, instead = english.reload)

        state = DemoListState(phase = ScreenPhase.Error(DemoListFailure.DidNotLoad))
        assertShown(arabic.didNotLoad, instead = english.didNotLoad)
        assertShown(arabic.tryAgain, instead = english.tryAgain)

        val items = sampleDemoItems(AppLanguage.Arabic)
        state = DemoListState(phase = ScreenPhase.Content(isRefreshing = true), items = items)
        assertShown(arabic.updating, instead = english.updating)
        assertShown(arabic.samples.amberTitle, instead = english.samples.amberTitle, substring = true)
    }

    @Test
    fun thePlaceholderSpeaksArabicWhenTheThemeIsArabic() = runComposeUiTest {
        setContent { AppTheme(darkTheme = false, language = AppLanguage.Arabic) { DemoListPlaceholder() } }

        assertShown(ArabicDemoStrings.pickAnItem, instead = EnglishDemoStrings.pickAnItem)
    }

    @Test
    fun aShownListChangesLanguageWithTheTheme() = runComposeUiTest {
        var language by mutableStateOf(AppLanguage.English)
        setContent {
            AppTheme(darkTheme = false, language = language) {
                DemoListScreen(DemoListState(phase = ScreenPhase.Empty), onIntent = {})
            }
        }
        assertShown(EnglishDemoStrings.empty, instead = ArabicDemoStrings.empty)

        language = AppLanguage.Arabic
        assertShown(ArabicDemoStrings.empty, instead = EnglishDemoStrings.empty)
    }

    @Test
    fun theSampleItemsHaveTheSameIdsAndShapeInBothLanguages() {
        val english = sampleDemoItems(AppLanguage.English)
        val arabic = sampleDemoItems(AppLanguage.Arabic)

        assertEquals(english.map(DemoItem::id), arabic.map(DemoItem::id))
        assertEquals(english.map { it.line == null }, arabic.map { it.line == null })
    }

    private fun ComposeUiTest.assertShown(text: String, instead: String, substring: Boolean = false) {
        waitForIdle()
        onNodeWithText(text, substring = substring).assertExists()
        onNodeWithText(instead, substring = substring).assertDoesNotExist()
    }
}
