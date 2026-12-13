package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val CARD = "card"
private const val NAME = "eczema"
private const val LINE = "Today"
private const val VALUE = "7–8"
private const val SPOKEN = "7 to 8"
private val CardWidth = 320.dp

/** A11Y-01, A11Y-03, A11Y-04, UI-05 and UI-15 for the illness card (04-b8; owner, 2026-12-12). */
class IllnessCardTest {
    @Test
    fun theCardIsOneButtonReadAsTheNameTheLineAndTheSpokenValueThatClicks() = runComposeUiTest {
        var clicks = 0
        setContent { OnSurface { Card(onClick = { clicks++ }) } }

        onNodeWithTag(CARD)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .assert(readAs(NAME, LINE, SPOKEN))
            .performClick()
        assertEquals(1, clicks)
        onNodeWithText(VALUE, useUnmergedTree = true).assertDoesNotExist()
        onNodeWithTag(ILLNESS_CARD_VALUE_TAG, useUnmergedTree = true).assertExists()
    }

    @Test
    fun withoutASpokenFormTheValueIsReadAsShown() = runComposeUiTest {
        setContent {
            OnSurface {
                AppIllnessCard(identity(), AppIllnessCardText(LINE, value = "7"), onClick = {}, modifier = Tagged)
            }
        }

        onNodeWithTag(CARD).assert(readAs(NAME, LINE, "7"))
    }

    @Test
    fun aSelectedCardIsReadAsSelectedAndAnUnselectedOneHasNoSelectedState() = runComposeUiTest {
        setContent {
            OnSurface {
                Column {
                    Card(modifier = Modifier.testTag("on"), selected = true)
                    Card(modifier = Modifier.testTag("off"))
                }
            }
        }

        onNodeWithTag("on").assert(SemanticsMatcher.expectValue(SemanticsProperties.Selected, true))
        onNodeWithTag("off").assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Selected))
    }

    @Test
    fun aSelectedCardIsPrimaryContainerAndAnUnselectedOneSurfaceContainer() = runComposeUiTest {
        var selectedFill = LightColors.primaryContainer
        var plainFill = selectedFill
        setContent {
            OnSurface {
                selectedFill = AppTheme.colors.primaryContainer
                plainFill = AppTheme.colors.surfaceContainer
                Column {
                    Card(modifier = Modifier.testTag("on").width(CardWidth), selected = true)
                    Card(modifier = Modifier.testTag("off").width(CardWidth))
                }
            }
        }

        // A point inside the card's rounded edge, clear of the mark and the text.
        val on = onNodeWithTag("on").captureToImage().toPixelMap()
        val off = onNodeWithTag("off").captureToImage().toPixelMap()
        assertTrue(on[on.width / 2, 2].isNear(selectedFill, FILL_TOLERANCE), "selected fill ${on[on.width / 2, 2]}")
        assertTrue(off[off.width / 2, 2].isNear(plainFill, FILL_TOLERANCE), "plain fill ${off[off.width / 2, 2]}")
    }

    @Test
    fun theCardIsAtLeast72dpAndTheMarkIs40dp() = runComposeUiTest {
        setContent { OnSurface { Card() } }

        assertEquals(72.dp, onNodeWithTag(CARD).getBoundsInRoot().height)
        val mark = onNodeWithTag(ILLNESS_CARD_MARK_TAG, useUnmergedTree = true).getBoundsInRoot()
        assertEquals(40.dp, mark.width)
        assertEquals(40.dp, mark.height)
    }

    @Test
    fun atCompactDensityTheCardIsAtLeast56dpAndTheMarkIs28dp() = runComposeUiTest {
        setContent {
            Themed(appDensity = AppDensity.Compact) {
                Box(Modifier.background(AppTheme.colors.surface)) { Card() }
            }
        }

        assertEquals(56.dp, onNodeWithTag(CARD).getBoundsInRoot().height)
        assertEquals(28.dp, onNodeWithTag(ILLNESS_CARD_MARK_TAG, useUnmergedTree = true).getBoundsInRoot().width)
    }

    @Test
    fun theCardGrowsWithItsTextAtTwiceTheFontSize() {
        fun heightAt(fontScale: Float): Dp {
            var height = 0.dp
            runComposeUiTest {
                setContent {
                    Themed(fontScale = fontScale) {
                        AppIllnessCard(
                            AppIdentity(NAME, AppTheme.accents.olive, AppIdentityShape.Square),
                            AppIllnessCardText(LONG_LABEL, VALUE),
                            onClick = {},
                            modifier = Tagged,
                        )
                    }
                }
                height = onNodeWithTag(CARD).getBoundsInRoot().height
            }
            return height
        }

        val normal = heightAt(1f)
        val large = heightAt(2f)
        assertTrue(large > normal, "$large at 200% is not taller than $normal at 100%")
    }

    @Test
    fun theMarkLeadsAndTheValueThenForwardEndTheCardInBothDirections() {
        for (direction in LayoutDirection.entries) {
            runComposeUiTest {
                setContent { OnSurface(direction) { Card() } }
                val card = onNodeWithTag(CARD).getBoundsInRoot()
                val mark = onNodeWithTag(ILLNESS_CARD_MARK_TAG, useUnmergedTree = true).getBoundsInRoot()
                val value = onNodeWithTag(ILLNESS_CARD_VALUE_TAG, useUnmergedTree = true).getBoundsInRoot()
                val forward = onNodeWithTag(ILLNESS_CARD_FORWARD_TAG, useUnmergedTree = true).getBoundsInRoot()

                assertEquals(16.dp, fromStart(card, mark, direction), "$direction: the mark from the start")
                assertEquals(16.dp, fromEnd(card, forward, direction), "$direction: forward from the end")
                assertTrue(fromStart(card, value, direction) < fromStart(card, forward, direction), "$direction")
                assertTrue(fromStart(card, mark, direction) < fromStart(card, value, direction), "$direction")
            }
        }
    }
}

private val Tagged = Modifier.testTag(CARD).width(CardWidth)

@Composable
@ReadOnlyComposable
private fun identity() = AppIdentity(NAME, AppTheme.accents.terracotta, AppIdentityShape.Arch)

@Composable
private fun Card(modifier: Modifier = Tagged, selected: Boolean = false, onClick: () -> Unit = {}) {
    AppIllnessCard(identity(), AppIllnessCardText(LINE, VALUE, SPOKEN), onClick, modifier, selected)
}

/** [content] in the light theme on its `surface`, in [direction]. */
@Composable
private fun OnSurface(direction: LayoutDirection = LayoutDirection.Ltr, content: @Composable () -> Unit) {
    Themed(language = direction.language) { Box(Modifier.background(AppTheme.colors.surface)) { content() } }
}

/** The merged text a screen reader reads, in order. */
private fun readAs(vararg texts: String) =
    SemanticsMatcher.expectValue(SemanticsProperties.Text, texts.map { AnnotatedString(it) })
