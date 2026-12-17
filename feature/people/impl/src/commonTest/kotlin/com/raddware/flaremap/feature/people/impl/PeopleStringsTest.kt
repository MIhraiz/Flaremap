package com.raddware.flaremap.feature.people.impl

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import com.raddware.flaremap.core.data.people.Relation
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.feature.people.impl.editor.PersonEditorConfirm
import com.raddware.flaremap.feature.people.impl.editor.PersonEditorError
import com.raddware.flaremap.feature.people.impl.editor.PersonEditorScreen
import com.raddware.flaremap.feature.people.impl.editor.PersonEditorState
import com.raddware.flaremap.feature.people.impl.editor.PersonForm
import com.raddware.flaremap.feature.people.impl.list.PeopleListFailure
import com.raddware.flaremap.feature.people.impl.list.PeopleListScreen
import com.raddware.flaremap.feature.people.impl.list.PeopleListState
import com.raddware.flaremap.feature.people.impl.switcher.PersonSwitcherFailure
import com.raddware.flaremap.feature.people.impl.switcher.PersonSwitcherScreen
import com.raddware.flaremap.feature.people.impl.switcher.PersonSwitcherState
import com.raddware.flaremap.feature.people.impl.switcher.SwitcherRow
import com.raddware.flaremap.feature.people.impl.switcher.TodayStatus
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

    @Test
    fun theEditorSpeaksArabicWhenTheThemeIsArabic() = runComposeUiTest {
        val (english, arabic) = EnglishPeopleStrings to ArabicPeopleStrings
        val form = PersonForm("Sam", Accent.Blue, IdentityShape.Arch, Relation.Me)
        var state by mutableStateOf(
            PersonEditorState(
                phase = ScreenPhase.Content(),
                personId = "p1",
                form = form,
                loaded = form,
                peopleCount = 1,
            ),
        )
        setContent {
            AppTheme(darkTheme = false, language = AppLanguage.Arabic) { PersonEditorScreen(state, onIntent = {}) }
        }

        assertShown(arabic.save, instead = english.save)
        assertShown(arabic.deletePerson, instead = english.deletePerson)
        assertShown(arabic.lastPersonReason, instead = english.lastPersonReason)
        assertShown(arabic.colourLabel, instead = english.colourLabel)
        assertShown(arabic.shapeName(IdentityShape.Diamond), instead = english.shapeName(IdentityShape.Diamond))
        assertShown(arabic.accentName(Accent.SeaGreen), instead = english.accentName(Accent.SeaGreen))

        state = state.copy(confirm = PersonEditorConfirm.DeletePerson)
        assertShown(arabic.deleteTitle("Sam"), instead = english.deleteTitle("Sam"))
        assertShown(arabic.delete, instead = english.delete)

        state = state.copy(otherMe = "Noor", confirm = PersonEditorConfirm.ReplaceMe("Noor"))
        assertShown(arabic.replaceMeTitle, instead = english.replaceMeTitle)
        assertShown(arabic.replaceMeBody("Noor"), instead = english.replaceMeBody("Noor"))
        assertShown(arabic.replaceMe, instead = english.replaceMe)

        state = state.copy(otherMe = null, confirm = null, hidden = true, error = PersonEditorError.HiddenMe)
        assertShown(arabic.hiddenMe, instead = english.hiddenMe)
    }

    @Test
    fun theSwitcherSpeaksArabicWhenTheThemeIsArabic() = runComposeUiTest {
        val (english, arabic) = EnglishPeopleStrings to ArabicPeopleStrings
        val people = listOf(
            SwitcherRow("p1", "Sam", Accent.Blue, IdentityShape.Square, true, TodayStatus.Logged),
            SwitcherRow("p2", "Noor", Accent.Rose, IdentityShape.Arch, false, TodayStatus.NotYet),
        )
        var state by mutableStateOf(PersonSwitcherState(phase = ScreenPhase.Content(), people = people))
        setContent {
            AppTheme(darkTheme = false, language = AppLanguage.Arabic) { PersonSwitcherScreen(state, onIntent = {}) }
        }

        assertShown(arabic.title, instead = english.title)
        assertShown(arabic.loggedToday, instead = english.loggedToday)
        assertShown(arabic.notYetToday, instead = english.notYetToday)
        assertShown(arabic.addPerson, instead = english.addPerson)
        onNodeWithContentDescription(arabic.close).assertExists()

        state = PersonSwitcherState(phase = ScreenPhase.Error(PersonSwitcherFailure.DidNotLoad))
        assertShown(arabic.didNotLoad, instead = english.didNotLoad)
        assertShown(arabic.tryAgain, instead = english.tryAgain)
    }

    private fun ComposeUiTest.assertShown(text: String, instead: String) {
        waitForIdle()
        onNodeWithText(text).assertExists()
        onNodeWithText(instead).assertDoesNotExist()
    }
}
