package com.raddware.flaremap.feature.demo.impl.list

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase
import flaremap.feature.demo.impl.generated.resources.Res
import flaremap.feature.demo.impl.generated.resources.demo_list_did_not_load
import flaremap.feature.demo.impl.generated.resources.demo_list_empty
import flaremap.feature.demo.impl.generated.resources.demo_list_reload
import flaremap.feature.demo.impl.generated.resources.demo_list_title
import flaremap.feature.demo.impl.generated.resources.demo_list_try_again
import flaremap.feature.demo.impl.generated.resources.demo_list_updating
import org.jetbrains.compose.resources.getString
import kotlin.test.Test
import kotlin.test.assertEquals

/** The list screen draws each phase and sends its intents (L3, L9; UI-06, UI-16); the texts come from the resources. */
class DemoListScreenTest {
    private val items = listOf(
        DemoItem(id = "1", title = "Amber sample", line = "A short line"),
        DemoItem(id = "4", title = "Dune sample", line = null),
    )
    private val intents = mutableListOf<DemoListIntent>()

    @Test
    fun theRowsShowUnderTheTitleAndEachOpensItsItem() = runComposeUiTest {
        show(DemoListState(phase = ScreenPhase.Content(), items = items))

        onNodeWithText(getString(Res.string.demo_list_title)).assertIsDisplayed()
        onNodeWithText("A short line", substring = true).assertIsDisplayed()
        onNodeWithText(getString(Res.string.demo_list_updating)).assertDoesNotExist()
        onNodeWithText("Dune sample", substring = true).performClick()
        onNodeWithText("Amber sample", substring = true).performClick()

        assertEquals(listOf<DemoListIntent>(DemoListIntent.Open("4"), DemoListIntent.Open("1")), intents)
    }

    /** Outside the list-detail scene, as on one pane, the open item is not selected (ADR 0010, decision 1). */
    @Test
    fun theOpenItemIsNotSelectedWhenTheListIsNotBesideADetail() = runComposeUiTest {
        show(DemoListState(phase = ScreenPhase.Content(), items = items, openItemId = "1"))

        onNodeWithText("Amber sample", substring = true).assertIsDisplayed()
        onAllNodes(isSelected()).assertCountEquals(0)
    }

    @Test
    fun theTitleStaysWhileLoading() = runComposeUiTest {
        show(DemoListState(phase = ScreenPhase.Loading))

        onNodeWithText(getString(Res.string.demo_list_title)).assertIsDisplayed()
        onNodeWithText(getString(Res.string.demo_list_updating)).assertDoesNotExist()
    }

    @Test
    fun aRefreshShowsTheUpdatingPillAndKeepsTheRows() = runComposeUiTest {
        show(DemoListState(phase = ScreenPhase.Content(isRefreshing = true), items = items))

        onNodeWithText(getString(Res.string.demo_list_updating)).assertIsDisplayed()
        onNodeWithText("Amber sample", substring = true).assertIsDisplayed()
    }

    @Test
    fun theEmptyListsReloadIsRetry() = runComposeUiTest {
        show(DemoListState(phase = ScreenPhase.Empty))

        onNodeWithText(getString(Res.string.demo_list_title)).assertIsDisplayed()
        onNodeWithText(getString(Res.string.demo_list_empty)).assertIsDisplayed()
        onNodeWithText(getString(Res.string.demo_list_reload)).performClick()

        assertEquals(listOf<DemoListIntent>(DemoListIntent.Retry), intents)
    }

    /** E1: the list's own failure has its own message, and "Try again" is Retry (UI-16). */
    @Test
    fun theListsOwnFailureIsWordedAndTryAgainIsRetry() = runComposeUiTest {
        show(DemoListState(phase = ScreenPhase.Error(DemoListFailure.DidNotLoad)))

        onNodeWithText(getString(Res.string.demo_list_title)).assertIsDisplayed()
        onNodeWithText(getString(Res.string.demo_list_did_not_load)).assertIsDisplayed()
        onNodeWithText(getString(Res.string.demo_list_try_again)).performClick()

        assertEquals(listOf<DemoListIntent>(DemoListIntent.Retry), intents)
    }

    /** E6: a failure with no kind keeps the default slot's message, not the list's own, and still retries. */
    @Test
    fun anUnknownFailureIsNotWordedAsTheListsOwn() = runComposeUiTest {
        show(DemoListState(phase = ScreenPhase.Error(ScreenError.Unexpected)))

        onNodeWithText(getString(Res.string.demo_list_did_not_load)).assertDoesNotExist()
        onNode(hasClickAction()).performClick()

        assertEquals(listOf<DemoListIntent>(DemoListIntent.Retry), intents)
    }

    private fun ComposeUiTest.show(state: DemoListState) {
        setContent {
            AppTheme(darkTheme = false) { DemoListScreen(state = state, onIntent = { intents += it }) }
        }
    }
}
