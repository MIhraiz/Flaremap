package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val PANE = "pane"
private const val TEXT = "Sample text"
private val WidePane = 1000.dp
private val NarrowPane = 300.dp

/** UI-05, UI-15, A11Y-05 and `DESIGN_SYSTEM.md` sections 6, 10 and 11 for the card (proof slice design, c5, n3). */
class CardTest {
    @Test
    fun inAWidePaneTheCardIs720dpAtTheStartInBothDirections() {
        for (direction in LayoutDirection.entries) {
            runComposeUiTest {
                setContent { InPane(WidePane, direction) }
                val pane = onNodeWithTag(PANE).getBoundsInRoot()
                val card = onNodeWithTag(CARD_SURFACE_TAG, useUnmergedTree = true).getBoundsInRoot()

                assertEquals(720.dp, card.width, "$direction: the card's width")
                val fromStart = if (direction == LayoutDirection.Ltr) card.left - pane.left else pane.right - card.right
                assertEquals(0.dp, fromStart, "$direction: the card is at the pane's start")
            }
        }
    }

    @Test
    fun inANarrowPaneTheCardFillsIt() = runComposeUiTest {
        setContent { InPane(NarrowPane) }

        assertEquals(NarrowPane, onNodeWithTag(CARD_SURFACE_TAG, useUnmergedTree = true).getBoundsInRoot().width)
    }

    @Test
    fun theContentIsInsetByTheCardPadding() {
        for (direction in LayoutDirection.entries) {
            runComposeUiTest {
                setContent { InPane(NarrowPane, direction) }
                val card = onNodeWithTag(CARD_SURFACE_TAG, useUnmergedTree = true).getBoundsInRoot()
                val text = onNodeWithText(TEXT).getBoundsInRoot()

                val fromStart = if (direction == LayoutDirection.Ltr) text.left - card.left else card.right - text.right
                assertEquals(16.dp, fromStart, "$direction: the content's start")
                assertEquals(16.dp, text.top - card.top, "$direction: the content's top")
                assertEquals(16.dp, card.bottom - text.bottom, "$direction: the content's bottom")
            }
        }
    }

    @Test
    fun theCardIsSurfaceContainerWithRoundedCorners() = runComposeUiTest {
        setContent { InPane(NarrowPane) }
        val pixels = onNodeWithTag(CARD_SURFACE_TAG, useUnmergedTree = true).captureToImage().toPixelMap()
        val colors = AppThemeSpec.light.colors
        val scale = pixels.width / NarrowPane.value

        val fill = colors.surfaceContainer
        assertTrue(pixels[pixels.width / 2, (scale * 2).roundToInt()].isNear(fill, FILL_TOLERANCE), "the fill")
        // Inside the 28dp corner's square but outside its arc: a third of the way along its diagonal.
        val corner = (scale * 4).roundToInt()
        assertFalse(pixels[corner, corner].isNear(fill, FILL_TOLERANCE), "the corner is rounded")
        val edge = (scale * 14).roundToInt()
        assertTrue(pixels[edge, edge].isNear(fill, FILL_TOLERANCE), "inside the corner's arc is filled")
        // Outside a 28dp arc, inside a 16dp one.
        val between = (scale * 7).roundToInt()
        assertFalse(pixels[between, between].isNear(fill, FILL_TOLERANCE), "the corner is 28dp, not smaller")
    }

    @Test
    fun theCardCastsNoShadow() = runComposeUiTest {
        var behind = Color.Unspecified
        setContent {
            Themed {
                behind = AppTheme.colors.surface
                Box(Modifier.testTag(PANE).width(NarrowPane).background(behind).padding(16.dp)) {
                    AppCard { AppText(TEXT) }
                }
            }
        }
        val pixels = onNodeWithTag(PANE).captureToImage().toPixelMap()
        val scale = pixels.width / NarrowPane.value

        val below = pixels[pixels.width / 2, pixels.height - (scale * 12).roundToInt()]
        assertTrue(below.isNear(behind, FILL_TOLERANCE), "no shadow under the card: $below")
    }

    @Test
    fun theCardHasNoSemanticsOfItsOwn() = runComposeUiTest {
        setContent { InPane(NarrowPane) }

        onNodeWithTag(CARD_SURFACE_TAG, useUnmergedTree = true)
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Role))
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.ContentDescription))
            .assert(SemanticsMatcher.keyNotDefined(SemanticsActions.OnClick))
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.IsTraversalGroup))
            // Material's surface marks itself a container, read as a group on desktop (owner, 2026-12-05, d35).
            .assert(SemanticsMatcher("is a container") { node -> node.config.any { it.key.name == "IsContainer" } })
        // The text stays its own node: in the merged tree the card holds none of it.
        onNodeWithTag(CARD_SURFACE_TAG).assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Text))
        onNodeWithText(TEXT).assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.TestTag))
    }

    @Test
    fun theContentIsOnSurface() = runComposeUiTest {
        var seen = Color.Unspecified
        setContent { Themed { AppCard { seen = LocalContentColor.current } } }
        waitForIdle()

        assertEquals(AppThemeSpec.light.colors.onSurface, seen)
    }

    @Test
    fun theCardGrowsWithItsTextAtTwiceTheFontSize() {
        fun heightAt(fontScale: Float): Dp {
            var height = 0.dp
            runComposeUiTest {
                setContent {
                    Themed(fontScale = fontScale) {
                        AppCard(Modifier.width(NarrowPane)) { AppText(LONG_LABEL) }
                    }
                }
                height = onNodeWithTag(CARD_SURFACE_TAG, useUnmergedTree = true).getBoundsInRoot().height
            }
            return height
        }

        val normal = heightAt(1f)
        val large = heightAt(2f)
        assertTrue(large > normal, "$large at 200% is not taller than $normal at 100%")
    }

    @Test
    fun aTapOnTheCardsContentStaysOnIt() = runComposeUiTest {
        var behind = 0
        setContent {
            Themed {
                Box {
                    Box(Modifier.matchParentSize().clickable { behind++ })
                    AppCard(Modifier.width(NarrowPane)) { AppText(TEXT) }
                }
            }
        }

        onNodeWithText(TEXT).performTouchInput { click(center) }
        // Material's card keeps the tap (owner, 2026-12-05, proof slice REVIEW.md d36).
        assertEquals(0, behind, "nothing behind the card is tapped")
    }
}

/** A card holding one line of text, in a pane [width] wide that centres its content, on the light `surface`. */
@Composable
private fun InPane(width: Dp, direction: LayoutDirection = LayoutDirection.Ltr) {
    Themed(language = direction.language) {
        Box(
            modifier = Modifier.testTag(PANE).width(width).background(AppTheme.colors.surface),
            contentAlignment = Alignment.Center,
        ) {
            AppCard { AppText(TEXT) }
        }
    }
}
