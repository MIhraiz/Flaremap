package com.raddware.flaremap.feature.people.impl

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
import com.raddware.flaremap.feature.people.impl.list.PeopleListFailure
import com.raddware.flaremap.feature.people.impl.list.PeopleListScreen
import com.raddware.flaremap.feature.people.impl.list.PeopleListState
import kotlin.test.Test
import kotlin.test.assertSame

/** The list's texts in each language (ADR 0012, L10N-02). */
class PeopleStringsTest {
    @Test
    fun theSelectorGivesEachLanguageItsOwnObject() {
        assertSame(EnglishPeopleStrings, peopleStrings(AppLanguage.English))
        assertSame(ArabicPeopleStrings, peopleStrings(AppLanguage.Arabic))
    }

    @Test
    fun theListSpeaksArabicWhenTheThemeIsArabic() = runComposeUiTest {
        val (english, arabic) = EnglishPeopleStrings to ArabicPeopleStrings
        var state by mutableStateOf(PeopleListState(phase = ScreenPhase.Content(), people = emptyList()))
        setContent {
            AppTheme(darkTheme = false, language = AppLanguage.Arabic) { PeopleListScreen(state, onIntent = {}) }
        }

        assertShown(arabic.title, instead = english.title)
        assertShown(arabic.addPerson, instead = english.addPerson)
        waitForIdle()
        onNodeWithContentDescription(arabic.back).assertExists()

        state = PeopleListState(phase = ScreenPhase.Error(PeopleListFailure.DidNotLoad))
        assertShown(arabic.didNotLoad, instead = english.didNotLoad)
        assertShown(arabic.tryAgain, instead = english.tryAgain)
    }

    private fun ComposeUiTest.assertShown(text: String, instead: String) {
        waitForIdle()
        onNodeWithText(text).assertExists()
        onNodeWithText(instead).assertDoesNotExist()
    }
}
