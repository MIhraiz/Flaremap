package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val TAG = "chip"
private const val LABEL = "Eczema"
private val NARROW = 200.dp
private const val FEW_FRAMES = 3
private val IsCheckbox = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Checkbox)

/** A11Y-01, A11Y-03, A11Y-04, A11Y-05, UI-05 and UI-15 for the chip and the illness chip (`DESIGN_SYSTEM.md` 11). */
class ChipTest {
    @Test
    fun aChipIsASelectableCheckboxThatClicks() = runComposeUiTest {
        var selected by mutableStateOf(false)
        setContent { Themed { AppChip(LABEL, selected, onClick = { selected = !selected }) } }

        chip().assertIsNotSelected().performClick()
        waitForIdle()

        // [chip] finds the node by its checkbox role; this finds it by its name as well.
        onNode(IsCheckbox and hasText(LABEL)).assertIsSelected()
    }

    @Test
    fun theChipIs32HighOr28AtCompactInsideATargetOfTheThemesMinimum() = runComposeUiTest {
        var density by mutableStateOf(AppDensity.Default)
        setContent {
            Themed(appDensity = density) { AppChip(LABEL, selected = false, onClick = {}, Modifier.testTag(TAG)) }
        }

        val sizes = listOf(AppDensity.Default to (48.dp to 32.dp), AppDensity.Compact to (40.dp to 28.dp))
        for ((profile, size) in sizes) {
            val (target, height) = size
            density = profile
            waitForIdle()
            onNodeWithTag(TAG).assertHeightIsAtLeast(target).assertWidthIsAtLeast(target)
            assertEquals(target, onNodeWithTag(TAG).getUnclippedBoundsInRoot().let { it.bottom - it.top }, "$profile")
            assertEquals(height, chipHeight(), "$profile")
        }
    }

    @Test
    fun aTapInTheTargetOutsideTheChipReachesIt() = runComposeUiTest {
        var profileNow by mutableStateOf(AppDensity.Default)
        var clicks = 0
        setContent {
            Themed(appDensity = profileNow) {
                AppChip(LABEL, selected = false, onClick = { clicks++ }, modifier = Modifier.testTag(TAG))
            }
        }

        for (profile in AppDensity.entries) {
            profileNow = profile
            waitForIdle()
            val before = clicks
            val chipTop = chip().getUnclippedBoundsInRoot().top - onNodeWithTag(TAG).getUnclippedBoundsInRoot().top
            assertTrue(chipTop > 1.dp, "$profile: the chip sits inside its target")
            // 1dp inside the target's top edge, above the chip.
            onNodeWithTag(TAG).performTouchInput { click(Offset(width / 2f, 1.dp.toPx())) }
            waitForIdle()
            val afterTouch = clicks
            onNodeWithTag(TAG).performMouseInput { click(Offset(width / 2f, height - 1.dp.toPx())) }
            waitForIdle()
            assertEquals(before + 1, afterTouch, "$profile: a touch in the margin")
        }
    }

    @Test
    fun aSelectedChipIsPrimaryContainerWithTheCheck() = runComposeUiTest {
        setContent { Themed { AppChip(LABEL, selected = true, onClick = {}) } }

        onNodeWithTag(CHIP_CHECK_TAG, useUnmergedTree = true).assertExists()
        assertEquals(18.dp, iconSize(CHIP_CHECK_TAG))
        assertTrue(fill().isNear(LightColors.primaryContainer, FILL_TOLERANCE), "Selected fill")
    }

    @Test
    fun anUnselectedChipHasNoCheckAndItsPlacementsContainer() = runComposeUiTest {
        var placement by mutableStateOf(AppChipPlacement.Screen)
        setContent {
            Themed { AppChip(LABEL, selected = false, onClick = {}, options = AppChipOptions(placement = placement)) }
        }

        onNodeWithTag(CHIP_LEADING_TAG, useUnmergedTree = true).assertDoesNotExist()
        onNodeWithTag(CHIP_CHECK_TAG, useUnmergedTree = true).assertDoesNotExist()
        val expected = mapOf(
            AppChipPlacement.Screen to LightColors.surfaceContainer,
            AppChipPlacement.Card to LightColors.surface,
            AppChipPlacement.Sheet to LightColors.surfaceContainerHigh,
        )
        for ((where, color) in expected) {
            placement = where
            waitForIdle()
            assertTrue(fill().isNear(color, FILL_TOLERANCE), "$where: ${fill()} is not $color")
        }
    }

