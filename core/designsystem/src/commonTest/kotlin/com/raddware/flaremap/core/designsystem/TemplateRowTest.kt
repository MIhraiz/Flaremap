package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val ECZEMA = "Eczema"
private const val ASTHMA = "Asthma"
private val IsCheckbox = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Checkbox)
private val NARROW = 240.dp
private const val FEW_FRAMES = 3

/** A11Y-01, A11Y-03, A11Y-04, A11Y-06, UI-15 for the onboarding template row (`DESIGN_SYSTEM.md` section 11). */
class TemplateRowTest {
    @Test
    fun eachRowIsACheckboxAndChoosingOneTogglesIt() = runComposeUiTest {
        var chosen by mutableStateOf(setOf(ECZEMA))
        val toggle = { label: String, on: Boolean -> chosen = if (on) chosen + label else chosen - label }
        setContent { Themed { Rows(chosen, onToggle = toggle) } }

        row(ECZEMA).assertExists()
        assertEquals(ToggleableState.On, stateOf(row(ECZEMA)))
        assertEquals(ToggleableState.Off, stateOf(row(ASTHMA)))

        row(ASTHMA).performClick()
        waitForIdle()
        assertEquals(setOf(ECZEMA, ASTHMA), chosen, "Several can be chosen")

        row(ECZEMA).performClick()
        waitForIdle()
        assertEquals(setOf(ASTHMA), chosen)
    }

    @Test
    fun onlyAChosenRowHasTheCheckAndThePrimaryContainerFill() = runComposeUiTest {
        setContent { Themed { Rows(setOf(ECZEMA), onToggle = { _, _ -> }) } }

        assertEquals(1, onAllNodesWithTag(TEMPLATE_CHECK_TAG, useUnmergedTree = true).fetchSemanticsNodes().size)
        assertTrue(fillOf(row(ECZEMA)).isNear(LightColors.primaryContainer, FILL_TOLERANCE), "Chosen fill")
        assertTrue(fillOf(row(ASTHMA)).isNear(LightColors.surfaceContainer, FILL_TOLERANCE), "Fill on its own")
    }

    @Test
    fun theCornersAreLarge() = runComposeUiTest {
        setContent { Themed { Rows(setOf(ECZEMA), onToggle = { _, _ -> }) } }

        val pixels = row(ECZEMA).captureToImage().toPixelMap()
        val firstInked = (0 until pixels.width).first { pixels[it, 0].alpha >= 0.5f }
        // The top line of pixels starts where a 16dp corner meets it: about 12 to 13dp in, where 12dp corners start
        // under 10dp in and 20dp corners past 15dp.
        val clear = firstInked / density.density
        assertTrue(clear in 10.5f..14.5f, "The top edge starts $clear dp in")
    }

    @Test
    fun rowsAre56HighAndThe44AtCompact() = runComposeUiTest {
        var profile by mutableStateOf(AppDensity.Default)
        setContent { Themed(appDensity = profile) { Rows(setOf(ECZEMA), onToggle = { _, _ -> }) } }

        for ((each, height) in mapOf(AppDensity.Default to 56.dp, AppDensity.Compact to 44.dp)) {
            profile = each
            waitForIdle()
            assertEquals(height, heightOf(row(ECZEMA)), "$each chosen")
            assertEquals(height, heightOf(row(ASTHMA)), "$each on its own")
        }
    }

    @Test
    fun theRowGrowsWithItsText() = runComposeUiTest {
        var scale by mutableFloatStateOf(1f)
        setContent {
            Themed(fontScale = scale) {
                Box(Modifier.width(NARROW)) { AppTemplateRow(LONG_LABEL, checked = true, onCheckedChange = {}) }
            }
        }
        val normal = heightOf(row(LONG_LABEL))

        scale = 2f
        waitForIdle()

        assertTrue(heightOf(row(LONG_LABEL)) > normal, "Not taller at 200%")
    }

    @Test
    fun theCheckIsAtTheEndInBothDirections() = runComposeUiTest {
        var direction by mutableStateOf(LayoutDirection.Ltr)
        setContent { Themed(language = direction.language) { Rows(setOf(ECZEMA), onToggle = { _, _ -> }) } }

        for (way in LayoutDirection.entries) {
            direction = way
            waitForIdle()
            val check = onAllNodesWithTag(TEMPLATE_CHECK_TAG, useUnmergedTree = true)[0].getUnclippedBoundsInRoot()
            val text = onNodeWithText(ECZEMA, useUnmergedTree = true).getUnclippedBoundsInRoot()
            assertEquals(way == LayoutDirection.Ltr, check.left > text.left, "$way")
        }
    }

    @Test
    fun choosingARowFadesItsFillAndMovesNothingWithFullOrReducedMotion() = runComposeUiTest {
        var reduced by mutableStateOf(false)
        var chosen by mutableStateOf(emptySet<String>())
        setContent { Themed(reducedMotion = reduced) { Rows(chosen, onToggle = { _, _ -> }) } }

        for (motionReduced in listOf(false, true)) {
            reduced = motionReduced
            chosen = emptySet()
            waitForIdle()
            val settledRow = boundsOf(row(ECZEMA))
            val settledLabel = onNodeWithText(ECZEMA, useUnmergedTree = true).getUnclippedBoundsInRoot()
            mainClock.autoAdvance = false
            chosen = setOf(ECZEMA)
            repeat(FEW_FRAMES) { mainClock.advanceTimeByFrame() }
            val fill = fillOf(row(ECZEMA))
            assertFalse(fill.isNear(LightColors.primaryContainer, FILL_TOLERANCE), "reduced = $motionReduced: fading")
            assertEquals(settledRow, boundsOf(row(ECZEMA)), "reduced = $motionReduced: the row stays")
            val label = onNodeWithText(ECZEMA, useUnmergedTree = true).getUnclippedBoundsInRoot()
            assertEquals(settledLabel, label, "reduced = $motionReduced: the label stays")
            mainClock.autoAdvance = true
            waitForIdle()
            assertTrue(fillOf(row(ECZEMA)).isNear(LightColors.primaryContainer, FILL_TOLERANCE), "Ends chosen")
        }
    }

    @androidx.compose.runtime.Composable
    private fun Rows(chosen: Set<String>, onToggle: (String, Boolean) -> Unit) {
        Column {
            for (label in listOf(ECZEMA, ASTHMA)) {
                AppTemplateRow(label, checked = label in chosen, onCheckedChange = { onToggle(label, it) })
            }
        }
    }

    private fun ComposeUiTest.row(label: String) = onNode(IsCheckbox and hasText(label))

    private fun stateOf(node: SemanticsNodeInteraction): ToggleableState =
        node.fetchSemanticsNode().config[SemanticsProperties.ToggleableState]

    private fun boundsOf(node: SemanticsNodeInteraction): DpRect = node.getUnclippedBoundsInRoot()

    private fun heightOf(node: SemanticsNodeInteraction): Dp = boundsOf(node).let { it.bottom - it.top }

    /** The row's fill at its vertical middle, a quarter of the way in, clear of the label and the check. */
    private fun fillOf(node: SemanticsNodeInteraction): Color {
        val pixels = node.captureToImage().toPixelMap()
        return pixels[pixels.width * 3 / 5, pixels.height / 2].compositeOver(Color.White)
    }
}
