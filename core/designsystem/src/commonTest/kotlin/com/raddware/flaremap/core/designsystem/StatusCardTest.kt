package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val CARD = "card"
private const val TITLE = "Couldn't save the copy"
private const val LINE = "The place you chose can't be written to. Choose another place."
private const val TRY_AGAIN = "Try again"
private const val DISMISS = "Dismiss"
private val NARROW = 280.dp
private val FramePadding = 8.dp
private const val REFERENCE = "reference"
private const val MISMATCH_SHARE = 10
private const val ALIGNMENT_TOLERANCE = 0.5f
private val Failure = AppStatus(AppStatusKind.Failure, TITLE, LINE)

private class Look(val container: Color, val content: Color, val icon: AppIconSource)

/** The pixels painted in [colour]. */
private fun PixelMap.ink(colour: Color): Set<Pair<Int, Int>> =
    (0 until width).flatMap { x -> (0 until height).map { y -> x to y } }
        .filter { (x, y) -> this[x, y].isNear(colour, EDGE_TOLERANCE) }
        .toSet()

/** A11Y-01, A11Y-03, A11Y-04, A11Y-05 and UI-15 for the status card (start-error draft, sections 6, 7 and 9). */
class StatusCardTest {
    /**
     * Each kind draws its container, and its icon in its on-colour: the card's icon is compared with the expected
     * icon drawn beside it in that colour, so a wrong icon or a wrong on-colour fails.
     */
    @Test
    fun eachKindHasItsContainerAndItsIconInItsOnColour() = runComposeUiTest {
        var kind by mutableStateOf(AppStatusKind.Success)
        val expected = mapOf(
            AppStatusKind.Success to Look(LightColors.primaryContainer, LightColors.onPrimaryContainer, AppIcons.Check),
            AppStatusKind.Failure to Look(LightColors.errorContainer, LightColors.onErrorContainer, AppIcons.Warning),
            AppStatusKind.Info to Look(LightColors.surfaceContainerHigh, LightColors.onSurface, AppIcons.Info),
        )
        setContent {
            Themed {
                Column {
                    AppStatusCard(AppStatus(kind, TITLE, LINE), Modifier.testTag(CARD))
                    val look = expected.getValue(kind)
                    Box(Modifier.background(look.container)) {
                        AppIcon(look.icon, contentDescription = null, Modifier.testTag(REFERENCE), tint = look.content)
                    }
                }
            }
        }

        for ((each, look) in expected) {
            kind = each
            waitForIdle()
            val pixels = onNodeWithTag(CARD).captureToImage().toPixelMap()
            val inside = pixels[(4 * density.density).toInt(), pixels.height / 2]
            assertTrue(inside.isNear(look.container, FILL_TOLERANCE), "$each: its container")
            val drawn = onNodeWithTag(STATUS_ICON_TAG, useUnmergedTree = true)
                .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.ContentDescription))
                .captureToImage().toPixelMap().ink(look.content)
            val reference = onNodeWithTag(REFERENCE).captureToImage().toPixelMap().ink(look.content)
            assertTrue(reference.isNotEmpty(), "$each: the reference icon is drawn")
            val apart = (drawn - reference).size + (reference - drawn).size
            assertTrue(apart * MISMATCH_SHARE < reference.size, "$each: its icon in its on-colour, $apart pixels apart")
        }
    }

    @Test
    fun theCardIsAPoliteLiveRegionReadAsItsTitleAndLine() = runComposeUiTest {
        setContent { Themed { AppStatusCard(Failure, Modifier.testTag(CARD)) } }

        onNodeWithTag(CARD)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
            .assert(hasText(TITLE))
            .assert(hasText(LINE))
    }

    @Test
    fun withNeitherActionNorDismissThereIsNothingToTap() = runComposeUiTest {
        setContent { Themed { AppStatusCard(Failure, Modifier.testTag(CARD)) } }

        onAllNodes(hasClickAction()).assertCountEquals(0)
    }

    @Test
    fun theActionAndDismissAreButtonsOfAtLeastTheTouchTargetThatClick() = runComposeUiTest {
        var tries = 0
        var dismissals = 0
        setContent {
            Themed {
                AppStatusCard(
                    Failure,
                    Modifier.testTag(CARD),
                    action = AppStatusAction(TRY_AGAIN, onClick = { tries++ }),
                    dismiss = AppBannerDismiss(DISMISS, onClick = { dismissals++ }),
                )
            }
        }

        onNodeWithTag(STATUS_ACTION_TAG)
            .assertHeightIsAtLeast(48.dp)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .assert(hasText(TRY_AGAIN))
            .performClick()
        onNode(hasContentDescription(DISMISS)).assertHeightIsAtLeast(48.dp).performClick()
        assertEquals(1, tries, "the action")
        assertEquals(1, dismissals, "Dismiss")
    }

    /** The action's label, not its touch target, starts where the text starts, in both directions (S1093). */
    @Test
    fun theActionIsUnderTheLineWithItsLabelLinedUpWithTheTextAndUnderlined() = runComposeUiTest {
        var direction by mutableStateOf(LayoutDirection.Ltr)
        setContent {
            Themed(language = direction.language) {
                AppStatusCard(Failure, Modifier.testTag(CARD), action = AppStatusAction(TRY_AGAIN, onClick = {}))
            }
        }

        for (way in LayoutDirection.entries) {
            direction = way
            waitForIdle()
            val card = onNodeWithTag(CARD).getBoundsInRoot()
            val line = onNodeWithText(LINE, useUnmergedTree = true).getBoundsInRoot()
            val action = onNodeWithTag(STATUS_ACTION_TAG).getBoundsInRoot()
            val label = onNodeWithText(TRY_AGAIN, useUnmergedTree = true).getBoundsInRoot()
            assertTrue(action.top >= line.bottom, "$way: under the line")
            val apart = fromStart(card, label, way) - fromStart(card, line, way)
            assertTrue(abs(apart.value) < ALIGNMENT_TOLERANCE, "$way: the label lined up with the text, $apart apart")
        }
        val layouts = mutableListOf<TextLayoutResult>()
        onNodeWithText(TRY_AGAIN, useUnmergedTree = true)
            .fetchSemanticsNode().config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(layouts)
        assertEquals(TextDecoration.Underline, layouts.single().layoutInput.style.textDecoration)
    }

    /** Dismiss's touch target (48dp, 40dp at Compact; its circle is centred in it) is placed, not the circle. */
    @Test
    fun dismissTargetSitsHalfThePaddingInFromTheTopAndEnd() = runComposeUiTest {
        var appDensity by mutableStateOf(AppDensity.Default)
        var direction by mutableStateOf(LayoutDirection.Ltr)
        setContent {
            Themed(language = direction.language, appDensity = appDensity) {
                AppStatusCard(Failure, Modifier.testTag(CARD), dismiss = AppBannerDismiss(DISMISS, onClick = {}))
            }
        }

        val sizes = listOf(AppDensity.Default to (8.dp to 48.dp), AppDensity.Compact to (6.dp to 40.dp))
        for ((profile, distances) in sizes) {
            val (inset, target) = distances
            for (way in LayoutDirection.entries) {
                appDensity = profile
                direction = way
                waitForIdle()
                val card = onNodeWithTag(CARD).getBoundsInRoot()
                val dismiss = onNodeWithContentDescription(DISMISS).getBoundsInRoot()
                val title = onNodeWithText(TITLE, useUnmergedTree = true).getBoundsInRoot()
                val centreDown = dismiss.top - card.top + dismiss.height / 2
                val centreIn = fromEnd(card, dismiss, way) + dismiss.width / 2
                assertEquals(inset + target / 2, centreDown, "$profile $way: its target half the padding down")
                assertEquals(inset + target / 2, centreIn, "$profile $way: its target half the padding in from the end")
                assertTrue(fromEnd(card, title, way) > fromEnd(card, dismiss, way), "$profile $way: text before it")
            }
        }
    }

    /** Keyboard focus on Dismiss draws its whole ring: the card's corner does not cut it (S1094). */
    @Test
    fun dismissFocusRingIsNotCutByTheCard() = runComposeUiTest {
        setContent {
            Themed {
                Box(Modifier.testTag(FRAME_TAG).background(AppTheme.colors.surface).padding(FramePadding)) {
                    AppStatusCard(Failure, Modifier.testTag(CARD), dismiss = AppBannerDismiss(DISMISS, onClick = {}))
                }
            }
        }

        onNodeWithContentDescription(DISMISS).requestFocus()
        waitForIdle()
        val frame = onNodeWithTag(FRAME_TAG).getBoundsInRoot()
        val dismiss = onNodeWithContentDescription(DISMISS).getBoundsInRoot()
        val pixels = onNodeWithTag(FRAME_TAG).captureToImage().toPixelMap()
        val scale = pixels.width / frame.width.value
        val x = ((dismiss.left - frame.left + dismiss.width / 2).value * scale).roundToInt()
        val y = ((dismiss.top - frame.top - FocusRingOffset - FocusRingWidth / 2).value * scale).roundToInt()
        assertTrue(pixels[x, y].isNear(LightColors.onSurface, EDGE_TOLERANCE), "the ring above Dismiss")
    }

    @Test
    fun theCardGrowsWithItsText() = runComposeUiTest {
        var scale by mutableFloatStateOf(1f)
        setContent {
            Themed(fontScale = scale) {
                Box(Modifier.width(NARROW)) {
                    AppStatusCard(
                        AppStatus(AppStatusKind.Failure, LONG_LABEL, LINE),
                        Modifier.testTag(CARD),
                        action = AppStatusAction(TRY_AGAIN, onClick = {}),
                        dismiss = AppBannerDismiss(DISMISS, onClick = {}),
                    )
                }
            }
        }
        val normal = onNodeWithTag(CARD).getBoundsInRoot().height

        scale = 2f
        waitForIdle()

        assertTrue(onNodeWithTag(CARD).getBoundsInRoot().height > normal, "taller at 200%")
    }
}