    @Test
    fun anUnselectedChipShowsItsIconAndASelectedOneTheCheckInstead() = runComposeUiTest {
        var selected by mutableStateOf(false)
        setContent {
            Themed { AppChip(LABEL, selected, onClick = {}, options = AppChipOptions(leadingIcon = AppIcons.Back)) }
        }

        onNodeWithTag(CHIP_LEADING_TAG, useUnmergedTree = true).assertExists()
        onNodeWithTag(CHIP_CHECK_TAG, useUnmergedTree = true).assertDoesNotExist()
        selected = true
        waitForIdle()
        onNodeWithTag(CHIP_CHECK_TAG, useUnmergedTree = true).assertExists()
        onNodeWithTag(CHIP_LEADING_TAG, useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun aDisabledChipTakesMaterialsDisabledColours() = runComposeUiTest {
        var enabled by mutableStateOf(true)
        setContent {
            Themed { AppChip(LABEL, selected = false, onClick = {}, options = AppChipOptions(enabled = enabled)) }
        }
        val enabledInk = darkestInk()

        enabled = false
        waitForIdle()

        chip().assertIsNotEnabled()
        assertTrue(enabledInk.isNear(LightColors.onSurface, EDGE_TOLERANCE), "Enabled label: $enabledInk")
        assertFalse(darkestInk().isNear(LightColors.onSurface, EDGE_TOLERANCE), "Disabled label: ${darkestInk()}")
    }

    @Test
    fun withReducedMotionTheCheckIsInPlaceAtOnceAndWithFullMotionItIsStillMoving() = runComposeUiTest {
        var reduced by mutableStateOf(false)
        var selected by mutableStateOf(false)
        setContent { Themed(reducedMotion = reduced) { AppChip(LABEL, selected, onClick = {}) } }

        val moving = mutableMapOf<Boolean, Boolean>()
        for (motionReduced in listOf(false, true)) {
            reduced = motionReduced
            selected = false
            waitForIdle()
            selected = true
            waitForIdle()
            val settled = labelLeft()
            selected = false
            waitForIdle()
            mainClock.autoAdvance = false
            selected = true
            repeat(FEW_FRAMES) { mainClock.advanceTimeByFrame() }
            moving[motionReduced] = labelLeft() != settled
            mainClock.autoAdvance = true
            waitForIdle()
        }

        assertTrue(moving.getValue(false), "With full motion the label is still moving aside for the check")
        assertFalse(moving.getValue(true), "With reduced motion it is in place within $FEW_FRAMES frames")
    }

    @Test
    fun theSelectedColourFadesIn() = runComposeUiTest {
        var selected by mutableStateOf(false)
        setContent { Themed(reducedMotion = true) { AppChip(LABEL, selected, onClick = {}) } }
        mainClock.autoAdvance = false

        selected = true
        mainClock.advanceTimeByFrame()
        mainClock.advanceTimeByFrame()
        val midway = fill()
        mainClock.advanceTimeBy(1000)

        assertFalse(midway.isNear(LightColors.primaryContainer, FILL_TOLERANCE), "Not at once, even when reduced")
        assertTrue(fill().isNear(LightColors.primaryContainer, FILL_TOLERANCE), "Then selected")
    }

    @Test
    fun aSelectedIdentityChipHasTheAccentPairTheCheckAndAnAccentOutline() = runComposeUiTest {
        val accent = LightAccents.terracotta
        setContent { Themed { AppIdentityChip(identity(accent), selected = true, onClick = {}) } }

        onNode(IsCheckbox and hasText(LABEL)).assertIsSelected()
        assertEquals(18.dp, iconSize(CHIP_CHECK_TAG))
        assertTrue(fill().isNear(accent.container, FILL_TOLERANCE), "Accent container")
        val pixels = chip().captureToImage().toPixelMap()
        assertTrue(pixels[pixels.width / 2, 1].isNear(accent.color, EDGE_TOLERANCE), "2dp accent outline")
    }

    @Test
    fun anUnselectedIdentityChipIsOnTheSheetsContainerWithItsShapeInTheAccent() = runComposeUiTest {
        val accent = LightAccents.blue
        setContent { Themed { AppIdentityChip(identity(accent), selected = false, onClick = {}) } }

        chip().assertIsNotSelected()
        assertEquals(IdentityChipMarkSize, iconSize())
        assertTrue(fill().isNear(LightColors.surfaceContainerHigh, FILL_TOLERANCE), "Sheet container")
        val pixels = chip().captureToImage().toPixelMap()
        assertFalse(pixels[pixels.width / 2, 1].isNear(accent.color, EDGE_TOLERANCE), "No outline")
    }

    @Test
    fun aDisabledIdentityChipIgnoresTapsAndFadesWholeInItsOwnColours() = runComposeUiTest {
        val accent = LightAccents.terracotta
        var selected by mutableStateOf(false)
        var clicks = 0
        setContent {
            Themed { AppIdentityChip(identity(accent), selected, onClick = { clicks++ }, enabled = false) }
        }

        chip().assertIsNotEnabled().performClick()
        assertEquals(0, clicks)
        val mark = onNodeWithTag(CHIP_LEADING_TAG, useUnmergedTree = true).captureToImage().toPixelMap()
        assertFaded(mark[mark.width / 2, mark.height / 2], accent.color, "the mark")

        selected = true
        waitForIdle()
        chip().assertIsSelected()
        onNodeWithTag(CHIP_CHECK_TAG, useUnmergedTree = true).assertExists()
        assertFaded(fill(), accent.container, "the accent container")
    }

    @Test
    fun theIdentityChipMarkIsItsShapeNotADot() = runComposeUiTest {
        val accent = LightAccents.blue
        var shape by mutableStateOf(AppIdentityShape.Diamond)
        setContent { Themed { AppIdentityChip(identity(accent, shape), selected = false, onClick = {}) } }

        fun mark() = onNodeWithTag(CHIP_LEADING_TAG, useUnmergedTree = true).captureToImage().toPixelMap()

        val diamond = mark()
        val centre = diamond[diamond.width / 2, diamond.height / 2]
        assertTrue(centre.isNear(accent.color, FILL_TOLERANCE), "Diamond centre")
        val inset = diamond.width / 5
        val corner = diamond[inset, inset]
        assertFalse(corner.isNear(accent.color, EDGE_TOLERANCE), "A diamond has no corner, a circle would")

        shape = AppIdentityShape.Square
        waitForIdle()
        val square = mark()
        assertTrue(square[1, square.height / 2].isNear(accent.color, EDGE_TOLERANCE), "A square reaches its sides")
        assertTrue(square[square.width / 2, 1].isNear(accent.color, EDGE_TOLERANCE), "A square reaches its top")
    }

    @Test
    fun theChipGrowsWithItsText() = runComposeUiTest {
        var scale by mutableFloatStateOf(1f)
        setContent {
            Themed(fontScale = scale) {
                Box(Modifier.width(NARROW)) { AppChip(LONG_LABEL, selected = true, onClick = {}) }
            }
        }
        val normal = chipHeight()

        scale = 2f
        waitForIdle()

        assertTrue(chipHeight() > normal, "${chipHeight()} at 200% is not taller than $normal")
        onNodeWithText(LONG_LABEL, useUnmergedTree = true).assertExists()
    }

    @Test
    fun theCheckIsAtTheStartInBothDirections() = runComposeUiTest {
        var direction by mutableStateOf(LayoutDirection.Ltr)
        setContent { Themed(language = direction.language) { AppChip(LABEL, selected = true, onClick = {}) } }

        for (way in LayoutDirection.entries) {
            direction = way
            waitForIdle()
            val check = onNodeWithTag(CHIP_CHECK_TAG, useUnmergedTree = true).getUnclippedBoundsInRoot()
            val text = onNodeWithText(LABEL, useUnmergedTree = true).getUnclippedBoundsInRoot()
            assertEquals(way == LayoutDirection.Ltr, check.left < text.left, "$way")
        }
    }

    private fun ComposeUiTest.chip() = onNode(IsCheckbox)

    private fun ComposeUiTest.chipHeight(): Dp = chip().getUnclippedBoundsInRoot().let { it.bottom - it.top }

    private fun ComposeUiTest.iconSize(tag: String = CHIP_LEADING_TAG): Dp =
        onNodeWithTag(tag, useUnmergedTree = true).getUnclippedBoundsInRoot().let { it.right - it.left }

    private fun ComposeUiTest.labelLeft(): Dp =
        onNodeWithText(LABEL, useUnmergedTree = true).getUnclippedBoundsInRoot().left

    /**
     * The darkest pixel of the chip seen over white, which is its label's ink on the light theme. A disabled chip has
     * no container, so its pixels are composited over white first.
     */
    private fun ComposeUiTest.darkestInk(): Color {
        val pixels = chip().captureToImage().toPixelMap()
        return (0 until pixels.width).flatMap { x -> (0 until pixels.height).map { y -> pixels[x, y] } }
            .map { it.compositeOver(Color.White) }
            .minBy { it.red + it.green + it.blue }
    }

    /** That [pixel], seen over white, is [colour] at Material's disabled opacity, seen over white. */
    private fun assertFaded(pixel: Color, colour: Color, what: String) {
        val expected = colour.copy(alpha = DISABLED_ALPHA).compositeOver(Color.White)
        assertTrue(pixel.compositeOver(Color.White).isNear(expected, FILL_TOLERANCE), "$what: $pixel")
    }

    /** The chip's fill, 4dp in from its start edge at mid height: inside the pill, before any icon or text. */
    private fun ComposeUiTest.fill(): Color {
        val pixels = chip().captureToImage().toPixelMap()
        return pixels[(4 * density.density).toInt(), pixels.height / 2]
    }
}

private fun identity(accent: AccentColors, shape: AppIdentityShape = AppIdentityShape.Arch) =
    AppIdentity(LABEL, accent, shape)
