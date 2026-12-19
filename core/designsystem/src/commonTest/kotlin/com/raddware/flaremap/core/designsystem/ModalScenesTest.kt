package com.raddware.flaremap.core.designsystem

import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import androidx.navigationevent.DirectNavigationEventInput
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val SCREEN = "screen"
private const val OPENER = "opener"
private const val LIST = "list"
private const val DETAIL = "detail"
private const val FORM = "form"
private const val DIALOG_FORM = "dialog-form"
private const val BODY = "body"
private const val BODY_END = "body-end"
private const val DETAIL_CONTENT = "detail-content"
private const val FOOTER = "footer"
private const val MORE = "more"
private const val ESCAPE_EATER = "escape-eater"
private const val TITLE = "Check-in"
private const val CLOSE = "Close"

private const val COMPACT_DP = 400
private const val MEDIUM_DP = 700
private const val EXPANDED_DP = 1000
private const val LARGE_DP = 1300
private const val HEIGHT_DP = 700

/** A slow push between scenes, so any whole-screen slide `NavDisplay` ran would show in the frames read. */
private const val SLOW_PUSH_MILLIS = 1000
private const val FRAMES = 12
private const val SETTLE_MILLIS = 5000L

/**
 * The form scenes (DS2; `DESIGN_SYSTEM.md` sections 7 and 10; ADR 0004, DS2 amendment): a sheet in a compact window,
 * a dialog up to 560dp in a medium one, a 400dp supporting pane on the trailing side in an expanded or larger one,
 * hosted by `NavDisplay` with [rememberAppSceneStrategies] as the app hosts them.
 */
@OptIn(ExperimentalTestApi::class)
class ModalScenesTest {
    private val stack = mutableStateListOf(SCREEN)
    private var widthDp by mutableStateOf(COMPACT_DP)
    private var bodyHeight by mutableStateOf(120.dp)

    /** The platform's back, as the window's back input sends it. */
    private val back = DirectNavigationEventInput()

