package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val SYSTEM = "System"
private const val LIGHT = "Light"
private const val HELPER = "Follows the phone's setting"
private const val GROUP = "group"
private val IsRadio = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton)
private val NARROW = 240.dp
private const val FEW_FRAMES = 3
private const val DOT_EDGE = 3.5f

/** A11Y-01, A11Y-03, A11Y-04, A11Y-05, UI-05 and UI-15 for the radio row (`DESIGN_SYSTEM.md` section 11). */
class RadioRowTest {
    @Test
    fun eachRowIsARadioButtonInOneGroupAndChoosingOneCallsIt() = runComposeUiTest {
        var choice by mutableStateOf(SYSTEM)
        setContent { Themed { Rows(choice, onChoose = { choice = it }) } }

        row(SYSTEM).assertIsSelected()
        row(LIGHT).assertIsNotSelected().performClick()
        waitForIdle()

        assertEquals(LIGHT, choice)
        row(LIGHT).assertIsSelected()
        row(SYSTEM).assertIsNotSelected()
        assertTrue(SemanticsProperties.SelectableGroup in onNodeWithTag(GROUP).fetchSemanticsNode().config)
    }

    @Test
    fun theHelperLineIsReadWithTheLabel() = runComposeUiTest {
        setContent { Themed { Rows(SYSTEM, onChoose = {}) } }

        onNode(IsRadio and hasText(SYSTEM) and hasText(HELPER)).assertExists()
    }

    @Test
    fun rowsAre64HighAtDefaultAnd44Or52AtCompact() = runComposeUiTest {
        var density by mutableStateOf(AppDensity.Default)
        setContent { Themed(appDensity = density) { Rows(SYSTEM, onChoose = {}) } }

        val expected = mapOf(
            AppDensity.Default to (64.dp to 64.dp),
            AppDensity.Compact to (52.dp to 44.dp),
        )
        for ((profile, heights) in expected) {
            density = profile
            waitForIdle()
            assertEquals(heights.first, heightOf(row(SYSTEM)), "$profile with a helper line")
            assertEquals(heights.second, heightOf(row(LIGHT)), "$profile with one line")
        }
    }

    @Test
    fun theRadioIsMaterials20dpRingAndTheChosenRowHasNoTint() = runComposeUiTest {
        setContent { Themed { Rows(SYSTEM, onChoose = {}) } }

        val radio = firstRadio().getUnclippedBoundsInRoot()
        assertEquals(24.dp, radio.right - radio.left, "Material's 20dp ring and 2dp around it (UNVERIFIED, DR18c)")
        val pixels = row(SYSTEM).captureToImage().toPixelMap()
        val fill = pixels[pixels.width - 4, pixels.height / 2].compositeOver(LightColors.surface)
        assertFalse(fill.isNear(LightColors.primaryContainer, FILL_TOLERANCE), "No selected tint")
    }

    @Test
    fun theRowGrowsWithItsText() = runComposeUiTest {
        var scale by mutableFloatStateOf(1f)
        setContent {
            Themed(fontScale = scale) {
                Box(Modifier.width(NARROW)) { AppRadioRow(LONG_LABEL, selected = true, onClick = {}, helper = HELPER) }
            }
        }
        val normal = heightOf(row(LONG_LABEL))

        scale = 2f
        waitForIdle()

        assertTrue(heightOf(row(LONG_LABEL)) > normal, "Not taller at 200%")
    }

    @Test
    fun theRadioIsAtTheStartInBothDirections() = runComposeUiTest {
        var direction by mutableStateOf(LayoutDirection.Ltr)
        setContent { Themed(language = direction.language) { Rows(SYSTEM, onChoose = {}) } }

        for (way in LayoutDirection.entries) {
            direction = way
            waitForIdle()
            val radio = firstRadio().getUnclippedBoundsInRoot()
            val text = onNodeWithText(SYSTEM, useUnmergedTree = true).getUnclippedBoundsInRoot()
            assertEquals(way == LayoutDirection.Ltr, radio.left < text.left, "$way")
        }
    }

    @Test
    fun withReducedMotionTheDotIsFullAtOnceAndWithFullMotionItIsStillGrowing() = runComposeUiTest {
        var reduced by mutableStateOf(false)
        var choice by mutableStateOf(LIGHT)
        // The setting changes while the rows are shown, as it does when the user changes it.
        setContent { Themed(reducedMotion = reduced) { Rows(choice, onChoose = {}) } }

        val full = mutableMapOf<Boolean, Boolean>()
        for (motionReduced in listOf(false, true)) {
            reduced = motionReduced
            choice = LIGHT
            waitForIdle()
            mainClock.autoAdvance = false
            choice = SYSTEM
            repeat(FEW_FRAMES) { mainClock.advanceTimeByFrame() }
            full[motionReduced] = dotReachesItsEdge()
            mainClock.autoAdvance = true
            waitForIdle()
            assertTrue(dotReachesItsEdge(), "reduced = $motionReduced: the dot ends full")
        }

        assertFalse(full.getValue(false), "With full motion the dot is still growing after $FEW_FRAMES frames")
        assertTrue(full.getValue(true), "With reduced motion it is full within $FEW_FRAMES frames")
    }

    /**
     * Whether the first radio's dot is drawn and reaches 3.5dp from its centre, inside the full dot (5dp wide as
     * Material draws it). The edge is compared with the centre, not with a colour: the ink fades in on the effects
     * spring, which reduced motion keeps.
     */
    private fun ComposeUiTest.dotReachesItsEdge(): Boolean {
        val pixels = firstRadio().captureToImage().toPixelMap()
        val offset = (DOT_EDGE * density.density).toInt()
        val centre = pixels[pixels.width / 2, pixels.height / 2].compositeOver(LightColors.surface)
        val edge = pixels[pixels.width / 2 + offset, pixels.height / 2].compositeOver(LightColors.surface)
        return !centre.isNear(LightColors.surface, EDGE_TOLERANCE) && edge.isNear(centre, EDGE_TOLERANCE)
    }

    @androidx.compose.runtime.Composable
    private fun Rows(choice: String, onChoose: (String) -> Unit) {
        AppRadioGroup(Modifier.testTag(GROUP)) {
            AppRadioRow(SYSTEM, choice == SYSTEM, onClick = { onChoose(SYSTEM) }, helper = HELPER)
            AppRadioRow(LIGHT, choice == LIGHT, onClick = { onChoose(LIGHT) })
        }
    }

    private fun ComposeUiTest.firstRadio() = onAllNodesWithTag(RADIO_TAG, useUnmergedTree = true)[0]

    private fun ComposeUiTest.row(label: String) = onNode(IsRadio and hasText(label))

    private fun heightOf(node: SemanticsNodeInteraction): Dp =
        node.getUnclippedBoundsInRoot().let { it.bottom - it.top }
}
