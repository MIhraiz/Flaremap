package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val MESSAGE = "Entry deleted"
private const val DISMISS = "Dismiss"
private const val UNDO = "Undo"
private const val PROBLEM = "Problem"
private const val WIDTH_CARD = 328

/**
 * The toast card (toast design 17-b1, 17-b2, 17-b4, 17-b5, 17-b9, 17-b12; proof slice 21-n7 and 21-n8; the owner's
 * choice of Material's outlined card, 2026-12-06): A11Y-01, A11Y-03, A11Y-05, UI-05, UI-09, UI-15, UI-17.
 */
class ToastTest {
    private val colors = AppThemeSpec.light.colors

    @Test
    fun everyKindIsAPoliteLiveRegionThatTakesNoFocus() = runComposeUiTest {
        for (kind in AppToastKind.entries) {
            setContent { Themed { Toast(ToastSpec(kind, action = toastActionStub())) } }

            onNodeWithTag(TOAST_CARD_TAG)
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
            assertTrue(onAllNodes(isFocused()).fetchSemanticsNodes().isEmpty(), "$kind takes no focus")
            onNodeWithText(MESSAGE).assertExists()
        }
    }

    @Test
    fun theSpokenKindIsReadWithTheMessageAndTheControlsStayApart() = runComposeUiTest {
        setContent { Themed { Toast(ToastSpec(AppToastKind.Error, action = toastActionStub(), spokenKind = PROBLEM)) } }

        val node = onNodeWithTag(TOAST_CARD_TAG).fetchSemanticsNode().config
        val text = node.getOrElse(SemanticsProperties.Text) { emptyList() }.map { it.text }
        val described = node.getOrElse(SemanticsProperties.ContentDescription) { emptyList() }
        assertEquals(listOf(MESSAGE), text, "The merged text is the message")
        assertEquals(listOf(PROBLEM), described, "The icon says what kind it is, so Problem is read first")
        for (control in listOf(onNodeWithTag(TOAST_ACTION_TAG), onNodeWithContentDescription(DISMISS))) {
            control.assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
        }
    }

    @Test
    fun aKindWithoutASpokenKindHasADecorativeIcon() = runComposeUiTest {
        setContent { Themed { Toast(ToastSpec(AppToastKind.Confirmation)) } }

        val node = onNodeWithTag(TOAST_CARD_TAG).fetchSemanticsNode().config
        assertTrue(SemanticsProperties.ContentDescription !in node, "Nothing extra is read")
    }

    @Test
    fun eachKindHasItsContainerAndItsTwoDpBorder() = runComposeUiTest {
        val expected = mapOf(
            AppToastKind.Confirmation to (colors.primaryContainer to colors.primary),
            AppToastKind.Warning to (colors.secondaryContainer to colors.secondary),
            AppToastKind.Error to (colors.errorContainer to colors.error),
            AppToastKind.Info to (colors.surfaceContainerHighest to colors.outline),
            AppToastKind.Offline to (colors.surfaceContainerHighest to colors.outline),
            AppToastKind.Undo to (colors.surfaceContainerHighest to colors.outline),
        )
        for ((kind, look) in expected) {
            val (container, border) = look
            setContent { Themed { Toast(ToastSpec(kind), modifier = Modifier.width(WIDTH_CARD.dp)) } }
            val pixels = onNodeWithTag(TOAST_CARD_TAG).captureToImage().toPixelMap()
            val scale = pixels.width / WIDTH_CARD.toFloat()
            val middle = pixels.height / 2
            fun at(xDp: Float): Color = pixels[(xDp * scale).toInt(), middle]

            assertTrue(at(1f).isNear(border, EDGE_TOLERANCE), "$kind: the border, 1dp in, is $border, was ${at(1f)}")
            assertTrue(at(3f).isNear(container, FILL_TOLERANCE), "$kind: 3dp in is the container, was ${at(3f)}")
            assertTrue(at(8f).isNear(container, FILL_TOLERANCE), "$kind: the container fills the padding")
        }
    }

    @Test
    fun theCornersAreMedium() = runComposeUiTest {
        setContent { Themed { Toast(ToastSpec(AppToastKind.Error), modifier = Modifier.width(WIDTH_CARD.dp)) } }
        val pixels = onNodeWithTag(TOAST_CARD_TAG).captureToImage().toPixelMap()
        val scale = pixels.width / WIDTH_CARD.toFloat()

        // A 12dp corner leaves the outside corner pixel empty and a 4dp corner would not.
        assertFalse(pixels[1, 1].isNear(colors.error, EDGE_TOLERANCE), "The corner is rounded")
        assertTrue(pixels[(12 * scale).toInt(), 1].isNear(colors.error, EDGE_TOLERANCE), "The top edge is the border")
    }

