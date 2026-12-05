package com.raddware.flaremap.feature.demodetail.impl

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.raddware.flaremap.core.designsystem.AppDensity
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase
import flaremap.feature.demodetail.impl.generated.resources.Res
import flaremap.feature.demodetail.impl.generated.resources.demo_detail_back
import flaremap.feature.demodetail.impl.generated.resources.demo_detail_did_not_load
import flaremap.feature.demodetail.impl.generated.resources.demo_detail_no_text
import flaremap.feature.demodetail.impl.generated.resources.demo_detail_removed
import flaremap.feature.demodetail.impl.generated.resources.demo_detail_try_again
import flaremap.feature.demodetail.impl.generated.resources.demo_detail_updating
import org.jetbrains.compose.resources.getString
import kotlin.test.Test
import kotlin.test.assertEquals

/** The detail screen draws each phase and sends its intents (L2, L9; UI-06, UI-16); texts come from the resources. */
class DemoDetailScreenTest {
    private val detail = DemoDetail(id = "1", title = "Amber sample", note = "A short line")
    private val intents = mutableListOf<DemoDetailIntent>()

    @Test
    fun theItemShowsOnItsCardWithItsNameInTheBarAndBackLeaves() = runComposeUiTest {
        show(DemoDetailState(itemId = "1", phase = ScreenPhase.Content(), detail = detail))

        onAllNodes(isHeading() and hasText("Amber sample")).assertCountEquals(1)
        onNodeWithText("A short line").assertIsDisplayed()
        onNodeWithText(getString(Res.string.demo_detail_updating)).assertDoesNotExist()
        onNodeWithContentDescription(getString(Res.string.demo_detail_back)).performClick()

        assertEquals(listOf<DemoDetailIntent>(DemoDetailIntent.Back), intents)
    }

    /** Before the item loads only Back shows (review b4). */
    @Test
    fun whileLoadingTheBarHasBackAndNoName() = runComposeUiTest {
        show(DemoDetailState(itemId = "1", phase = ScreenPhase.Loading))

        onNodeWithContentDescription(getString(Res.string.demo_detail_back)).assertIsDisplayed()
        onAllNodes(isHeading()).assertCountEquals(0)
    }

    @Test
    fun aRefreshShowsTheUpdatingPillAndKeepsTheCard() = runComposeUiTest {
        show(DemoDetailState(itemId = "1", phase = ScreenPhase.Content(isRefreshing = true), detail = detail))

        onNodeWithText(getString(Res.string.demo_detail_updating)).assertIsDisplayed()
        onNodeWithText("A short line").assertIsDisplayed()
    }

    /** An item with no text keeps its name in the bar, and the empty state's "Back" leaves (L2). */
    @Test
    fun anItemWithNoTextShowsItsNameAndBackLeaves() = runComposeUiTest {
        val empty = DemoDetail(id = "4", title = "Dune sample", note = "")
        show(DemoDetailState(itemId = "4", phase = ScreenPhase.Empty, detail = empty))

        onAllNodes(isHeading() and hasText("Dune sample")).assertCountEquals(1)
        onNodeWithText(getString(Res.string.demo_detail_no_text)).assertIsDisplayed()
        onNode(hasText(getString(Res.string.demo_detail_back)) and hasClickAction()).performClick()

        assertEquals(listOf<DemoDetailIntent>(DemoDetailIntent.Back), intents)
    }

    /** E2: its own message, and "Try again" is Retry (UI-16). */
    @Test
    fun aDetailThatDidNotLoadIsWordedAndTryAgainIsRetry() = runComposeUiTest {
        show(DemoDetailState(itemId = "1", phase = ScreenPhase.Error(DemoDetailFailure.DidNotLoad)))

        onNodeWithText(getString(Res.string.demo_detail_did_not_load)).assertIsDisplayed()
        onNodeWithText(getString(Res.string.demo_detail_try_again)).performClick()

        assertEquals(listOf<DemoDetailIntent>(DemoDetailIntent.Retry), intents)
    }

    /** E3: "This item was removed" with no name in the bar (n5), and its "Back" leaves. */
    @Test
    fun aRemovedItemIsWordedWithNoNameAndBackLeaves() = runComposeUiTest {
        show(DemoDetailState(itemId = "9", phase = ScreenPhase.Error(DemoDetailFailure.Removed)))

        onNodeWithText(getString(Res.string.demo_detail_removed)).assertIsDisplayed()
        onAllNodes(isHeading()).assertCountEquals(0)
        onNodeWithText(getString(Res.string.demo_detail_try_again)).assertDoesNotExist()
        onNode(hasText(getString(Res.string.demo_detail_back)) and hasClickAction()).performClick()

        assertEquals(listOf<DemoDetailIntent>(DemoDetailIntent.Back), intents)
    }

