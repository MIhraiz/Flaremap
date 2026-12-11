package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import com.raddware.flaremap.core.localization.AppLanguage
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

private const val TAG = "component"
private const val SETTLE_MILLIS = 2_000L
private const val ARABIC = "مرحبا بكم"
private val Width = 240.dp

/** A11Y-06 for the switch and the text field; UI-05 and A11Y-05 for each component (ADR 0007). */
class MotionAndDirectionTest {
    @Test
    fun withFullMotionTheSwitchThumbIsStillMovingAFewFramesAfterAToggle() {
        assertTrue(switchStillChangingAfterToggle(reducedMotion = false))
    }

    @Test
    fun withReducedMotionTheSwitchThumbIsAtItsEndAFewFramesAfterAToggle() {
        assertTrue(!switchStillChangingAfterToggle(reducedMotion = true))
    }

    @Test
    fun withFullMotionTheTextFieldLabelIsStillMovingAFewFramesAfterFocus() {
        val (early, settled) = labelBoundsAfterFocus(reducedMotion = false)
        assertNotEquals(settled, early)
    }

    @Test
    fun withReducedMotionTheTextFieldLabelIsInPlaceAFewFramesAfterFocus() {
        val (early, settled) = labelBoundsAfterFocus(reducedMotion = true)
        assertEquals(settled, early)
    }

    @Test
    fun theButtonLabelStaysCentredAndInsideRightToLeftAndAtTwiceTheFontSize() {
        for (fontScale in listOf(1f, 2f)) {
            runComposeUiTest {
                setContent {
                    Themed(fontScale = fontScale, language = AppLanguage.Arabic) {
                        AppButton(LONG_LABEL, onClick = {}, modifier = Modifier.testTag(TAG).width(Width))
                    }
                }
                val button = onNodeWithTag(TAG).getBoundsInRoot()
                val label = onNodeWithText(LONG_LABEL, useUnmergedTree = true).getBoundsInRoot()
                assertTrue(button.contains(label), "label $label outside $button at $fontScale")
                assertTrue(abs((centre(button) - centre(label)).value) < 1f, "label not centred at $fontScale")
            }
        }
    }

    @Test
    fun theTextFieldLabelIsAtTheStartRightToLeft() = runComposeUiTest {
        setContent {
            Themed(language = AppLanguage.Arabic) {
                AppTextField("", onValueChange = {}, label = "Name", modifier = Modifier.testTag(TAG).width(Width))
            }
        }
        val field = onNodeWithTag(TAG).getBoundsInRoot()
        val label = onNodeWithText("Name", useUnmergedTree = true).getBoundsInRoot()

        assertTrue(field.right - label.right < label.left - field.left, "label $label is not at the right of $field")
    }

    @Test
    fun textWrapsAtTwiceTheFontSizeAndRunsFromTheRightRightToLeft() {
        val normal = textHeight(fontScale = 1f)
        val large = textHeight(fontScale = 2f)
        assertTrue(large > normal * 2 - 1.dp, "text at 200% is $large, at 100% $normal")

        runComposeUiTest {
            setContent {
                Themed(language = AppLanguage.Arabic) { AppText(ARABIC, Modifier.testTag(TAG).width(Width)) }
            }
            val image = onNodeWithTag(TAG).captureToImage()
            val (left, right) = image.toPixels().inkPerHalf(image.width)
            assertTrue(right > left, "ink left $left, right $right")
        }
    }

    @Test
    fun theScaffoldKeepsContentBelowAGrowingTopBarRightToLeft() {
        val normal = scaffoldContentTop(fontScale = 1f)
        val large = scaffoldContentTop(fontScale = 2f)

        assertTrue(large.top > normal.top, "content top at 200% is ${large.top}, at 100% ${normal.top}")
        assertEquals(LayoutDirection.Rtl, large.direction)
    }

    private class ContentPlacement(val top: Dp, val direction: LayoutDirection)

