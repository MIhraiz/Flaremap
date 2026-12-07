package com.raddware.flaremap.feature.demo.impl.list

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.raddware.flaremap.core.designsystem.AppDensity
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase
import flaremap.feature.demo.impl.generated.resources.Res
import flaremap.feature.demo.impl.generated.resources.demo_list_did_not_load
import flaremap.feature.demo.impl.generated.resources.demo_list_empty
import flaremap.feature.demo.impl.generated.resources.demo_list_pick_an_item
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

    /** Rows a row gap apart, 4dp at both densities: the space between one row and the next (`REVIEW.md` d42). */
    @Test
    fun theRowsAreFourDpApartAtBothDensities() {
        val twoLines = listOf(DemoItem("1", "Amber sample", "A short line"), DemoItem("2", "Birch sample", "Another"))
        val pitches = mutableMapOf<AppDensity, Float>()
        for (appDensity in AppDensity.entries) {
            runComposeUiTest {
                show(DemoListState(phase = ScreenPhase.Content(), items = twoLines), appDensity)
                val first = onNodeWithText("Amber sample", substring = true).getBoundsInRoot()
                val second = onNodeWithText("Birch sample", substring = true).getBoundsInRoot()
                pitches[appDensity] = second.top.value - first.bottom.value
            }
        }

        assertEquals(mapOf(AppDensity.Default to ROW_GAP, AppDensity.Compact to ROW_GAP), pitches)
    }

    /** The updating pill pushes the rows down by its height and a block gap, 8dp, at both densities. */
    @Test
    fun theUpdatingPillSitsABlockGapAboveTheRowsAtBothDensities() {
        val one = listOf(DemoItem("1", "Amber sample", "A short line"))
        val shifts = mutableMapOf<AppDensity, Float>()
        for (appDensity in AppDensity.entries) {
            runComposeUiTest {
                show(DemoListState(phase = ScreenPhase.Content(isRefreshing = true), items = one), appDensity)
                val pill = onNodeWithText(getString(Res.string.demo_list_updating)).getBoundsInRoot()
                val row = onNodeWithText("Amber sample", substring = true).getBoundsInRoot()
                shifts[appDensity] = row.top.value - pill.bottom.value
            }
        }

        assertEquals(mapOf(AppDensity.Default to BLOCK_GAP, AppDensity.Compact to BLOCK_GAP), shifts)
    }

    /** The placeholder's picture is 96dp and the text a section gap, 16dp, under it, centred as a pair. */
    @Test
    fun thePlaceholderKeepsASectionGapUnderThePictureAtBothDensities() {
        val gaps = mutableMapOf<AppDensity, Float>()
        for (appDensity in AppDensity.entries) {
            runComposeUiTest {
                setContent { AppTheme(darkTheme = false, density = appDensity) { DemoListPlaceholder() } }
                val text = onNodeWithText(getString(Res.string.demo_list_pick_an_item)).getBoundsInRoot()
                val window = onRoot().getBoundsInRoot()
                // The pair is centred: text.top = (H - (96 + gap + textHeight)) / 2 + 96 + gap.
                val windowHeight = (window.bottom - window.top).value
                val textHeight = (text.bottom - text.top).value
                gaps[appDensity] = 2 * text.top.value - windowHeight - PICTURE + textHeight
            }
        }

        assertEquals(mapOf(AppDensity.Default to SECTION_GAP, AppDensity.Compact to SECTION_GAP), gaps)
    }

    private fun ComposeUiTest.show(state: DemoListState, appDensity: AppDensity = AppDensity.Default) {
        setContent {
            AppTheme(darkTheme = false, density = appDensity) {
                DemoListScreen(state = state, onIntent = { intents += it })
            }
        }
    }

    private companion object {
        const val ROW_GAP = 4f
        const val BLOCK_GAP = 8f
        const val SECTION_GAP = 16f
        const val PICTURE = 96f
    }
}
