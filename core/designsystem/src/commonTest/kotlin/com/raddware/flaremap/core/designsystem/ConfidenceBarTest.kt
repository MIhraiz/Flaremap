package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The confidence bar (`DESIGN_SYSTEM.md` section 11; Today `HANDOFF.md` section 5). */
class ConfidenceBarTest {
    @Test
    fun asManySegmentsAreSecondaryAsTheLevelSaysWithItsWord() = runComposeUiTest {
        var confidence by mutableStateOf(AppConfidence.Low)
        setContent {
            Themed { Box(Modifier.background(AppTheme.colors.surface)) { AppConfidenceBar(confidence) } }
        }

        for ((level, filled, word) in listOf(
            Triple(AppConfidence.Low, 1, "Low"),
            Triple(AppConfidence.Medium, 2, "Medium"),
            Triple(AppConfidence.High, 3, "High"),
        )) {
            confidence = level
            waitForIdle()
            val expected = List(3) { if (it < filled) LightColors.secondary else LightColors.outlineVariant }
            assertSegments(expected, "$level")
            onNodeWithContentDescription("Confidence ${word.lowercase()}").assertExists()
            val merged = onNodeWithContentDescription("Confidence ${word.lowercase()}").fetchSemanticsNode()
            assertEquals(false, SemanticsProperties.Text in merged.config, "$level: the word is not read twice")
            assertEquals(0, merged.children.size, "$level: one node")
            onNodeWithText(word).assertDoesNotExist()
        }
    }

    @Test
    fun theSegmentsFillFromTheStartAndTheWordFollowsThem() = runComposeUiTest {
        var direction by mutableStateOf(LayoutDirection.Ltr)
        setContent { Themed(language = direction.language) { AppConfidenceBar(AppConfidence.Low) } }

        for (way in LayoutDirection.entries) {
            direction = way
            waitForIdle()
            val (first, last) = bounds(segment(0)) to bounds(segment(2))
            val word = bounds(CONFIDENCE_WORD_TAG)
            assertEquals(way == LayoutDirection.Ltr, first.left < last.left, "$way: the first at the start")
            assertEquals(way == LayoutDirection.Ltr, last.left < word.left, "$way: the word after")
            assertEquals(24.dp, first.width, "$way")
            assertEquals(8.dp, first.height, "$way")
        }
        onNodeWithContentDescription(ArabicDesignSystemStrings.confidenceSpoken(AppConfidence.Low)).assertExists()
    }

    @Test
    fun atTwiceTheFontSizeTheWordGrowsAndMovesUnderTheSegmentsWithoutRoom() = runComposeUiTest {
        var scale by mutableFloatStateOf(1f)
        setContent {
            Themed(fontScale = scale) { Box(Modifier.width(140.dp)) { AppConfidenceBar(AppConfidence.Medium) } }
        }
        val before = bounds(CONFIDENCE_WORD_TAG)
        assertTrue(before.left >= bounds(segment(2)).right, "Beside, with room")

        scale = 2f
        waitForIdle()

        val after = bounds(CONFIDENCE_WORD_TAG)
        assertTrue(after.height > before.height, "The word grows")
        assertTrue(after.top >= bounds(segment(2)).bottom, "Under the segments: $after")
        assertTrue(after.right <= 140.dp, "Not cut")
    }

    private fun ComposeUiTest.assertSegments(expected: List<Color>, what: String) {
        for ((number, colour) in expected.withIndex()) {
            val pixels = onNodeWithTag(segment(number), useUnmergedTree = true).captureToImage().toPixelMap()
            val actual = pixels[pixels.width / 2, pixels.height / 2]
            assertTrue(actual.isNear(colour, FILL_TOLERANCE), "$what, segment $number: $actual")
        }
    }

    private fun segment(number: Int) = "$CONFIDENCE_SEGMENT_TAG$number"

    private fun ComposeUiTest.bounds(tag: String): DpRect =
        onNodeWithTag(tag, useUnmergedTree = true).getUnclippedBoundsInRoot()
}
