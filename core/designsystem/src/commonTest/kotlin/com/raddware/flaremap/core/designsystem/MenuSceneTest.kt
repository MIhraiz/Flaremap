package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.LayoutDirection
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
private const val LIST = "list"
private const val DETAIL = "detail"
private const val OPENER = "opener"
private const val AVATAR = "avatar"
private const val MENU = "menu"
private const val ROW = "row"
private const val SECOND_ROW = "second-row"
private const val COUNT = "count"
private const val MENU_TITLE = "People"
private const val COMPACT_DP = 400
private const val MEDIUM_DP = 700
private const val EXPANDED_DP = 1000
private const val LARGE_DP = 1300
private const val HEIGHT_DP = 700

/**
 * The test's own window is 1024 x 768 pixels at a density of 1, and a popup is placed in it, so the host is at most
 * this wide; a wider size class is given through the window's reported width alone.
 */
private const val TEST_WINDOW_DP = 1000
private const val NARROWER_DP = 800

/** Material keeps a menu this far from the window's top and bottom (`MenuPosition.kt`, `MenuVerticalMargin`). */
private val MaterialVerticalMargin = 48.dp

/** Material's padding above and below a menu's rows (S719). */
private val MenuPadding = 8.dp

/** A rail's start inset, as the shell gives it. */
private val RailInset = 96.dp

/** Where the marked control sits: well below Material's top margin. */
private val AvatarTop = 120.dp
private val AvatarSize = 48.dp

/**
 * The menu scene (ADR 0004, amendment of 2026-12-17): an [AppModalRole.menu] entry hosted by `NavDisplay` with
 * [rememberAppSceneStrategies] and [AppBackInterceptionHost], as the app hosts it. The window is the test's root, so
 * window and root coordinates are the same.
 */
@OptIn(ExperimentalTestApi::class)
class MenuSceneTest {
    private val host = MenuHost()

    @Test
    fun withoutAnAnchorTheMenuOpensAtTheTopStartOfTheScreenArea() {
        val margins = mapOf(MEDIUM_DP to 24.dp, EXPANDED_DP to 32.dp, LARGE_DP to 32.dp)
        for ((width, margin) in margins) {
            for (direction in LayoutDirection.entries) {
                for (inset in listOf(0.dp, RailInset)) {
                    runComposeUiTest {
                        host.direction = direction
                        host.shellStart = inset
                        host.show(this, width)
                        val window = DpRect(0.dp, 0.dp, width.coerceAtMost(TEST_WINDOW_DP).dp, HEIGHT_DP.dp)
                        val menu = host.menuSurface(this)

                        val case = "$width dp, $direction, inset $inset"
                        assertEquals(margin + inset, fromStart(window, menu, direction), "$case: from the start")
                        assertEquals(MaterialVerticalMargin, menu.top, "$case: Material's margin from the top")
                        assertEquals(MenuWidth, menu.right - menu.left, "$case: 320dp wide")
                    }
                }
            }
        }
    }

    @Test
    fun anAnchoredMenuOpensUnderItsControlAndFollowsIt() {
        for (direction in LayoutDirection.entries) {
            runComposeUiTest {
                host.direction = direction
                host.anchor = AppMenuAnchor.PersonAvatar
                host.avatarShown = true
                host.show(this, EXPANDED_DP)

                assertUnderTheAvatar("$direction, 1000dp")

                host.width = NARROWER_DP
                waitForIdle()
                assertUnderTheAvatar("$direction, after narrowing to 800dp")

                host.avatarShown = false
                waitForIdle()
                val window = DpRect(0.dp, 0.dp, NARROWER_DP.dp, HEIGHT_DP.dp)
                val menu = host.menuSurface(this)
                assertEquals(24.dp, fromStart(window, menu, direction), "$direction: back at the top-start")
                assertEquals(MaterialVerticalMargin, menu.top, "$direction: back at the top-start")
            }
        }
    }

