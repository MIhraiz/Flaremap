package com.raddware.flaremap.feature.people.impl.switcher

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.AnnotatedString
import com.raddware.flaremap.core.designsystem.AppMenu
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.feature.people.impl.EnglishPeopleStrings
import kotlin.test.Test
import kotlin.test.assertEquals

/** The switcher draws each phase and sends its intents (UI-06, UI-16, A11Y-03, A11Y-04); English strings. */
class PersonSwitcherScreenTest {
    private val strings = EnglishPeopleStrings
    private val sam = SwitcherRow("p1", "Sam", Accent.Blue, IdentityShape.Square, true, TodayStatus.Logged)
    private val noor = SwitcherRow("p2", "Noor", Accent.Rose, IdentityShape.Arch, false, TodayStatus.NotYet)
    private val ali = SwitcherRow("p3", "Ali", Accent.Olive, IdentityShape.Pill, false, TodayStatus.Unknown)
    private val intents = mutableListOf<PersonSwitcherIntent>()

    /** "Sam, Logged today, selected" (app-shell hand-off, section 5); the others are not selected. */
    @Test
    fun eachPersonIsOneButtonReadAsTheNameAndTodaysStatusTheActiveOneSelected() = runComposeUiTest {
        show(PersonSwitcherState(phase = ScreenPhase.Content(), people = listOf(sam, noor)))

        onNode(hasClickAction() and hasText("Sam"))
            .assert(readAs("Sam", strings.loggedToday))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Selected, true))
        onNode(hasClickAction() and hasText("Noor"))
            .assert(readAs("Noor", strings.notYetToday))
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Selected))
    }

    /** A person whose day did not load has no dot and no status, never "Not yet today" (S673). */
    @Test
    fun aPersonWhoseDayDidNotLoadIsReadAsTheNameOnly() = runComposeUiTest {
        show(PersonSwitcherState(phase = ScreenPhase.Content(), people = listOf(ali)))

        onNode(hasClickAction() and hasText("Ali")).assert(readAs("Ali"))
        onNodeWithText(strings.notYetToday).assertDoesNotExist()
        onNodeWithText(strings.loggedToday).assertDoesNotExist()
    }

    /** The second of the two taps (A1): a person is Switch with their id; "Add person" and Close send theirs. */
    @Test
    fun aTapOnAPersonSwitchesToThemAndAddPersonAndCloseSendTheirIntents() = runComposeUiTest {
        show(PersonSwitcherState(phase = ScreenPhase.Content(), people = listOf(sam, noor)))

        onNodeWithText("Noor").performClick()
        onNodeWithText("Sam").performClick()
        onNodeWithText(strings.addPerson).performClick()
        onNodeWithContentDescription(strings.close).performClick()

        assertEquals(
            listOf(
                PersonSwitcherIntent.Switch("p2"),
                PersonSwitcherIntent.Switch("p1"),
                PersonSwitcherIntent.AddPerson,
                PersonSwitcherIntent.Close,
            ),
            intents.toList(),
        )
    }

    /** Only the people in the State and "Add person": nothing hints at hidden people (03-b13). */
    @Test
    fun theOnlyButtonsAreThePeopleAddPersonAndClose() = runComposeUiTest {
        show(PersonSwitcherState(phase = ScreenPhase.Content(), people = listOf(sam, noor)))

        onAllNodes(hasClickAction()).assertCountEquals(4)
        onNodeWithText(strings.title).assertIsDisplayed()
    }

    /** In the menu (Medium and up) the rows stand alone: no title row and no Close (ADR 0004, the menu role). */
    @Test
    fun inTheMenuThereIsNoTitleRowOrClose() = runComposeUiTest {
        show(PersonSwitcherState(phase = ScreenPhase.Content(), people = listOf(sam))) { content ->
            Box { AppMenu(expanded = true, onDismissRequest = {}) { content() } }
        }

        onNodeWithText("Sam").assertIsDisplayed()
        onNodeWithText(strings.addPerson).assertIsDisplayed()
        onAllNodesWithText(strings.title).assertCountEquals(0)
        onNodeWithContentDescription(strings.close).assertDoesNotExist()
    }

    /** Nobody to show is the default empty slot, as in the people list (S401): the title and Close stay. */
    @Test
    fun nobodyIsTheDefaultEmptySlotWithTheTitleAndClose() = runComposeUiTest {
        show(PersonSwitcherState(phase = ScreenPhase.Empty))

        onNodeWithText(strings.title).assertIsDisplayed()
        onNodeWithContentDescription(strings.close).assertIsDisplayed()
        onNodeWithText(strings.addPerson).assertDoesNotExist()
        onAllNodes(hasClickAction()).assertCountEquals(1)
    }

    @Test
    fun whileLoadingTheTitleAndCloseStayAndNoRowOrAddPersonShows() = runComposeUiTest {
        show(PersonSwitcherState(phase = ScreenPhase.Loading))

        onNodeWithText(strings.title).assertIsDisplayed()
        onNodeWithContentDescription(strings.close).assertIsDisplayed()
        onNodeWithText(strings.addPerson).assertDoesNotExist()
    }

    /** The switcher's own failure has its own message, and "Try again" is Retry (UI-16, S675). */
    @Test
    fun theSwitchersOwnFailureIsWordedAndTryAgainIsRetry() = runComposeUiTest {
        show(PersonSwitcherState(phase = ScreenPhase.Error(PersonSwitcherFailure.DidNotLoad)))

        onNodeWithText(strings.didNotLoad).assertIsDisplayed()
        onNodeWithText(strings.addPerson).assertDoesNotExist()
        onNodeWithText(strings.tryAgain).performClick()

        assertEquals(listOf<PersonSwitcherIntent>(PersonSwitcherIntent.Retry), intents)
    }

    @Test
    fun anUnknownFailureIsNotWordedAsTheSwitchersOwnAndStillRetries() = runComposeUiTest {
        show(PersonSwitcherState(phase = ScreenPhase.Error(ScreenError.Unexpected)))

        onNodeWithText(strings.didNotLoad).assertDoesNotExist()
        // Close and the default slot's retry: the only two buttons.
        onAllNodes(hasClickAction()).assertCountEquals(2)
        onNode(hasClickAction() and !hasContentDescription(strings.close)).performClick()
        assertEquals(listOf<PersonSwitcherIntent>(PersonSwitcherIntent.Retry), intents)
    }

    private fun ComposeUiTest.show(
        state: PersonSwitcherState,
        host: @Composable (@Composable () -> Unit) -> Unit = { it() },
    ) {
        setContent {
            AppTheme(darkTheme = false) {
                host { PersonSwitcherScreen(state, onIntent = { intents += it }) }
            }
        }
        waitForIdle()
    }
}

/** The merged text a screen reader reads, in order. */
private fun readAs(vararg texts: String) =
    SemanticsMatcher.expectValue(SemanticsProperties.Text, texts.map { AnnotatedString(it) })
