package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import kotlin.test.Test
import kotlin.test.assertEquals

private const val WINDOW = "window"
private const val UPPER = "upper"
private const val LOWER = "lower"

/** Where toasts sit (hand-off section 2.3, 17-b10 with proof slice d21, 21-n8): UI-15, A11Y-06. */
class ToastHostTest {
    private val spacing = DefaultSpacing

    @Test
    fun onACompactWindowTheBottomIs16dpWithNoBarAndAboveThePillWithOne() {
        assertEquals(16.dp, toastBottomOffset(AppWindowSize.Compact, null, 0.dp, 0.dp, spacing))
        assertEquals(40.dp, toastBottomOffset(AppWindowSize.Compact, null, 24.dp, 0.dp, spacing), "system bar added")
        assertEquals(84.dp, toastBottomOffset(AppWindowSize.Compact, 76.dp, 0.dp, 0.dp, spacing), "12 + 64 + 8")
        assertEquals(108.dp, toastBottomOffset(AppWindowSize.Compact, 76.dp, 24.dp, 0.dp, spacing))
    }

    @Test
    fun onAWiderWindowTheBottomIs24dpWhateverTheClearance() {
        for (size in listOf(AppWindowSize.Medium, AppWindowSize.Expanded, AppWindowSize.Large)) {
            assertEquals(24.dp, toastBottomOffset(size, null, 0.dp, 0.dp, spacing), "$size")
            assertEquals(24.dp, toastBottomOffset(size, 76.dp, 0.dp, 0.dp, spacing), "$size with a clearance")
        }
    }

    @Test
    fun anOpenKeyboardMovesTheToast8dpAboveIt() {
        assertEquals(308.dp, toastBottomOffset(AppWindowSize.Compact, 76.dp, 24.dp, 300.dp, spacing))
        assertEquals(308.dp, toastBottomOffset(AppWindowSize.Medium, null, 0.dp, 300.dp, spacing))
        assertEquals(40.dp, toastBottomOffset(AppWindowSize.Compact, null, 24.dp, 24.dp, spacing), "a closed keyboard")
    }

    @Test
    fun onACompactWindowTheToastFillsTheWidthLessSixteenOnEachSideAnd16dpFromTheBottom() = runComposeUiTest {
        setContent { Themed { Window(AppWindowSize.Compact) { Placeholder(UPPER) } } }

        val toast = boundsOf(UPPER)
        assertEquals(16.dp, toast.left)
        assertEquals(328.dp, toast.width)
        assertEquals(640.dp - 16.dp, toast.bottom)
    }

    @Test
    fun aPillClearanceLiftsTheToast() = runComposeUiTest {
        setContent { Themed { Window(AppWindowSize.Compact, clearance = 76.dp) { Placeholder(UPPER) } } }

        assertEquals(640.dp - 84.dp, boundsOf(UPPER).bottom)
    }

    @Test
    fun onAWiderWindowTheToastIs480dpWideCentredAnd24dpFromTheBottom() = runComposeUiTest {
        setContent {
            Themed { Window(AppWindowSize.Medium, width = 800.dp, height = 600.dp) { Placeholder(UPPER) } }
        }

        val toast = boundsOf(UPPER)
        assertEquals(480.dp, toast.width)
        assertEquals(160.dp, toast.left)
        assertEquals(600.dp - 24.dp, toast.bottom)
    }

    @Test
    fun theMaximumWidthIs480() = assertEquals(480.dp, AppToastDefaults.MaxWidth)

    @Test
    fun aPlainToastSitsAboveTheActionToastWithEightDpBetween() = runComposeUiTest {
        setContent {
            Themed {
                Window(AppWindowSize.Compact) {
                    Placeholder(UPPER)
                    Placeholder(LOWER)
                }
            }
        }

        assertEquals(boundsOf(LOWER).top - 8.dp, boundsOf(UPPER).bottom)
        assertEquals(56.dp, boundsOf(UPPER).height)
    }

    @Test
    fun theHostLetsATapOutsideTheToastsReachWhatIsBehind() = runComposeUiTest {
        var behind = 0
        setContent {
            Themed {
                Box(Modifier.size(360.dp, 640.dp).testTag(WINDOW)) {
                    Box(Modifier.size(360.dp, 640.dp).clickable { behind++ })
                    AppToastHost { Placeholder(UPPER) }
                }
            }
        }

        onNodeWithTag(WINDOW).performTouchInput { click(Offset(20f, 20f)) }

        assertEquals(1, behind)
    }

    @Test
    fun aSlotShowsItsStateAndRemovesItWhenTheStateIsNull() = runComposeUiTest {
        var state by mutableStateOf<SlotEntry?>(SlotEntry(1))
        setContent { Themed { AppToastSlot(state, key = { it.id }) { AppText("toast ${it.id}") } } }

        onNodeWithText("toast 1").assertExists()
        state = SlotEntry(2)
        waitUntil { onAllNodes(hasText("toast 1")).fetchSemanticsNodes().isEmpty() }
        onNodeWithText("toast 2").assertExists()
        state = null
        waitUntil { onAllNodes(hasText("toast 2")).fetchSemanticsNodes().isEmpty() }
    }

    private fun ComposeUiTest.boundsOf(tag: String): DpRect = onNodeWithTag(tag).getBoundsInRoot()
}

/** What a slot shows in the test. */
private class SlotEntry(val id: Long)

/** A window of [width] by [height] with a host over it. */
@Composable
private fun Window(
    size: AppWindowSize,
    width: Dp = 360.dp,
    height: Dp = 640.dp,
    clearance: Dp? = null,
    content: @Composable () -> Unit,
) {
    AppWindowSizeProvider(size) {
        Box(Modifier.size(width, height).testTag(WINDOW)) {
            AppToastHost(clearance = clearance) { content() }
        }
    }
}

/** A toast-sized block, as wide as the host gives it. */
@Composable
private fun Placeholder(tag: String) {
    Box(Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag(tag))
}