    @Test
    fun aMenuThatNamesNoAnchorIgnoresAMarkedControl() = runComposeUiTest {
        host.avatarShown = true
        host.show(this, EXPANDED_DP)

        val menu = host.menuSurface(this)
        assertEquals(32.dp, menu.left, "At the top-start, not under the avatar")
        assertEquals(MaterialVerticalMargin, menu.top)
    }

    @Test
    fun backClosesTheMenuWithOnePop() = runComposeUiTest {
        host.show(this, MEDIUM_DP)

        host.back.backCompleted()
        waitForIdle()

        assertEquals(listOf(SCREEN), host.stack.toList())
        assertEquals(1, host.pops, "One pop")
        onNodeWithTag(MENU).assertDoesNotExist()
    }

    @Test
    fun escapeClosesTheMenuWithOnePop() = runComposeUiTest {
        host.show(this, MEDIUM_DP)

        onNodeWithTag(ROW).requestFocus()
        waitForIdle()
        onNodeWithTag(ROW).assertIsFocused().performKeyInput { pressKey(Key.Escape) }
        waitForIdle()

        assertEquals(listOf(SCREEN), host.stack.toList())
        assertEquals(1, host.pops, "One pop")
    }

    @Test
    fun aPressOutsideClosesTheMenuWithOnePop() = runComposeUiTest {
        host.show(this, MEDIUM_DP)

        pressInWindow(Offset(MEDIUM_DP.toFloat() * density.density / 2, HEIGHT_DP.toFloat() * density.density - 20f))
        waitForIdle()

        assertEquals(listOf(SCREEN), host.stack.toList())
        assertEquals(1, host.pops, "One pop")
    }

    @Test
    fun aPressOnAButtonUnderTheMenuOnlyClosesIt() = runComposeUiTest {
        host.show(this, MEDIUM_DP)

        onNodeWithTag(OPENER).performClick()
        waitForIdle()

        assertEquals(listOf(SCREEN), host.stack.toList())
        assertEquals(1, host.pops, "One pop")
        assertEquals(0, host.opened, "The button under the press did not act")
    }

    @Test
    fun aDismissalAfterTheMenuWasPoppedPopsNothing() = runComposeUiTest {
        host.show(this, MEDIUM_DP)
        mainClock.autoAdvance = false

        host.stack.removeAt(host.stack.lastIndex)
        mainClock.advanceTimeByFrame()
        mainClock.advanceTimeByFrame()
        assertTrue(onAllNodesWithTag(MENU).fetchSemanticsNodes().isNotEmpty(), "Still leaving")
        host.back.backCompleted()
        mainClock.advanceTimeByFrame()

        assertEquals(0, host.pops, "The screen under it is not popped")
        mainClock.autoAdvance = true
        waitForIdle()
        assertEquals(listOf(SCREEN), host.stack.toList())
    }

    @Test
    fun theScreenUnderTheMenuIsNeverAsked() = runComposeUiTest {
        host.screenIntercepts = true
        host.show(this, MEDIUM_DP)

        host.back.backCompleted()
        waitForIdle()

        assertEquals(0, host.screenAsked)
        assertEquals(listOf(SCREEN), host.stack.toList(), "The menu is popped")
    }

    @Test
    fun aMenuWithAnEnabledInterceptorIsAskedAndStays() = runComposeUiTest {
        host.menuIntercepts = true
        host.show(this, MEDIUM_DP)

        host.back.backCompleted()
        waitForIdle()
        onNodeWithTag(ROW).requestFocus()
        waitForIdle()
        onNodeWithTag(ROW).performKeyInput { pressKey(Key.Escape) }
        waitForIdle()

        assertEquals(2, host.menuAsked, "Asked once for each")
        assertEquals(0, host.pops)
        assertEquals(listOf(SCREEN, MENU), host.stack.toList())
        onNodeWithTag(MENU).assertExists()
    }