    @Test
    fun compactOpensTheFormAsASheetOverTheScreen() = runComposeUiTest {
        show(COMPACT_DP, SCREEN, FORM)

        onNodeWithTag(SCREEN).assertExists()
        onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.PaneTitle)).assertExists()
        val window = onNode(isDialog()).getUnclippedBoundsInRoot()
        assertEquals(window.bottom, boundsOf(FORM).bottom, "The form rests on the window's bottom edge")
    }

    @Test
    fun closingTheSheetSlidesItAway() = runComposeUiTest {
        show(COMPACT_DP, SCREEN, FORM)
        val restingTop = boundsOf(FORM).top
        mainClock.autoAdvance = false

        onNodeWithContentDescription(CLOSE).performClick()
        val tops = framesOf(FORM) { it.top }

        val moving = tops.filterNotNull().filter { it > restingTop }
        assertTrue(moving.size >= 3 && moving == moving.sorted(), "The sheet slides down before it goes: $tops")
        assertEquals(null, tops.last(), "Then it is gone: $tops")
        assertEquals(listOf(SCREEN), stack.toList())
    }

    @Test
    fun escapeClosesTheSheet() = runComposeUiTest {
        show(COMPACT_DP, SCREEN, FORM)

        onNodeWithTag(FOOTER).requestFocus().performKeyInput { pressKey(Key.Escape) }
        waitForIdle()

        assertEquals(listOf(SCREEN), stack.toList(), "Escape goes back")
        onNodeWithTag(FORM).assertDoesNotExist()
    }

    @Test
    fun backSlidesTheSheetAway() = runComposeUiTest {
        show(COMPACT_DP, SCREEN, FORM)
        val restingTop = boundsOf(FORM).top
        mainClock.autoAdvance = false

        back.backCompleted()
        val tops = framesOf(FORM) { it.top }

        val moving = tops.filterNotNull().filter { it > restingTop }
        assertTrue(moving.size >= 3, "The sheet slides down before it goes: $tops")
        assertEquals(null, tops.last(), "Then it is gone: $tops")
        assertEquals(listOf(SCREEN), stack.toList(), "Back went back once")
    }

    @Test
    fun aTallSheetScrollsItsBodyUnderAFixedFooter() = runComposeUiTest {
        bodyHeight = 4000.dp
        show(COMPACT_DP, SCREEN, FORM)
        val window = onNode(isDialog()).getUnclippedBoundsInRoot()
        val footer = boundsOf(FOOTER)

        assertEquals(window.bottom - 16.dp, footer.bottom, "The footer is in view, 16dp above the window's bottom")
        onNodeWithTag(BODY_END).performScrollTo()
        assertEquals(footer, boundsOf(FOOTER), "Scrolling moves the body only")
        assertTrue(boundsOf(BODY_END).bottom <= footer.top, "The body's end comes into view above the footer")
    }

    @Test
    fun mediumOpensA560DialogInTheMiddle() = runComposeUiTest {
        show(MEDIUM_DP, SCREEN, FORM)

        val window = onNode(isDialog()).getUnclippedBoundsInRoot()
        val form = boundsOf(FORM)
        assertEquals(560.dp, form.right - form.left, "The dialog is 560dp wide")
        assertEquals((window.left + window.right) / 2, (form.left + form.right) / 2, "Centred across")
        onNodeWithTag(SCREEN).assertExists()
    }

    /** Owner, 2026-12-19 (S850): the screen under it keeps the whole window, and the form is 560dp in the middle. */
    @Test
    fun aDialogFormIsA560DialogOverTheWholeScreenInALargeWindowToo() = runComposeUiTest {
        show(EXPANDED_DP, SCREEN, DIALOG_FORM)

        for (width in listOf(EXPANDED_DP, LARGE_DP)) {
            widthDp = width
            waitForIdle()

            val window = onNode(isDialog()).getUnclippedBoundsInRoot()
            val form = boundsOf(FORM)
            assertEquals(560.dp, form.right - form.left, "$width: the dialog's width")
            assertEquals((window.left + window.right) / 2, (form.left + form.right) / 2, "$width: centred across")
            val screen = boundsOf(SCREEN)
            assertEquals(width.dp, screen.right - screen.left, "$width: the screen keeps the window's width")
        }
    }

    @Test
    fun aDialogFormIsASheetInACompactWindowAndKeepsItsStateWhenItWidens() = runComposeUiTest {
        show(COMPACT_DP, SCREEN, DIALOG_FORM)
        val window = onNode(isDialog()).getUnclippedBoundsInRoot()
        assertEquals(window.bottom, boundsOf(FORM).bottom, "The sheet rests on the window's bottom edge")
        onNodeWithTag(MORE).performClick()

        widthDp = EXPANDED_DP
        waitForIdle()

        onNodeWithText("count=1").assertExists()
        val form = boundsOf(FORM)
        assertEquals(560.dp, form.right - form.left)
    }

    @Test
    fun aTallDialogKeeps24FromTheWindowAndItsFooter() = runComposeUiTest {
        bodyHeight = 4000.dp
        show(MEDIUM_DP, SCREEN, FORM)

        val window = onNode(isDialog()).getUnclippedBoundsInRoot()
        val form = boundsOf(FORM)
        // The dialog is 24dp from the top and bottom edges; the form starts 16dp inside its top.
        assertEquals(window.top + 24.dp + 16.dp, form.top, "The dialog's top")
        assertEquals(window.bottom - 24.dp, form.bottom, "The dialog's bottom")
        assertEquals(form.bottom - 16.dp, boundsOf(FOOTER).bottom, "The footer stays at the dialog's bottom")
    }

    @Test
    fun escapeClosesTheDialog() = runComposeUiTest {
        show(MEDIUM_DP, SCREEN, FORM)

        onNodeWithTag(FOOTER).requestFocus().performKeyInput { pressKey(Key.Escape) }
        waitForIdle()

        assertEquals(listOf(SCREEN), stack.toList())
    }

    @Test
    fun expandedOpensA400PaneOnTheTrailingSide() = runComposeUiTest {
        show(EXPANDED_DP, SCREEN, FORM)

        // The pane: 400dp, 32dp (the screen margin) from the top, bottom and end; the form starts 16dp inside its top.
        assertEquals(DpRect(568.dp, 48.dp, 968.dp, 668.dp), boundsOf(FORM), "The pane")
        assertEquals(DpRect(0.dp, 0.dp, 552.dp, HEIGHT_DP.dp), boundsOf(SCREEN), "The screen, 16dp before the pane")
        assertEquals(boundsOf(FORM).bottom - 16.dp, boundsOf(FOOTER).bottom, "The footer sits at the pane's bottom")
        onNode(isDialog()).assertDoesNotExist()
        onNode(SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, TITLE)).assertExists()
    }

    @Test
    fun onlyThePaneIsNamedByTheFormsTitle() = runComposeUiTest {
        show(COMPACT_DP, SCREEN, FORM)

        // Material names its sheet; the form adds no second name there.
        onNode(SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, TITLE)).assertDoesNotExist()
    }

    @Test
    fun largeKeepsTheSamePane() = runComposeUiTest {
        show(LARGE_DP, SCREEN, FORM)

        assertEquals(DpRect(868.dp, 48.dp, 1268.dp, 668.dp), boundsOf(FORM), "The pane")
        assertEquals(852.dp, boundsOf(SCREEN).right, "The screen")
    }

    @Test
    fun openingThePaneSlidesItInAndKeepsTheScreenStill() = runComposeUiTest {
        show(EXPANDED_DP, SCREEN)
        mainClock.autoAdvance = false

        stack += FORM
        val frames = List(FRAMES * 2) {
            mainClock.advanceTimeByFrame()
            optionalBounds(FORM)?.left to framesOfScreen()
        }

        assertTrue(frames.all { it.second.size == 1 && it.second.single().left == 0.dp }, "The screen stays: $frames")
        assertTrue(
            frames.filter { it.first != null }.all { it.second.single().right == 552.dp },
            "The screen narrows as the pane comes: $frames",
        )
        // From past the window's end edge, on a spring that may overshoot a little before it settles.
        val lefts = frames.mapNotNull { it.first }
        assertTrue(
            lefts.first() >= EXPANDED_DP.dp && lefts.toSet().size >= 5,
            "The pane slides in from the end: $lefts",
        )
        mainClock.advanceTimeBy(SETTLE_MILLIS)
        assertEquals(568.dp, boundsOf(FORM).left, "Into its place")
    }

    @Test
    fun closingThePaneSlidesItOutBeforeTheScreenWidens() = runComposeUiTest {
        show(EXPANDED_DP, SCREEN, FORM)
        mainClock.autoAdvance = false

        stack.removeAt(stack.lastIndex)
        val frames = List(FRAMES * 2) {
            mainClock.advanceTimeByFrame()
            optionalBounds(FORM)?.left to boundsOf(SCREEN).right
        }

        val whileShown = frames.filter { it.first != null }
        val leaving = whileShown.mapNotNull { it.first }.toSet()
        assertTrue(leaving.size >= 5, "The pane takes several frames to leave: $frames")
        assertTrue(whileShown.all { it.second == 552.dp }, "The screen keeps its width while the pane leaves: $frames")
        mainClock.advanceTimeBy(SETTLE_MILLIS)
        onNodeWithTag(FORM).assertDoesNotExist()
        assertEquals(EXPANDED_DP.dp, boundsOf(SCREEN).right, "Then it widens: $frames")
    }

    @Test
    fun withReducedMotionThePaneOnlyFades() = runComposeUiTest {
        show(EXPANDED_DP, SCREEN, reducedMotion = true)
        mainClock.autoAdvance = false

        stack += FORM
        val lefts = framesOf(FORM) { it.left }

        assertTrue(lefts.filterNotNull().isNotEmpty() && lefts.filterNotNull().all { it == 568.dp }, "In place: $lefts")
    }

    @Test
    fun focusMovesIntoThePaneAndBackToTheOpener() = runComposeUiTest {
        show(EXPANDED_DP, SCREEN)
        onNodeWithTag(OPENER).requestFocus()

        stack += FORM
        waitForIdle()
        val focused = onNode(isFocused()).getUnclippedBoundsInRoot()
        assertTrue(focused.left >= boundsOf(FORM).left, "A control in the pane has focus: $focused")

        stack.removeAt(stack.lastIndex)
        waitForIdle()
        onNodeWithTag(OPENER).assertIsFocused()
    }

    @Test
    fun escapeClosesThePaneUnlessAControlUsesIt() = runComposeUiTest {
        show(EXPANDED_DP, SCREEN, FORM)

        onNodeWithTag(ESCAPE_EATER).requestFocus().performKeyInput { pressKey(Key.Escape) }
        waitForIdle()
        assertEquals(listOf(SCREEN, FORM), stack.toList(), "The control that uses Escape gets it first")

        onNodeWithTag(OPENER).requestFocus().performKeyInput { pressKey(Key.Escape) }
        waitForIdle()
        assertEquals(listOf(SCREEN), stack.toList(), "Escape in the screen closes the pane")
    }

    @Test
    fun aListAndItsDetailGiveWayToTheDetailBesideThePane() = runComposeUiTest {
        show(EXPANDED_DP, LIST, DETAIL, FORM)

        onNodeWithTag(LIST).assertDoesNotExist()
        // The scene's start margin (32 - 16) stays; the detail's content keeps 16dp inside, on the screen margin.
        assertEquals(DpRect(16.dp, 0.dp, 552.dp, HEIGHT_DP.dp), boundsOf(DETAIL), "The detail alone, beside the pane")
        assertEquals(32.dp, boundsOf(DETAIL_CONTENT).left, "Its content starts on the screen margin")

        stack.removeAt(stack.lastIndex)
        waitForIdle()
        onNodeWithTag(LIST).assertExists()
        onNodeWithTag(DETAIL).assertExists()
    }

    @Test
    fun theFormMovesWithItsStateWhenTheWindowChangesSize() = runComposeUiTest {
        show(COMPACT_DP, SCREEN, FORM)
        onNodeWithTag(MORE).performClick()
        waitForIdle()

        widthDp = MEDIUM_DP
        waitForIdle()
        assertEquals(560.dp, boundsOf(FORM).right - boundsOf(FORM).left, "In the dialog")
        onNodeWithText("count=1").assertExists()

        mainClock.autoAdvance = false
        widthDp = EXPANDED_DP
        val screens = framesOfAll(SCREEN)
        mainClock.autoAdvance = true
        waitForIdle()

        assertTrue(screens.all { it == null || it.all { bounds -> bounds.left == 0.dp } }, "No slide: $screens")
        assertEquals(568.dp, boundsOf(FORM).left, "In the pane")
        onNodeWithText("count=1").assertExists()

        widthDp = COMPACT_DP
        waitForIdle()
        onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.PaneTitle)).assertExists()
        onNodeWithText("count=1").assertExists()
    }

    @Test
    fun aPlainScreenDoesNotSlideWhenTheWindowWidens() = runComposeUiTest {
        show(MEDIUM_DP, SCREEN)
        mainClock.autoAdvance = false

        widthDp = EXPANDED_DP
        val screens = framesOfAll(SCREEN)

        assertTrue(screens.all { it != null && it.size == 1 && it.single().left == 0.dp }, "In place: $screens")
    }

    @Test
    fun aFormAloneShowsAsAScreen() = runComposeUiTest {
        show(COMPACT_DP, FORM)

        onNodeWithTag(FORM).assertExists()
        onNode(isDialog()).assertDoesNotExist()
    }

    /** Hosts [entries] in `NavDisplay` with the app's strategies, in a window [width] wide, and lets it settle. */
    private fun ComposeUiTest.show(width: Int, vararg entries: String, reducedMotion: Boolean = false) {
        widthDp = width
        stack.clear()
        stack.addAll(entries)
        setContent {
            val dispatcher = LocalNavigationEventDispatcherOwner.current?.navigationEventDispatcher
            DisposableEffect(dispatcher) {
                dispatcher?.addInput(back)
                onDispose { dispatcher?.removeInput(back) }
            }
            CompositionLocalProvider(LocalWindowInfo provides FixedWindow(widthDp, density.density)) {
                Themed(reducedMotion = reducedMotion) {
                    AppWindowSizeProvider(currentAppWindowSize()) {
                        Box(
                            Modifier
                                .wrapContentSize(Alignment.TopStart, unbounded = true)
                                .size(widthDp.dp, HEIGHT_DP.dp),
                        ) { Host() }
                    }
                }
            }
        }
        waitForIdle()
    }

    @androidx.compose.runtime.Composable
    private fun Host() {
        NavDisplay(
            backStack = stack,
            onBack = { stack.removeAt(stack.lastIndex) },
            entryDecorators = listOf(rememberSaveableStateHolderNavEntryDecorator()),
            sceneStrategies = rememberAppSceneStrategies(),
            transitionSpec = {
                slideInHorizontally(tween(SLOW_PUSH_MILLIS)) { it } togetherWith
                    slideOutHorizontally(tween(SLOW_PUSH_MILLIS)) { -it }
            },
            popTransitionSpec = {
                slideInHorizontally(tween(SLOW_PUSH_MILLIS)) { -it } togetherWith
                    slideOutHorizontally(tween(SLOW_PUSH_MILLIS)) { it }
            },
            entryProvider = { key ->
                when (key) {
                    LIST -> NavEntry(key, metadata = AppPaneRole.list()) { Tagged(key) }
                    DETAIL -> NavEntry(key, metadata = AppPaneRole.detail()) { Detail() }
                    FORM -> NavEntry(key, metadata = AppModalRole.form()) { Form() }
                    DIALOG_FORM -> NavEntry(key, metadata = AppModalRole.dialog()) { Form() }
                    else -> NavEntry(key) { Screen() }
                }
            },
        )
    }

    @androidx.compose.runtime.Composable
    private fun Screen() {
        Box(Modifier.fillMaxSize().testTag(SCREEN)) {
            AppButton("Open", onClick = { stack += FORM }, modifier = Modifier.testTag(OPENER))
        }
    }

    @androidx.compose.runtime.Composable
    private fun Tagged(tag: String) {
        Box(Modifier.fillMaxSize().testTag(tag).focusable())
    }

    /** A detail whose content keeps the pane inset inside its edge, as a detail screen does. */
    @androidx.compose.runtime.Composable
    private fun Detail() {
        Box(Modifier.fillMaxSize().testTag(DETAIL).focusable()) {
            Box(Modifier.padding(AppTheme.spacing.paneInset).size(48.dp).testTag(DETAIL_CONTENT))
        }
    }

    @androidx.compose.runtime.Composable
    private fun Form() {
        var count by rememberSaveable { mutableIntStateOf(0) }
        AppModalForm(
            title = TITLE,
            close = AppModalClose(CLOSE, onClick = { stack.removeAt(stack.lastIndex) }),
            footer = { AppButton("Save", onClick = {}, modifier = Modifier.testTag(FOOTER)) },
            modifier = Modifier.testTag(FORM),
        ) {
            Column {
                AppText("count=$count")
                AppButton("More", onClick = { count++ }, modifier = Modifier.testTag(MORE))
                Box(
                    Modifier
                        .size(48.dp)
                        .testTag(ESCAPE_EATER)
                        .onKeyEvent { it.type == KeyEventType.KeyDown && it.key == Key.Escape }
                        .focusable(),
                )
                Box(Modifier.fillMaxWidth().height(bodyHeight).testTag(BODY))
                Box(Modifier.fillMaxWidth().height(8.dp).testTag(BODY_END))
            }
        }
    }

    private fun ComposeUiTest.boundsOf(tag: String): DpRect =
        onNodeWithTag(tag, useUnmergedTree = true).getUnclippedBoundsInRoot()

    private fun ComposeUiTest.optionalBounds(tag: String): DpRect? =
        if (onAllNodesWithTag(tag, useUnmergedTree = true).fetchSemanticsNodes().isEmpty()) null else boundsOf(tag)

    /** Advances the paused clock frame by frame and reads [read] of [tag]'s bounds on each, or null when it is gone. */
    private fun ComposeUiTest.framesOf(tag: String, read: (DpRect) -> Dp): List<Dp?> = List(FRAMES * 2) {
        mainClock.advanceTimeByFrame()
        optionalBounds(tag)?.let(read)
    }

    /** The bounds of every node tagged [tag] on each frame, or null on a frame with none. */
    private fun ComposeUiTest.framesOfAll(tag: String): List<List<DpRect>?> = List(FRAMES) {
        mainClock.advanceTimeByFrame()
        boundsOfAll(tag).takeIf { bounds -> bounds.isNotEmpty() }
    }

    private fun ComposeUiTest.framesOfScreen(): List<DpRect> = boundsOfAll(SCREEN)

    /** The bounds of every node tagged [tag] now. */
    private fun ComposeUiTest.boundsOfAll(tag: String): List<DpRect> =
        onAllNodesWithTag(tag, useUnmergedTree = true).fetchSemanticsNodes()
            .map { node ->
                with(density) {
                    DpRect(
                        node.boundsInRoot.left.toDp(),
                        node.boundsInRoot.top.toDp(),
                        node.boundsInRoot.right.toDp(),
                        node.boundsInRoot.bottom.toDp(),
                    )
                }
            }
}
