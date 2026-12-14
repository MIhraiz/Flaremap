package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.raddware.flaremap.core.localization.AppLanguage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val WINDOW = "window"
private const val UPPER = "upper"
private const val LOWER = "lower"
private const val OLDEST = "oldest"
private const val MIDDLE = "middle"
private const val NEWEST = "newest"

/** The focusable part of a test toast, as an action or a close button is in a real one. */
private fun control(tag: String) = "$tag.control"

/**
 * Where toasts sit and how the stack moves, takes focus and reports room (hand-off section 2.3, 17-b10 with proof
 * slice d21, 21-n8; ADR 0011, "toasts stack", rules 10, 11, 14 and 15): UI-15, A11Y-06.
 */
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
        setContent { Themed { Window(AppWindowSize.Compact, listOf(Block(1, UPPER))) } }

        val toast = boundsOf(UPPER)
        assertEquals(16.dp, toast.left)
        assertEquals(328.dp, toast.width)
        assertEquals(640.dp - 16.dp, toast.bottom)
    }

    @Test
    fun aPillClearanceLiftsTheToast() = runComposeUiTest {
        setContent { Themed { Window(AppWindowSize.Compact, listOf(Block(1, UPPER)), clearance = 76.dp) } }

        assertEquals(640.dp - 84.dp, boundsOf(UPPER).bottom)
    }

    @Test
    fun onAWiderWindowTheToastIs480dpWideCentredAnd24dpFromTheBottom() = runComposeUiTest {
        setContent {
            Themed { Window(AppWindowSize.Medium, listOf(Block(1, UPPER)), WindowArea(800.dp, 600.dp)) }
        }

        val toast = boundsOf(UPPER)
        assertEquals(480.dp, toast.width)
        assertEquals(160.dp, toast.left)
        assertEquals(600.dp - 24.dp, toast.bottom)
    }

    /** 17-b10: beside a rail the toast is centred in the content area, not the window, and never over the rail. */
    @Test
    fun besideAFloatingRailTheToastIsCentredInTheContentArea() = runComposeUiTest {
        setContent {
            Themed {
                Window(AppWindowSize.Medium, listOf(Block(1, UPPER)), WindowArea(800.dp, 600.dp, startInset = 112.dp))
            }
        }

        val toast = boundsOf(UPPER)
        assertEquals(480.dp, toast.width)
        assertEquals(112.dp + (688.dp - 480.dp) / 2, toast.left)
        assertEquals(600.dp - 24.dp, toast.bottom)
    }

    @Test
    fun besideTheDockedRailTheToastIsCentredOnTheContent() = runComposeUiTest {
        setContent {
            Themed {
                Window(AppWindowSize.Large, listOf(Block(1, UPPER)), WindowArea(1000.dp, 800.dp, startInset = 220.dp))
            }
        }

        assertEquals(220.dp + (780.dp - 480.dp) / 2, boundsOf(UPPER).left)
    }

    @Test
    fun inRightToLeftTheRailIsOnTheRightSoTheContentAreaStartsAtTheLeft() = runComposeUiTest {
        setContent {
            Themed(language = AppLanguage.Arabic) {
                Window(AppWindowSize.Medium, listOf(Block(1, UPPER)), WindowArea(800.dp, 600.dp, startInset = 112.dp))
            }
        }

        assertEquals((688.dp - 480.dp) / 2, boundsOf(UPPER).left)
    }

    @Test
    fun theMaximumWidthIs480() = assertEquals(480.dp, AppToastDefaults.MaxWidth)

    @Test
    fun aNewerToastSitsEightDpAboveTheOlder() = runComposeUiTest {
        setContent { Themed { Window(AppWindowSize.Compact, listOf(Block(1, LOWER), Block(2, UPPER))) } }

        assertEquals(boundsOf(LOWER).top - 8.dp, boundsOf(UPPER).bottom)
        assertEquals(56.dp, boundsOf(UPPER).height)
    }

    /** Stack rule 11: the oldest at the single toast's place, each newer one 8dp above, each with its own height. */
    @Test
    fun threeToastsStackFromTheOldestAtTheBottom() = runComposeUiTest {
        setContent { Themed { Window(AppWindowSize.Compact, threeBlocks(middleHeight = 80.dp), clearance = 76.dp) } }

        assertEquals(640.dp - 84.dp, boundsOf(OLDEST).bottom)
        assertEquals(boundsOf(OLDEST).top - 8.dp, boundsOf(MIDDLE).bottom)
        assertEquals(80.dp, boundsOf(MIDDLE).height)
        assertEquals(boundsOf(MIDDLE).top - 8.dp, boundsOf(NEWEST).bottom)
    }

    @Test
    fun theHostLetsATapOutsideTheToastsReachWhatIsBehind() = runComposeUiTest {
        var behind = 0
        setContent {
            Themed {
                Box(Modifier.size(360.dp, 640.dp).testTag(WINDOW)) {
                    Box(Modifier.size(360.dp, 640.dp).clickable { behind++ })
                    AppToastHost(AppToastStack(threeBlocks(), key = { it.id })) { Placeholder(it) }
                }
            }
        }

        onNodeWithTag(WINDOW).performTouchInput { click(Offset(20f, 20f)) }

        assertEquals(1, behind)
    }

    /** Stack rule 14: the toasts above a leaving one move down with the spatial motion, through the places between. */
    @Test
    fun whenAToastEndsTheOnesAboveMoveDownToCloseTheGap() = runComposeUiTest {
        val (tops, leaving) = closingUp(reducedMotion = false)

        assertTrue(tops.any { it > tops.first() && it < tops.last() }, "the newest passes between its places: $tops")
        assertEquals(tops.first() + 64.dp, tops.last(), "it closes the 56dp toast and its 8dp gap")
        assertTrue(leaving.any { it > 0.dp && it < 56.dp }, "the leaving toast closes its height: $leaving")
    }

    /** Stack rule 14 with reduced motion (A11Y-06): the leaving toast only fades, and the others jump. */
    @Test
    fun withReducedMotionTheOnesAboveJumpToTheirNewPlace() = runComposeUiTest {
        val (tops, leaving) = closingUp(reducedMotion = true)

        assertTrue(tops.all { it == tops.first() || it == tops.last() }, "only the two places: $tops")
        assertEquals(tops.first() + 64.dp, tops.last())
        assertTrue(leaving.isNotEmpty() && leaving.all { it == 56.dp }, "the leaving toast fades in place: $leaving")
    }

    /** Stack rule 15: Tab goes through the stack as drawn, from the newest at the top to the oldest. */
    @Test
    fun tabGoesFromTheTopToastDown() = runComposeUiTest {
        lateinit var focus: FocusManager
        setContent {
            focus = LocalFocusManager.current
            Themed { Window(AppWindowSize.Compact, threeBlocks(focusable = true)) }
        }

        for (tag in listOf(NEWEST, MIDDLE, OLDEST)) {
            runOnIdle { focus.moveFocus(FocusDirection.Next) }
            onNodeWithTag(control(tag)).assertIsFocused()
        }
    }

    /** Stack rule 15: when the focused toast ends, focus goes to the toast below it. */
    @Test
    fun whenTheFocusedToastEndsFocusGoesToTheOneBelow() = runComposeUiTest {
        var blocks by mutableStateOf(threeBlocks(focusable = true))
        setContent { Themed { Window(AppWindowSize.Compact, blocks) } }
        onNodeWithTag(control(MIDDLE)).requestFocus()

        blocks = blocks.filterNot { it.tag == MIDDLE }
        waitForIdle()

        onNodeWithTag(control(OLDEST)).assertIsFocused()
    }

    /** Stack rule 15: "below" is the nearest toast below, not the oldest. */
    @Test
    fun whenTheFocusedTopToastEndsFocusGoesToTheNearestBelow() = runComposeUiTest {
        var blocks by mutableStateOf(threeBlocks(focusable = true))
        setContent { Themed { Window(AppWindowSize.Compact, blocks) } }
        onNodeWithTag(control(NEWEST)).requestFocus()

        blocks = blocks.filterNot { it.tag == NEWEST }
        waitForIdle()

        onNodeWithTag(control(MIDDLE)).assertIsFocused()
    }

    /** Stack rule 15: with no toast below that can take focus, it goes to the one above. */
    @Test
    fun withNoToastBelowThatTakesFocusItGoesToTheOneAbove() = runComposeUiTest {
        var blocks by mutableStateOf(
            listOf(Block(1, OLDEST), Block(2, MIDDLE, focusable = true), Block(3, NEWEST, focusable = true)),
        )
        setContent { Themed { Window(AppWindowSize.Compact, blocks) } }
        onNodeWithTag(control(MIDDLE)).requestFocus()

        blocks = blocks.filterNot { it.tag == MIDDLE }
        waitForIdle()

        onNodeWithTag(control(NEWEST)).assertIsFocused()
    }

    /** Toasts already visible when the host is first drawn (app start, a recreated window) do not enter again. */
    @Test
    fun toastsAlreadyVisibleWhenTheHostIsFirstDrawnAreInPlace() = runComposeUiTest {
        mainClock.autoAdvance = false
        setContent { Themed { Window(AppWindowSize.Compact, threeBlocks()) } }
        waitForIdle()
        val first = boundsOf(NEWEST)

        mainClock.advanceTimeBy(SETTLE_MILLIS)

        assertEquals(boundsOf(NEWEST), first)
        assertEquals(640.dp - 16.dp, boundsOf(OLDEST).bottom)
    }

    /** A toast that becomes visible later slides up into place (hand-off section 2.5). */
    @Test
    fun aToastThatBecomesVisibleSlidesUpIntoPlace() = runComposeUiTest {
        var blocks by mutableStateOf(listOf(Block(1, OLDEST)))
        setContent { Themed { Window(AppWindowSize.Compact, blocks) } }
        waitForIdle()
        mainClock.autoAdvance = false

        blocks = blocks + Block(2, NEWEST)
        mainClock.advanceTimeByFrame()
        val entering = boundsOf(NEWEST)
        mainClock.advanceTimeBy(SETTLE_MILLIS)

        assertTrue(entering.top > boundsOf(NEWEST).top, "it starts below its place: $entering")
    }

    /** No toast takes focus by appearing (17-b10, DR8). */
    @Test
    fun aToastThatAppearsTakesNoFocus() = runComposeUiTest {
        var blocks by mutableStateOf(listOf(Block(1, OLDEST, focusable = true)))
        setContent { Themed { Window(AppWindowSize.Compact, blocks) } }

        blocks = blocks + Block(2, NEWEST, focusable = true)
        waitForIdle()

        onNodeWithTag(control(OLDEST)).assertIsNotFocused()
        onNodeWithTag(control(NEWEST)).assertIsNotFocused()
    }

    /** Stack rule 10: the host reports room for each stack it lays out, with the count the caller gave it. */
    @Test
    fun theHostReportsRoomWithTheCountOfTheStackItLaidOut() = runComposeUiTest {
        val reports = mutableListOf<Pair<Long, Boolean>>()
        var blocks by mutableStateOf(listOf(Block(1, OLDEST)))
        var count by mutableLongStateOf(1L)
        setContent {
            Themed {
                Window(AppWindowSize.Compact, AppToastStack(blocks, { it.id }, count) { s, f -> reports += s to f })
            }
        }
        waitForIdle()
        assertEquals(1L to true, reports.last())

        // Another toast of the same height: only the count tells the new stack from the old one.
        blocks = listOf(Block(2, NEWEST))
        count = 3
        waitForIdle()

        assertEquals(3L to true, reports.last())
    }

    /** Stack rule 10: a stack taller than half of the window has no room, and a change of height is reported. */
    @Test
    fun aStackTallerThanHalfTheWindowHasNoRoom() = runComposeUiTest {
        val reports = mutableListOf<Pair<Long, Boolean>>()
        var middleHeight by mutableStateOf(56.dp)
        setContent {
            Themed {
                val stack = AppToastStack(threeBlocks(middleHeight), { it.id }, count = 5) { s, f -> reports += s to f }
                Window(AppWindowSize.Compact, stack)
            }
        }
        waitForIdle()
        assertEquals(5L to true, reports.last(), "56 * 3 + 16 is less than 320")

        middleHeight = 200.dp
        waitForIdle()

        assertEquals(5L to false, reports.last(), "56 * 2 + 200 + 16 is more than 320")
    }

    /** Owner, 2026-12-14 (S604): half of the space left once the top and bottom insets, keyboard included, are out. */
    @Test
    fun theStackFitsUpToHalfOfTheSpaceBetweenTheInsets() {
        assertTrue(toastStackFits(height = 320, window = 640, topInset = 0, bottomInset = 0))
        assertFalse(toastStackFits(height = 321, window = 640, topInset = 0, bottomInset = 0))
        assertTrue(toastStackFits(height = 300, window = 640, topInset = 40, bottomInset = 0))
        assertFalse(toastStackFits(height = 301, window = 640, topInset = 40, bottomInset = 0))
        assertTrue(toastStackFits(height = 150, window = 640, topInset = 40, bottomInset = 300), "keyboard open")
        assertFalse(toastStackFits(height = 151, window = 640, topInset = 40, bottomInset = 300), "keyboard open")
    }

    /**
     * Owner, 2026-12-14 (S604): an open keyboard takes room away, and when it closes the host reports again, with the
     * same count, so a toast that waited comes forward. The caller here plays the queue.
     */
    @Test
    fun closingTheKeyboardReportsRoomAgainAndAWaitingToastComesForward() = runComposeUiTest {
        val reports = mutableListOf<Pair<Long, Boolean>>()
        var keyboard by mutableStateOf(0.dp)
        var blocks by mutableStateOf(listOf(Block(1, OLDEST, height = 200.dp)))
        var waiting by mutableStateOf<Block?>(null)
        setContent {
            Themed {
                AppWindowSizeProvider(AppWindowSize.Compact) {
                    Box(Modifier.size(360.dp, 640.dp)) {
                        val stack = AppToastStack(blocks, { it.id }, count = 1) { count, fits ->
                            reports += count to fits
                            val next = waiting
                            if (fits && next != null) {
                                blocks = blocks + next
                                waiting = null
                            }
                        }
                        ToastHostLayout(stack, ToastPlacement(), ToastInsets(keyboard = keyboard)) { Placeholder(it) }
                    }
                }
            }
        }
        waitForIdle()
        assertEquals(1L to true, reports.last(), "200 * 2 is less than 640")

        keyboard = 300.dp
        waitForIdle()
        assertEquals(1L to false, reports.last(), "200 * 2 is more than 640 - 300")
        waiting = Block(2, NEWEST)
        waitForIdle()
        assertTrue(onAllNodesWithTag(NEWEST).fetchSemanticsNodes().isEmpty(), "it waits while the keyboard is open")

        keyboard = 0.dp
        waitForIdle()

        assertTrue(reports.contains(1L to true))
        onNodeWithTag(NEWEST).assertExists()
    }

    /** A11Y-06: with reduced motion a toast that becomes visible fades in at its place, from the first frame. */
    @Test
    fun withReducedMotionAnEnteringToastIsInItsPlaceFromTheFirstFrame() = runComposeUiTest {
        var blocks by mutableStateOf(listOf(Block(1, OLDEST)))
        setContent { Themed(reducedMotion = true) { Window(AppWindowSize.Compact, blocks) } }
        waitForIdle()
        mainClock.autoAdvance = false

        blocks = blocks + Block(2, NEWEST)
        mainClock.advanceTimeByFrame()
        val entering = boundsOf(NEWEST)
        mainClock.advanceTimeBy(SETTLE_MILLIS)

        assertEquals(boundsOf(NEWEST).top, entering.top)
    }

    /** Stack rule 12 (A11Y-05): long toasts on a phone. At 100% text three fit; the caller plays the queue. */
    @Test
    fun atTheDefaultTextSizeThreeLongToastsShowOnAPhone() = runComposeUiTest {
        setContent { Themed { PhoneWithLongToasts() } }
        waitForIdle()

        assertEquals(3, shownToasts())
    }

    /** Stack rule 12 (A11Y-05): at 200% text the same toasts grow, nothing is cut, and fewer than three show. */
    @Test
    fun atTwiceTheTextSizeFewerThanThreeLongToastsShowOnAPhone() = runComposeUiTest {
        setContent { Themed(fontScale = 2f) { PhoneWithLongToasts() } }
        waitForIdle()

        val shown = shownToasts()
        assertTrue(shown in 1..2, "$shown toasts show")
        for (id in 1L..shown) {
            val message = onNodeWithText(longMessage(id)).getBoundsInRoot()
            assertTrue(message.bottom <= boundsOf(toastTag(id)).bottom, "toast $id holds its whole message")
        }
    }

    /**
     * Stack rule 12 at Compact density: three toasts, each at least 44dp with its close button, centred beside the rail
     * and 24dp from the bottom.
     */
    @Test
    fun atCompactDensityThreeToastsShowWithCloseButtonsBesideTheRail() = runComposeUiTest {
        val queue = FakeQueue((1L..3L).map { ToastLine(it, "Entry $it saved") })
        setContent {
            Themed(appDensity = AppDensity.Compact) {
                AppWindowSizeProvider(AppWindowSize.Medium) {
                    Box(Modifier.size(800.dp, 600.dp)) {
                        AppToastHost(queue.stack(), startInset = 112.dp) { RealToast(it) }
                    }
                }
            }
        }
        waitForIdle()

        assertEquals(3, shownToasts())
        assertEquals(3, onAllNodesWithContentDescription(CLOSE).fetchSemanticsNodes().size, "a close button on each")
        for (id in 1L..3L) assertTrue(boundsOf(toastTag(id)).height >= 44.dp, "toast $id is at least 44dp")
        val oldest = boundsOf(toastTag(1))
        assertEquals(112.dp + (688.dp - 480.dp) / 2, oldest.left)
        assertEquals(480.dp, oldest.width)
        assertEquals(600.dp - 24.dp, oldest.bottom)
    }

    private fun ComposeUiTest.shownToasts(): Long =
        (1L..3L).count { onAllNodesWithTag(toastTag(it)).fetchSemanticsNodes().isNotEmpty() }.toLong()

    private fun ComposeUiTest.boundsOf(tag: String): DpRect = onNodeWithTag(tag).getBoundsInRoot()

    /**
     * Three toasts; the middle one ends. Samples, frame by frame until all settles, the newest's top and the leaving
     * toast's height while it is still drawn.
     */
    private fun ComposeUiTest.closingUp(reducedMotion: Boolean): Pair<List<Dp>, List<Dp>> {
        var blocks by mutableStateOf(threeBlocks())
        setContent { Themed(reducedMotion = reducedMotion) { Window(AppWindowSize.Compact, blocks) } }
        waitForIdle()
        mainClock.autoAdvance = false
        val tops = mutableListOf(boundsOf(NEWEST).top)
        val leaving = mutableListOf<Dp>()

        blocks = blocks.filterNot { it.tag == MIDDLE }
        repeat(FRAMES) {
            mainClock.advanceTimeByFrame()
            tops += boundsOf(NEWEST).top
            if (onAllNodesWithTag(MIDDLE).fetchSemanticsNodes().isNotEmpty()) leaving += boundsOf(MIDDLE).height
        }
        return tops to leaving
    }
}