    @Test
    fun leavingPlaysTheExitAndKeepsTheEntryUntilItEnds() = runComposeUiTest {
        host.show(this, MEDIUM_DP)
        onNodeWithTag(ROW).performClick()
        waitForIdle()
        mainClock.autoAdvance = false

        host.back.backCompleted()
        mainClock.advanceTimeByFrame()
        mainClock.advanceTimeByFrame()
        assertEquals(listOf(SCREEN), host.stack.toList(), "Popped")
        assertTrue(onAllNodesWithTag(MENU).fetchSemanticsNodes().isNotEmpty(), "Still drawn while it leaves")
        onNodeWithTag(COUNT).assertTextEquals("count=1")

        mainClock.autoAdvance = true
        waitForIdle()
        onNodeWithTag(MENU).assertDoesNotExist()
    }

    /**
     * Keys go to the focused layer: while the menu is open they reach the menu, not the opener under it; Down focuses
     * the first row; once the menu is closed they reach the opener again, so focus is back on it.
     */
    @Test
    fun keysGoToTheMenuWhileItIsOpenAndBackToTheOpenerAfter() = runComposeUiTest {
        host.show(this, MEDIUM_DP, keys = listOf(SCREEN))
        onNodeWithTag(OPENER).requestFocus().performKeyInput { pressKey(Key.Enter) }
        waitForIdle()
        assertEquals(listOf(SCREEN, MENU), host.stack.toList())
        assertEquals(1, host.opened)

        onNodeWithTag(OPENER).performKeyInput { pressKey(Key.Enter) }
        waitForIdle()
        assertEquals(1, host.opened, "Enter with the menu open does not reach the opener")
        onNodeWithTag(OPENER).performKeyInput { pressKey(Key.DirectionDown) }
        waitForIdle()
        onNodeWithTag(ROW).assertIsFocused()

        host.back.backCompleted()
        waitForIdle()
        onNodeWithTag(OPENER).assertIsFocused()
        onNodeWithTag(OPENER).performKeyInput { pressKey(Key.Enter) }
        waitForIdle()
        assertEquals(2, host.opened, "Enter after it closed reaches the opener")
        assertEquals(listOf(SCREEN, MENU), host.stack.toList())
    }

    @Test
    fun tabStaysInTheMenu() = runComposeUiTest {
        host.show(this, MEDIUM_DP)
        onNodeWithTag(ROW).requestFocus()
        waitForIdle()

        repeat(4) {
            onNode(isFocused()).performKeyInput { pressKey(Key.Tab) }
            waitForIdle()
            onNodeWithTag(OPENER).assertIsNotFocused()
            assertTrue(
                onAllNodes(isFocused() and hasAnyAncestor(isPopup())).fetchSemanticsNodes().isNotEmpty(),
                "Tab ${it + 1}: focus is in the menu",
            )
        }
    }

    @Test
    fun crossingCompactMovesTheMenuToTheSheetAndBackWithItsState() = runComposeUiTest {
        host.show(this, MEDIUM_DP)
        onNodeWithTag(ROW).performClick()
        waitForIdle()

        host.width = COMPACT_DP
        waitForIdle()
        assertTrue(inDialog(), "Compact: the sheet")
        onNodeWithTag(COUNT).assertTextEquals("count=1")

        host.width = MEDIUM_DP
        waitForIdle()
        assertTrue(!inDialog() && inPopup(), "Medium: the menu again")
        onNodeWithTag(COUNT).assertTextEquals("count=1")
        assertEquals(listOf(SCREEN, MENU), host.stack.toList())
    }

    @Test
    fun theListAndDetailStayBesideEachOtherUnderAMenu() = runComposeUiTest {
        host.show(this, EXPANDED_DP, keys = listOf(LIST, DETAIL, MENU))

        val list = boundsOf(LIST)
        val detail = boundsOf(DETAIL)
        assertTrue(list.right <= detail.left, "Both panes, side by side: $list, $detail")
        assertTrue(inPopup(), "The menu over them")
    }