    @Test
    fun theKindIconIsTheKindsOwnAndAnUndoOfferHasItsActionsIconOrNone() = runComposeUiTest {
        val withIcon = mapOf(
            AppToastKind.Confirmation to true,
            AppToastKind.Info to true,
            AppToastKind.Warning to true,
            AppToastKind.Error to true,
            AppToastKind.Offline to true,
        )
        for ((kind, expected) in withIcon) {
            setContent { Themed { Toast(ToastSpec(kind)) } }
            assertEquals(expected, iconCount() > 0, "$kind")
        }
        setContent { Themed { Toast(ToastSpec(AppToastKind.Undo)) } }
        assertTrue(iconCount() == 0, "Undo without an icon has none")
        setContent { Themed { Toast(ToastSpec(AppToastKind.Undo, undoIcon = AppIcons.Delete)) } }
        assertEquals(1, iconCount())
    }

    @Test
    fun atDefaultDensityTheCloseButtonShowsOnlyWithAnActionOrOnAToastThatStays() = runComposeUiTest {
        val cases = listOf(
            Triple(null, false, false),
            Triple(toastActionStub(), false, true),
            Triple(null, true, true),
            Triple(toastActionStub(), true, true),
        )
        for ((action, stays, closeShown) in cases) {
            setContent { Themed { Toast(ToastSpec(AppToastKind.Info, action = action, stays = stays)) } }
            val shown = onAllNodesWithContentDescription(DISMISS).fetchSemanticsNodes().isNotEmpty()
            assertEquals(closeShown, shown, "action=${action != null} stays=$stays")
        }
    }

    @Test
    fun atCompactDensityEveryToastHasTheCloseButton() = runComposeUiTest {
        setContent { Themed(appDensity = AppDensity.Compact) { Toast(ToastSpec(AppToastKind.Confirmation)) } }

        onNodeWithContentDescription(DISMISS).assertExists()
    }

    @Test
    fun theCloseButtonAndTheActionCallTheirOwnCallbackOnce() = runComposeUiTest {
        var closed = 0
        var acted = 0
        setContent {
            Themed {
                Toast(ToastSpec(AppToastKind.Undo, action = AppToastAction(UNDO) { acted++ }), onClose = { closed++ })
            }
        }

        onNodeWithContentDescription(DISMISS).performClick()
        assertEquals(1 to 0, closed to acted)
        onNodeWithTag(TOAST_ACTION_TAG).performClick()
        assertEquals(1 to 1, closed to acted)
        onNodeWithTag(TOAST_ACTION_TAG).assert(hasText(UNDO))
    }

    @Test
    fun atDefaultDensityTheCardIsAtLeast56dpHighAndGrowsWithItsText() = runComposeUiTest {
        setContent {
            Themed {
                Toast(ToastSpec(AppToastKind.Confirmation, message = MESSAGE), modifier = Modifier.width(WIDTH_CARD.dp))
            }
        }
        assertEquals(56.dp, onNodeWithTag(TOAST_CARD_TAG).getBoundsInRoot().height, "plain")

        setContent {
            Themed {
                Toast(ToastSpec(AppToastKind.Error, action = toastActionStub()), Modifier.width(WIDTH_CARD.dp))
            }
        }
        assertEquals(56.dp, onNodeWithTag(TOAST_CARD_TAG).getBoundsInRoot().height, "action and close")

        setContent {
            Themed(fontScale = 2f) {
                Toast(ToastSpec(AppToastKind.Error, message = LONG_LABEL), modifier = Modifier.width(WIDTH_CARD.dp))
            }
        }
        val card = onNodeWithTag(TOAST_CARD_TAG).getBoundsInRoot()
        assertTrue(card.height > 56.dp, "A long message at 200% makes it taller")
        assertTrue(textBounds(LONG_LABEL).bottom <= card.bottom, "The text stays inside")
    }

    @Test
    fun atCompactDensityTheCardIsAtLeast44dpHighWithA20dpIconAndA36dpCloseCircle() = runComposeUiTest {
        setContent {
            Themed(appDensity = AppDensity.Compact) {
                Toast(ToastSpec(AppToastKind.Info), modifier = Modifier.width(WIDTH_CARD.dp))
            }
        }
        val card = onNodeWithTag(TOAST_CARD_TAG).getBoundsInRoot()
        assertEquals(44.dp, card.height, "Compact minimum height")
        assertEquals(20.dp, onNodeWithTag(TOAST_ICON_TAG, useUnmergedTree = true).getBoundsInRoot().width, "The icon")
        assertEquals(36.dp, onNodeWithContentDescription(DISMISS).getBoundsInRoot().height, "Close circle")
        assertEquals(12.dp, onNodeWithTag(TOAST_ICON_TAG, useUnmergedTree = true).getBoundsInRoot().left - card.left)
    }