/** The close button's label in the real toasts. */
private const val CLOSE = "Close"

private fun toastTag(id: Long) = "toast.$id"

private fun longMessage(id: Long) = "$LONG_LABEL, number $id"

/** A real toast's line: its key and message. */
private data class ToastLine(val id: Long, val message: String)

/**
 * The caller's queue: [lines] wait and come forward one at a time while the host reports room for the current count,
 * as `core:toast`'s queue does (stack rule 10).
 */
private class FakeQueue(lines: List<ToastLine>) {
    private var visible by mutableStateOf(lines.take(1))
    private var waiting = lines.drop(1)
    private var count by mutableLongStateOf(1L)

    fun stack() = AppToastStack(visible, { it.id }, count) { reported, fits ->
        if (reported == count && fits && waiting.isNotEmpty()) {
            visible = visible + waiting.first()
            waiting = waiting.drop(1)
            count++
        }
    }
}

/** A phone-size window with three long toasts sent. */
@Composable
private fun PhoneWithLongToasts() {
    val queue = remember { FakeQueue((1L..3L).map { ToastLine(it, longMessage(it)) }) }
    AppWindowSizeProvider(AppWindowSize.Compact) {
        Box(Modifier.size(360.dp, 640.dp)) {
            AppToastHost(queue.stack()) { RealToast(it) }
        }
    }
}