    /** S711: of two controls with one name the last placed wins, and the first leaving keeps the second's place. */
    @Test
    fun aControlLeavingKeepsALaterOnesPlace() {
        val anchors = AppMenuAnchors()
        val first = object : MenuAnchorOwner {}
        val second = object : MenuAnchorOwner {}
        val firstBounds = Rect(0f, 0f, 10f, 10f)
        val secondBounds = Rect(20f, 20f, 30f, 30f)

        anchors.place(AppMenuAnchor.PersonAvatar, first, firstBounds)
        anchors.place(AppMenuAnchor.PersonAvatar, second, secondBounds)
        assertEquals(secondBounds, anchors.boundsOf(AppMenuAnchor.PersonAvatar), "The last placed")
        anchors.remove(AppMenuAnchor.PersonAvatar, first)
        assertEquals(secondBounds, anchors.boundsOf(AppMenuAnchor.PersonAvatar), "Kept")
        anchors.remove(AppMenuAnchor.PersonAvatar, second)
        assertEquals(null, anchors.boundsOf(AppMenuAnchor.PersonAvatar), "Gone with its control")
        anchors.place(AppMenuAnchor.PersonAvatar, first, Rect(5f, 5f, 5f, 5f))
        assertEquals(null, anchors.boundsOf(AppMenuAnchor.PersonAvatar), "Scrolled out of sight: none")
    }

    private fun ComposeUiTest.assertUnderTheAvatar(case: String) {
        val avatar = boundsOf(AVATAR)
        val menu = host.menuSurface(this)
        assertEquals(avatar.bottom, menu.top, "$case: the menu's top on the avatar's bottom")
        when (host.direction) {
            LayoutDirection.Ltr -> assertEquals(avatar.left, menu.left, "$case: start on start")
            LayoutDirection.Rtl -> assertEquals(avatar.right, menu.right, "$case: start on start")
        }
    }

    private fun ComposeUiTest.inDialog() =
        onAllNodes(hasTestTag(MENU) and hasAnyAncestor(isDialog())).fetchSemanticsNodes().isNotEmpty()

    private fun ComposeUiTest.inPopup() =
        onAllNodes(hasTestTag(MENU) and hasAnyAncestor(isPopup())).fetchSemanticsNodes().isNotEmpty()
}

/**
 * A window with a screen whose button opens [MENU], an [AppModalRole.menu] entry drawn with [AppModalMenu] holding
 * two focusable rows and a saveable count, and a list and its detail. Every pop is counted; the stack never goes
 * below one entry.
 */
@OptIn(ExperimentalTestApi::class)
private class MenuHost {
    val stack = mutableStateListOf(SCREEN, MENU)
    val back = DirectNavigationEventInput()
    var pops = 0
    var opened = 0
    var screenAsked = 0
    var menuAsked = 0
    var width by mutableStateOf(MEDIUM_DP)
    var avatarShown by mutableStateOf(false)
    var direction = LayoutDirection.Ltr
    var shellStart: Dp = 0.dp
    var anchor: AppMenuAnchor? = null
    var screenIntercepts = false
    var menuIntercepts = false

    fun show(test: ComposeUiTest, width: Int, keys: List<String> = listOf(SCREEN, MENU)) = with(test) {
        this@MenuHost.width = width
        stack.clear()
        stack.addAll(keys)
        setContent {
            val dispatcher = LocalNavigationEventDispatcherOwner.current?.navigationEventDispatcher
            DisposableEffect(dispatcher) {
                dispatcher?.addInput(back)
                onDispose { dispatcher?.removeInput(back) }
            }
            CompositionLocalProvider(LocalWindowInfo provides FixedWindow(this@MenuHost.width, density.density)) {
                Themed(language = direction.language) {
                    AppWindowSizeProvider(currentAppWindowSize()) {
                        AppShellInsetProvider(bottom = 0.dp, start = shellStart) {
                            Box(
                                Modifier
                                    .wrapContentSize(Alignment.TopStart, unbounded = true)
                                    .size(this@MenuHost.width.coerceAtMost(TEST_WINDOW_DP).dp, HEIGHT_DP.dp),
                            ) { Host() }
                        }
                    }
                }
            }
        }
        waitForIdle()
    }

