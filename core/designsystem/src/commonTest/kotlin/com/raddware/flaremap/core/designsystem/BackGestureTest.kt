package com.raddware.flaremap.core.designsystem

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.DpRect
import androidx.navigationevent.NavigationEvent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

/**
 * A predictive back gesture on an entry that would ask previews no pop (ADR 0004, amendment of 2026-12-14, section 5;
 * owner, 2026-12-14: option (a)): both screens stay where they are while it runs, and the entry is asked once when it
 * completes; a cancelled gesture asks nobody. An entry that would not ask has its pop previewed as before. The `onBack`
 * the host hands to `NavDisplay` asks too, so a gesture that reaches `NavDisplay` never skips the question.
 */
@OptIn(ExperimentalTestApi::class)
class BackGestureTest {
    private val fixture = BackInterceptionFixture()

    @Test
    fun aGestureOnAFormThatAsksMovesNothingAndAsksOnceWhenItCompletes() = runComposeUiTest { asksOnCompletion() }

    @Test
    fun aGestureOnAPlainScreenThatAsksMovesNothingAndAsksOnceWhenItCompletes() = runComposeUiTest {
        fixture.formIsModal = false
        asksOnCompletion()
    }

    private fun ComposeUiTest.asksOnCompletion() {
        fixture.show(this, BACK_EXPANDED_DP)
        val before = bounds()

        startAndProgress()
        assertEquals(before, bounds(), "nothing moved during the gesture")
        assertEquals(0, fixture.formAsked)

        finish { fixture.back.backCompleted() }
        assertEquals(1, fixture.formAsked)
        assertEquals(listOf(BACK_SCREEN, BACK_FORM), fixture.stack.toList())
        assertEquals(0, fixture.pops)
    }

    @Test
    fun aCancelledGestureAsksNobody() = runComposeUiTest {
        fixture.formIsModal = false
        fixture.show(this, BACK_EXPANDED_DP)

        startAndProgress()
        finish { fixture.back.backCancelled() }

        assertEquals(0, fixture.formAsked)
        assertEquals(listOf(BACK_SCREEN, BACK_FORM), fixture.stack.toList())
    }

    @Test
    fun aGestureOnAScreenThatWouldNotAskPreviewsThePop() = runComposeUiTest {
        fixture.formIsModal = false
        fixture.formEnabled = false
        fixture.show(this, BACK_EXPANDED_DP)
        val before = bounds()

        startAndProgress()

        assertNotEquals(before, bounds(), "the pop is previewed")
        finish { fixture.back.backCompleted() }
        assertEquals(listOf(BACK_SCREEN), fixture.stack.toList())
    }

    /** As if the host's gesture handler were not the one asked: `NavDisplay`'s own back still asks. */
    @Test
    fun theOnBackGivenToNavDisplayAsksAFormThatIntercepts() = runComposeUiTest {
        fixture.show(this, BACK_EXPANDED_DP)

        runOnIdle { fixture.hostOnBack?.invoke() }
        waitForIdle()

        assertEquals(1, fixture.formAsked)
        assertEquals(listOf(BACK_SCREEN, BACK_FORM), fixture.stack.toList())
        assertEquals(0, fixture.pops)
    }

    private fun ComposeUiTest.startAndProgress() {
        mainClock.autoAdvance = false
        fixture.back.backStarted(NavigationEvent(progress = 0f))
        mainClock.advanceTimeByFrame()
        fixture.back.backProgressed(NavigationEvent(progress = HALF))
        mainClock.advanceTimeByFrame()
        mainClock.advanceTimeByFrame()
    }

    /** Ends the gesture by [end], then lets time run again until everything settles. */
    private fun ComposeUiTest.finish(end: () -> Unit) {
        end()
        mainClock.autoAdvance = true
        waitForIdle()
    }

    /** Where each of the two screens is drawn; one that is not composed has no entry, so its appearing shows. */
    private fun ComposeUiTest.bounds(): List<Pair<String, DpRect>> = listOf(BACK_SCREEN, BACK_FORM).flatMap { tag ->
        val nodes = onAllNodesWithTag(tag)
        nodes.fetchSemanticsNodes().indices.map { tag to nodes[it].getUnclippedBoundsInRoot() }
    }

    private companion object {
        const val HALF = 0.5f
    }
}
