package com.raddware.flaremap.feature.demo.impl

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.v2.runComposeUiTest
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.feature.demo.impl.gap.GapCase
import com.raddware.flaremap.feature.demo.impl.gap.GapMode
import com.raddware.flaremap.feature.demo.impl.gap.GapSetup
import flaremap.feature.demo.impl.generated.resources.Res
import flaremap.feature.demo.impl.generated.resources.gap_acknowledge
import flaremap.feature.demo.impl.generated.resources.gap_candidate
import flaremap.feature.demo.impl.generated.resources.gap_case_processor_throws
import flaremap.feature.demo.impl.generated.resources.gap_case_reducer_throws
import flaremap.feature.demo.impl.generated.resources.gap_leave
import flaremap.feature.demo.impl.generated.resources.gap_send_tick
import flaremap.feature.demo.impl.generated.resources.gap_status_no_response
import flaremap.feature.demo.impl.generated.resources.gap_status_store_stopped
import flaremap.feature.demo.impl.generated.resources.gap_status_undo_held
import org.jetbrains.compose.resources.getString
import kotlin.test.Test
import kotlin.test.assertEquals

/** The screen draws each card's line and wires its controls; the texts come from the resources (any locale). */
class GapDemoScreenTest {
    private fun state(enabled: Boolean, statuses: Map<GapCase, CaseStatus>) = GapDemoState(
        phase = ScreenPhase.Content(),
        setup = GapSetup(GapMode.Sketch, failFast = false),
        cards = GapCase.entries.map { GapCard(it, statuses[it] ?: CaseStatus.NotRun, runs = 0, enabled = enabled) },
    )

    @Test
    fun aStoppedStoreShowsItsCauseAndDisablesEveryCaseButtonButNotTheSwitches() = runComposeUiTest {
        val stopped = getString(Res.string.gap_status_store_stopped, "IllegalStateException")
        val noResponse = getString(Res.string.gap_status_no_response)
        val first = getString(Res.string.gap_case_processor_throws)
        val second = getString(Res.string.gap_case_reducer_throws)
        val leave = getString(Res.string.gap_leave)
        val candidate = getString(Res.string.gap_candidate)
        val intents = mutableListOf<GapDemoIntent>()
        val statuses = GapCase.entries.associateWith { CaseStatus.NoResponse } +
            (GapCase.ProcessorThrows to CaseStatus.StoreStopped("IllegalStateException"))
        setContent {
            AppTheme(darkTheme = false) { GapDemoScreen(state(enabled = false, statuses), { intents += it }) }
        }

        onNodeWithText(stopped).assertIsDisplayed()
        onNodeWithText(second).assertIsNotEnabled()
        onNodeWithText(first).assertIsNotEnabled()
        onNodeWithText(leave).performScrollTo().assertIsNotEnabled()
        assertEquals(GapCase.entries.size - 1, onAllNodesWithTextCount(noResponse))

        onNodeWithText(candidate).performScrollTo().assertIsOff().assertIsEnabled().performClick()
        assertEquals(listOf<GapDemoIntent>(GapDemoIntent.SetCandidate(isOn = true)), intents)
    }

    @Test
    fun eachButtonSendsItsIntentAndAcknowledgeIsEnabledOnlyWhileTheOfferIsHeld() = runComposeUiTest {
        val first = getString(Res.string.gap_case_processor_throws)
        val leave = getString(Res.string.gap_leave)
        val tick = getString(Res.string.gap_send_tick)
        val acknowledge = getString(Res.string.gap_acknowledge)
        val held = getString(Res.string.gap_status_undo_held, 0)
        val intents = mutableListOf<GapDemoIntent>()
        var current by mutableStateOf(state(enabled = true, emptyMap()))
        setContent { AppTheme(darkTheme = false) { GapDemoScreen(current, { intents += it }) } }

        onNodeWithText(acknowledge).performScrollTo().assertIsNotEnabled()
        onNodeWithText(first).performScrollTo().performClick()
        onNodeWithText(leave).performScrollTo().performClick()
        onNodeWithText(tick).performScrollTo().performClick()
        assertEquals(
            listOf(GapDemoIntent.Run(GapCase.ProcessorThrows), GapDemoIntent.Leave, GapDemoIntent.SendTick),
            intents,
        )

        current = state(enabled = true, mapOf(GapCase.UndoOffer to CaseStatus.UndoHeld(ticks = 0)))
        onNodeWithText(held).performScrollTo().assertIsDisplayed()
        onNodeWithText(acknowledge).performScrollTo().assertIsEnabled().performClick()
        assertEquals(GapDemoIntent.AcknowledgeUndo, intents.last())
    }

    private fun ComposeUiTest.onAllNodesWithTextCount(text: String): Int =
        onAllNodes(hasText(text)).fetchSemanticsNodes().size
}