    /**
     * The menu's surface in the window: its content's bounds with Material's padding above and below. (A popup's own
     * node reports its bounds in its layer, not in the window.)
     */
    fun menuSurface(test: ComposeUiTest): DpRect = with(test) {
        val content = boundsOf(MENU)
        DpRect(content.left, content.top - MenuPadding, content.right, content.bottom + MenuPadding)
    }

    @Composable
    private fun Host() {
        AppBackInterceptionHost<String>(
            topContentKey = { stack.last() },
            pop = {
                pops++
                if (stack.size > 1) stack.removeAt(stack.lastIndex)
            },
        ) { decorator, onBack ->
            NavDisplay(
                backStack = stack,
                onBack = onBack,
                entryDecorators = listOf(rememberSaveableStateHolderNavEntryDecorator(), decorator),
                sceneStrategies = rememberAppSceneStrategies(),
                entryProvider = { key ->
                    when (key) {
                        MENU -> NavEntry(key, contentKey = key, metadata = AppModalRole.menu(anchor)) { Menu() }
                        LIST -> NavEntry(key, contentKey = key, metadata = AppPaneRole.list()) { Tagged(key) }
                        DETAIL -> NavEntry(key, contentKey = key, metadata = AppPaneRole.detail()) { Tagged(key) }
                        else -> NavEntry(key, contentKey = key) { Screen() }
                    }
                },
            )
        }
    }

    @Composable
    private fun Screen() {
        if (screenIntercepts) AppBackInterceptor(enabled = true) { screenAsked++ }
        Box(Modifier.fillMaxSize().testTag(SCREEN)) {
            AppButton(
                "Open",
                onClick = {
                    opened++
                    stack += MENU
                },
                modifier = Modifier.testTag(OPENER),
            )
            if (avatarShown) {
                // Centred, so it moves when the window's width changes.
                Row(Modifier.align(Alignment.TopCenter).padding(top = AvatarTop)) {
                    Box(
                        Modifier
                            .size(AvatarSize)
                            .testTag(AVATAR)
                            .appMenuAnchor(AppMenuAnchor.PersonAvatar),
                    )
                }
            }
        }
    }

    @Composable
    private fun Tagged(tag: String) {
        Box(Modifier.fillMaxSize().testTag(tag))
    }

    @Composable
    private fun Menu() {
        if (menuIntercepts) AppBackInterceptor(enabled = true) { menuAsked++ }
        var count by rememberSaveable { mutableIntStateOf(0) }
        AppModalMenu(MENU_TITLE, AppModalClose("Close") { stack.removeAt(stack.lastIndex) }, Modifier.testTag(MENU)) {
            AppButton("Row", onClick = { count++ }, modifier = Modifier.testTag(ROW))
            AppButton("Second", onClick = {}, modifier = Modifier.testTag(SECOND_ROW))
            AppText("count=$count", modifier = Modifier.testTag(COUNT))
        }
    }
}

/** [tag]'s bounds in the window. */
private fun ComposeUiTest.boundsOf(tag: String): DpRect {
    val bounds = onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode().boundsInWindow
    return with(density) { DpRect(bounds.left.toDp(), bounds.top.toDp(), bounds.right.toDp(), bounds.bottom.toDp()) }
}

/** A press at [offset], in pixels, in the main window, outside any popup. */
@OptIn(ExperimentalTestApi::class)
internal fun ComposeUiTest.pressInWindow(offset: Offset) {
    onAllNodes(isRoot()).onFirst().performTouchInput { click(offset) }
}