    private fun scaffoldContentTop(fontScale: Float): ContentPlacement {
        var top = 0.dp
        var direction = LayoutDirection.Ltr
        runComposeUiTest {
            setContent {
                Themed(fontScale = fontScale, language = AppLanguage.Arabic) {
                    AppScaffold(topBar = { AppText(LONG_LABEL, style = AppTheme.typography.titleMedium) }) { padding ->
                        direction = LocalLayoutDirection.current
                        Box(Modifier.padding(padding).fillMaxSize().testTag(TAG))
                    }
                }
            }
            top = onNodeWithTag(TAG).getBoundsInRoot().top
        }
        return ContentPlacement(top, direction)
    }

    private fun textHeight(fontScale: Float): Dp {
        var height = 0.dp
        runComposeUiTest {
            setContent { Themed(fontScale = fontScale) { AppText(LONG_LABEL, Modifier.testTag(TAG).width(Width)) } }
            height = onNodeWithTag(TAG).getBoundsInRoot().height
        }
        return height
    }

    private fun switchStillChangingAfterToggle(reducedMotion: Boolean): Boolean {
        var changing = false
        runComposeUiTest {
            mainClock.autoAdvance = false
            var checked by mutableStateOf(false)
            setContent {
                Themed(reducedMotion = reducedMotion) {
                    AppSwitch(checked, onCheckedChange = {}, label = "Reminders", Modifier.testTag(TAG))
                }
            }
            mainClock.advanceTimeByFrame()
            // Set the state rather than clicking, so no press ripple is drawn.
            checked = true
            repeat(3) { mainClock.advanceTimeByFrame() }
            val early = onNodeWithTag(TAG).captureToImage().toPixels()
            mainClock.advanceTimeBy(SETTLE_MILLIS)
            changing = !early.contentEquals(onNodeWithTag(TAG).captureToImage().toPixels())
        }
        return changing
    }

    private fun labelBoundsAfterFocus(reducedMotion: Boolean): Pair<DpRect, DpRect> {
        var early = DpRect(0.dp, 0.dp, 0.dp, 0.dp)
        var settled = early
        runComposeUiTest {
            mainClock.autoAdvance = false
            setContent {
                Themed(reducedMotion = reducedMotion) {
                    AppTextField("", onValueChange = {}, label = "Name", modifier = Modifier.testTag(TAG))
                }
            }
            mainClock.advanceTimeByFrame()
            onNodeWithTag(TAG).requestFocus()
            repeat(3) { mainClock.advanceTimeByFrame() }
            early = label()
            mainClock.advanceTimeBy(SETTLE_MILLIS)
            settled = label()
        }
        return early to settled
    }

    private fun ComposeUiTest.label(): DpRect = onNodeWithText("Name", useUnmergedTree = true).getBoundsInRoot()

    private fun centre(bounds: DpRect): Dp = (bounds.left + bounds.right) / 2

    private fun DpRect.contains(other: DpRect): Boolean =
        other.left >= left && other.right <= right && other.top >= top && other.bottom <= bottom

    private fun androidx.compose.ui.graphics.ImageBitmap.toPixels(): IntArray =
        IntArray(width * height).also { readPixels(it) }

    /** The number of ink pixels in the left and the right half of an image [width] wide. */
    private fun IntArray.inkPerHalf(width: Int): Pair<Int, Int> {
        var left = 0
        var right = 0
        forEachIndexed { index, pixel ->
            if (isInk(pixel)) if (index % width < width / 2) left++ else right++
        }
        return left to right
    }

    private companion object {
        const val ALPHA_SHIFT = 24
        const val CHANNEL = 0xFF
        const val HALF = 128

        /** An opaque, dark pixel: text drawn on a light or empty background. */
        fun isInk(pixel: Int): Boolean {
            val alpha = pixel ushr ALPHA_SHIFT
            val brightness = ((pixel shr 16 and CHANNEL) + (pixel shr 8 and CHANNEL) + (pixel and CHANNEL)) / 3
            return alpha > HALF && brightness < HALF
        }
    }
}
