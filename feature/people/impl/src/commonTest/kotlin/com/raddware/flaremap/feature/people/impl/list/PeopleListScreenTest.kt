package com.raddware.flaremap.feature.people.impl.list

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.feature.people.impl.EnglishPeopleStrings
import kotlin.test.Test
import kotlin.test.assertEquals

/** The list draws each phase and sends its intents (UI-06, UI-16); the texts are the English strings. */
class PeopleListScreenTest {
    private val sam = PersonRow("p1", "Sam", Accent.Blue, IdentityShape.Square)
    private val noor = PersonRow("p2", "Noor", Accent.Rose, IdentityShape.Arch)
    private val intents = mutableListOf<PeopleListIntent>()

    @Test
    fun onePersonIsTheirRowAndAddPerson() = runComposeUiTest {
        show(PeopleListState(phase = ScreenPhase.Content(), people = listOf(sam)))

        onNodeWithText(EnglishPeopleStrings.title).assertIsDisplayed()
        onNodeWithText("Sam").assertIsDisplayed()
        onNodeWithText(EnglishPeopleStrings.addPerson).assertIsDisplayed()
        onAllNodes(hasClickAction() and hasText("Sam")).assertCountEquals(1)
    }

    /** No flag line: the row reads the name only (owner, 2026-12-13, "No flag line"). */
    @Test
    fun severalPeopleAreARowEachReadAsTheNameOnlyAndEachOpensTheirEditor() = runComposeUiTest {
        show(PeopleListState(phase = ScreenPhase.Content(), people = listOf(sam, noor)))

        onNodeWithText("Me").assertDoesNotExist()
        onNodeWithText("Someone I care for").assertDoesNotExist()
        onNodeWithText("Noor").performClick()
        onNodeWithText("Sam").performClick()

        assertEquals(
            listOf<PeopleListIntent>(PeopleListIntent.OpenPerson("p2"), PeopleListIntent.OpenPerson("p1")),
            intents,
        )
    }

    @Test
    fun addPersonAndBackSendTheirIntents() = runComposeUiTest {
        show(PeopleListState(phase = ScreenPhase.Content(), people = listOf(sam)))

        onNodeWithText(EnglishPeopleStrings.addPerson).performClick()
        onNodeWithContentDescription(EnglishPeopleStrings.back).performClick()

        assertEquals(listOf(PeopleListIntent.AddPerson, PeopleListIntent.Back), intents.toList())
    }

    @Test
    fun whileLoadingTheBarStaysAndNoRowOrAddPersonShows() = runComposeUiTest {
        show(PeopleListState(phase = ScreenPhase.Loading))

        onNodeWithText(EnglishPeopleStrings.title).assertIsDisplayed()
        onNodeWithText(EnglishPeopleStrings.addPerson).assertDoesNotExist()
    }

    /** The list's own failure has its own message, and "Try again" is Retry (UI-16). */
    @Test
    fun theListsOwnFailureIsWordedAndTryAgainIsRetry() = runComposeUiTest {
        show(PeopleListState(phase = ScreenPhase.Error(PeopleListFailure.DidNotLoad)))

        onNodeWithText(EnglishPeopleStrings.didNotLoad).assertIsDisplayed()
        onNodeWithText(EnglishPeopleStrings.addPerson).assertDoesNotExist()
        onNodeWithText(EnglishPeopleStrings.tryAgain).performClick()

        assertEquals(listOf<PeopleListIntent>(PeopleListIntent.Retry), intents)
    }

    @Test
    fun anUnknownFailureIsNotWordedAsTheListsOwnAndStillRetries() = runComposeUiTest {
        show(PeopleListState(phase = ScreenPhase.Error(ScreenError.Unexpected)))

        onNodeWithText(EnglishPeopleStrings.didNotLoad).assertDoesNotExist()
        // Back and the default slot's retry: the only two buttons.
        onAllNodes(hasClickAction()).assertCountEquals(2)
        onNodeWithText(EnglishPeopleStrings.addPerson).assertDoesNotExist()
    }

    private fun ComposeUiTest.show(state: PeopleListState) {
        setContent {
            AppTheme(darkTheme = false) { PeopleListScreen(state, onIntent = { intents += it }) }
        }
        waitForIdle()
    }
}