    @Test
    fun theUndoActionIs40dpHighAtDefaultDensityAndOtherActionsAre48() = runComposeUiTest {
        setContent { Themed { Toast(ToastSpec(AppToastKind.Undo, action = AppToastAction(UNDO) {})) } }
        assertEquals(40.dp, actionTargetHeight(), "Undo (owner exception, CR2)")

        setContent { Themed { Toast(ToastSpec(AppToastKind.Error, action = AppToastAction("Retry") {})) } }
        assertEquals(48.dp, actionTargetHeight(), "Retry")

        setContent {
            Themed(appDensity = AppDensity.Compact) {
                Toast(ToastSpec(AppToastKind.Undo, action = AppToastAction(UNDO) {}))
            }
        }
        assertEquals(40.dp, actionTargetHeight(), "Compact target")
    }

    @Test
    fun anActionWithAnIconShowsItBeforeItsLabelAt18dpAndAt16dpOnCompact() = runComposeUiTest {
        val retry = AppToastAction("Retry", AppIcons.Retry) {}
        setContent { Themed { Toast(ToastSpec(AppToastKind.Error, action = retry)) } }
        val icon = onNodeWithTag(TOAST_ACTION_ICON_TAG, useUnmergedTree = true).getBoundsInRoot()
        assertEquals(18.dp, icon.width, "Default")
        assertTrue(icon.right <= textBounds("Retry").left, "The icon comes before the label")

        setContent {
            Themed(appDensity = AppDensity.Compact) { Toast(ToastSpec(AppToastKind.Error, action = retry)) }
        }
        assertEquals(16.dp, onNodeWithTag(TOAST_ACTION_ICON_TAG, useUnmergedTree = true).getBoundsInRoot().width)
    }