    /** E6: a failure with no kind keeps the default slot's message, not one of the detail's own, and still retries. */
    @Test
    fun anUnknownFailureIsNotWordedAsTheDetailsOwn() = runComposeUiTest {
        show(DemoDetailState(itemId = "1", phase = ScreenPhase.Error(ScreenError.Unexpected)))

        onNodeWithText(getString(Res.string.demo_detail_did_not_load)).assertDoesNotExist()
        onNodeWithText(getString(Res.string.demo_detail_removed)).assertDoesNotExist()
        onNode(hasClickAction() and !hasContentDescription(getString(Res.string.demo_detail_back))).performClick()

        assertEquals(listOf<DemoDetailIntent>(DemoDetailIntent.Retry), intents)
    }

    /**
     * The card's text sits the Default sizes from the pane's start, its top bar's height, the gap under the bar and
     * the card padding from the top, with the name 8dp over its text (`HANDOFF-21.md` 3.2: 64dp bar, card padding 16).
     */
    @Test
    fun atDefaultDensityTheCardSitsAtTheOriginalDistances() = runComposeUiTest {
        show(DemoDetailState(itemId = "1", phase = ScreenPhase.Content(), detail = detail))

        val name = onNode(hasText("Amber sample") and !isHeading()).getBoundsInRoot()
        val text = onNodeWithText("A short line").getBoundsInRoot()
        assertEquals(CARD_TEXT_START_DEFAULT, name.left.value, DISTANCE_TOLERANCE, "The card's text from the start")
        assertEquals(CARD_TEXT_TOP_DEFAULT, name.top.value, DISTANCE_TOLERANCE, "The name from the top")
        assertEquals(TEXT_GAP_DEFAULT, text.top.value - name.bottom.value, DISTANCE_TOLERANCE, "Name to text")
    }

    /** HANDOFF-21.md 3.2 and the frame: the card 12dp inside its pane and 4dp under a 48dp bar; name to text 6dp. */
    @Test
    fun atCompactDensityTheCardSitsAtTheCompactDistances() = runComposeUiTest {
        show(
            DemoDetailState(itemId = "1", phase = ScreenPhase.Content(), detail = detail),
            appDensity = AppDensity.Compact,
        )

        val name = onNode(hasText("Amber sample") and !isHeading()).getBoundsInRoot()
        val text = onNodeWithText("A short line").getBoundsInRoot()
        assertEquals(CARD_TEXT_START_COMPACT, name.left.value, DISTANCE_TOLERANCE, "The card's text from the start")
        assertEquals(CARD_TEXT_TOP_COMPACT, name.top.value, DISTANCE_TOLERANCE, "The name from the top")
        assertEquals(TEXT_GAP_COMPACT, text.top.value - name.bottom.value, DISTANCE_TOLERANCE, "Name to text")
    }

    /** The updating pill is a block over the card: 8dp from the card at both densities (no Compact value is drawn). */
    @Test
    fun theUpdatingPillIsABlockGapAboveTheCardAtBothDensities() {
        val phase = ScreenPhase.Content(isRefreshing = true)
        val refreshing = DemoDetailState(itemId = "1", phase = phase, detail = detail)
        val cardPaddings = mapOf(AppDensity.Default to CARD_PADDING_DEFAULT, AppDensity.Compact to CARD_PADDING_COMPACT)
        val gaps = mutableMapOf<AppDensity, Float>()
        for ((appDensity, padding) in cardPaddings) {
            runComposeUiTest {
                show(refreshing, appDensity)
                val pill = onNodeWithText(getString(Res.string.demo_detail_updating)).getBoundsInRoot()
                val name = onNode(hasText("Amber sample") and !isHeading()).getBoundsInRoot()
                gaps[appDensity] = name.top.value - pill.bottom.value - padding
            }
        }

        assertEquals(mapOf(AppDensity.Default to BLOCK_GAP, AppDensity.Compact to BLOCK_GAP), gaps)
    }

    private fun ComposeUiTest.show(state: DemoDetailState, appDensity: AppDensity = AppDensity.Default) {
        setContent {
            AppTheme(darkTheme = false, density = appDensity) {
                DemoDetailScreen(state = state, onIntent = { intents += it })
            }
        }
    }

    private companion object {
        const val DISTANCE_TOLERANCE = 0.5f
        const val CARD_PADDING_DEFAULT = 16f
        const val CARD_PADDING_COMPACT = 12f
        const val BLOCK_GAP = 8f

        // Pane inset + card padding from the start; bar + gap under it + card padding from the top; name to text.
        const val CARD_TEXT_START_DEFAULT = 32f
        const val CARD_TEXT_TOP_DEFAULT = 88f
        const val TEXT_GAP_DEFAULT = 8f
        const val CARD_TEXT_START_COMPACT = 24f
        const val CARD_TEXT_TOP_COMPACT = 64f
        const val TEXT_GAP_COMPACT = 6f
    }
}