/** A real Info toast. */
@Composable
private fun RealToast(line: ToastLine) {
    AppToast(
        content = AppToastContent(AppToastKind.Info, line.message),
        close = AppToastClose(CLOSE, onClick = {}),
        modifier = Modifier.testTag(toastTag(line.id)),
    )
}

/** Enough frames for any toast motion to settle. */
private const val FRAMES = 90

/** Enough time for any toast motion to settle. */
private const val SETTLE_MILLIS = 2_000L

/** A test toast: its key, its tag, its height, and whether it has a control that takes focus. */
private data class Block(val id: Long, val tag: String, val height: Dp = 56.dp, val focusable: Boolean = false)

private fun threeBlocks(middleHeight: Dp = 56.dp, focusable: Boolean = false) = listOf(
    Block(1, OLDEST, focusable = focusable),
    Block(2, MIDDLE, middleHeight, focusable),
    Block(3, NEWEST, focusable = focusable),
)

/** The size of the test window, and the space a rail takes at its start, if any. */
private class WindowArea(val width: Dp = 360.dp, val height: Dp = 640.dp, val startInset: Dp? = null)

/** A window of [area] with a host over it, drawing [blocks], the oldest first. */
@Composable
private fun Window(size: AppWindowSize, blocks: List<Block>, area: WindowArea = WindowArea(), clearance: Dp? = null) {
    Window(size, AppToastStack(blocks, key = { it.id }), area, clearance)
}

/** A window of [area] with a host over it, drawing [stack]. */
@Composable
private fun Window(
    size: AppWindowSize,
    stack: AppToastStack<Block>,
    area: WindowArea = WindowArea(),
    clearance: Dp? = null,
) {
    AppWindowSizeProvider(size) {
        Box(Modifier.size(area.width, area.height).testTag(WINDOW)) {
            AppToastHost(stack, clearance = clearance, startInset = area.startInset) { Placeholder(it) }
        }
    }
}

/** A toast-sized block, as wide as the host gives it, with a control that takes focus if [Block.focusable]. */
@Composable
private fun Placeholder(block: Block) {
    Box(Modifier.fillMaxWidth().heightIn(min = block.height).testTag(block.tag)) {
        if (block.focusable) Box(Modifier.size(48.dp).testTag(control(block.tag)).focusable())
    }
}