    @Test
    fun anActionWithoutAnIconHasNone() = runComposeUiTest {
        setContent { Themed { Toast(ToastSpec(AppToastKind.Error, action = toastActionStub())) } }

        assertTrue(onAllNodesWithTag(TOAST_ACTION_ICON_TAG, useUnmergedTree = true).fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun theRowRunsIconMessageActionCloseWithTheSpecifiedPaddingInBothDirections() {
        for (direction in LayoutDirection.entries) {
            runComposeUiTest {
                setContent {
                    Themed(language = direction.language) {
                        Toast(ToastSpec(AppToastKind.Error, action = toastActionStub()), Modifier.width(WIDTH_CARD.dp))
                    }
                }
                val card = onNodeWithTag(TOAST_CARD_TAG).getBoundsInRoot()
                val icon = onNodeWithTag(TOAST_ICON_TAG, useUnmergedTree = true).getBoundsInRoot()
                val message = textBounds(MESSAGE)
                val action = onNodeWithTag(TOAST_ACTION_TARGET_TAG, useUnmergedTree = true).getBoundsInRoot()
                val close = onNodeWithContentDescription(DISMISS).getBoundsInRoot()

                assertEquals(16.dp, fromStart(card, icon, direction), "$direction: icon, 16dp from the start edge")
                assertEquals(12.dp, gap(icon, message, direction), "$direction: 12dp from icon to message")
                assertTrue(gap(message, action, direction) >= 0.dp, "$direction: action after the message")
                assertEquals(0.dp, gap(action, close, direction), "$direction: close right after the action")
                assertEquals(4.dp, fromEnd(card, close, direction), "$direction: close, 4dp from the end edge")
            }
        }
    }

    @Test
    fun withoutAControlTheMessageEndsSixteenDpFromTheEnd() = runComposeUiTest {
        setContent {
            Themed {
                Toast(ToastSpec(AppToastKind.Confirmation, message = LONG_LABEL), Modifier.width(WIDTH_CARD.dp))
            }
        }
        val card = onNodeWithTag(TOAST_CARD_TAG).getBoundsInRoot()

        assertTrue(fromEnd(card, textBounds(LONG_LABEL), LayoutDirection.Ltr) >= 16.dp)
    }

    @Test
    fun theTimerPausesWhileHoveredPressedOrFocusedAndResumesAfter() = runComposeUiTest {
        val events = mutableListOf<Pair<AppToastPause, Boolean>>()
        setContent {
            Themed {
                Toast(
                    ToastSpec(AppToastKind.Info, action = toastActionStub()),
                    onPause = { pause, active -> events += pause to active },
                )
            }
        }

        onNodeWithTag(TOAST_CARD_TAG).performMouseInput { moveTo(center) }
        waitForIdle()
        assertTrue(AppToastPause.Hover to true in events, "Hover pauses: $events")
        onNodeWithTag(TOAST_CARD_TAG).performMouseInput { moveTo(topLeft - Offset(50f, 50f)) }
        waitForIdle()
        assertTrue(AppToastPause.Hover to false in events, "Leaving resumes: $events")

        onNodeWithTag(TOAST_CARD_TAG).performTouchInput { down(center) }
        waitForIdle()
        assertTrue(AppToastPause.Press to true in events, "Press pauses: $events")
        onNodeWithTag(TOAST_CARD_TAG).performTouchInput { up() }
        waitForIdle()
        assertTrue(AppToastPause.Press to false in events, "Release resumes: $events")

        onNodeWithTag(TOAST_ACTION_TAG).requestFocus().assertIsFocused()
        assertTrue(AppToastPause.Focus to true in events, "Focus pauses: $events")
        onNodeWithTag(TOAST_ACTION_TAG).performClick()
    }

    /** S658: Escape does not close a toast; both the press and the release go on to what is around it. */
    @Test
    fun escapeOnAFocusedToastIsLeftToWhatIsAroundIt() = runComposeUiTest {
        var closed = 0
        val around = mutableListOf<KeyEventType>()
        setContent {
            Themed {
                Box(
                    Modifier.onKeyEvent { event ->
                        if (event.key == Key.Escape) around += event.type
                        false
                    },
                ) {
                    Toast(ToastSpec(AppToastKind.Error, action = toastActionStub()), onClose = { closed++ })
                }
            }
        }

        onNodeWithTag(TOAST_ACTION_TAG).requestFocus()
        onNodeWithTag(TOAST_ACTION_TAG).performKeyInput { pressKey(Key.Escape) }

        assertEquals(0, closed, "Escape does not close the toast")
        assertEquals(listOf(KeyEventType.KeyDown, KeyEventType.KeyUp), around, "Its press and release go on unused")
    }

    @Test
    fun aPlainToastIsSwipedAwayAndOneWithAnActionOrThatStaysIsNot() = runComposeUiTest {
        val cases = listOf(
            Triple(null, false, 1),
            Triple(toastActionStub(), false, 0),
            Triple(null, true, 0),
        )
        for ((action, stays, closedTimes) in cases) {
            var closed = 0
            setContent {
                Themed {
                    Box(Modifier.width(WIDTH_CARD.dp)) {
                        Toast(ToastSpec(AppToastKind.Info, action = action, stays = stays), onClose = { closed++ })
                    }
                }
            }
            onNodeWithTag(TOAST_CARD_TAG).performTouchInput { swipeRight() }
            waitForIdle()
            assertEquals(closedTimes, closed, "action=${action != null} stays=$stays")
        }
    }

    @Test
    fun aTapOnTheCardStaysOnTheCard() = runComposeUiTest {
        var behind = 0
        setContent {
            Themed {
                Box {
                    Box(Modifier.matchParentSize().clickable { behind++ })
                    Toast(ToastSpec(AppToastKind.Confirmation), modifier = Modifier.width(WIDTH_CARD.dp))
                }
            }
        }

        onNodeWithTag(TOAST_CARD_TAG).performTouchInput { click(center) }

        assertEquals(0, behind)
    }

    private fun ComposeUiTest.textBounds(text: String): DpRect =
        onNodeWithText(text, useUnmergedTree = true).getBoundsInRoot()

    private fun ComposeUiTest.iconCount(): Int =
        onAllNodesWithTag(TOAST_ICON_TAG, useUnmergedTree = true).fetchSemanticsNodes().size

    private fun ComposeUiTest.actionTargetHeight() =
        onNodeWithTag(TOAST_ACTION_TARGET_TAG, useUnmergedTree = true).getBoundsInRoot().height
}

private fun toastActionStub(): AppToastAction = AppToastAction(UNDO) {}

/** The distance from the end of [first] to the start of [second] in [direction]. */
private fun gap(first: DpRect, second: DpRect, direction: LayoutDirection) = when (direction) {
    LayoutDirection.Ltr -> second.left - first.right
    LayoutDirection.Rtl -> first.left - second.right
}

/** What a test toast says. */
private class ToastSpec(
    val kind: AppToastKind,
    val message: String = MESSAGE,
    val action: AppToastAction? = null,
    val stays: Boolean = false,
    val spokenKind: String? = null,
    val undoIcon: AppIconSource? = null,
)

/** A toast with the spec's content and a Dismiss button. */
@Composable
private fun Toast(
    spec: ToastSpec,
    modifier: Modifier = Modifier,
    onClose: () -> Unit = {},
    onPause: (AppToastPause, Boolean) -> Unit = { _, _ -> },
) {
    AppToast(
        content = AppToastContent(spec.kind, spec.message, spec.action, spec.stays, spec.undoIcon, spec.spokenKind),
        close = AppToastClose(DISMISS, onClose),
        modifier = modifier,
        onPause = onPause,
    )
}
