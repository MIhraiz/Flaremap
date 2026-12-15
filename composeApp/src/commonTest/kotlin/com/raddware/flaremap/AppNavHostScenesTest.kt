package com.raddware.flaremap

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.WindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.width
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import com.raddware.flaremap.core.designsystem.AppModalClose
import com.raddware.flaremap.core.designsystem.AppModalForm
import com.raddware.flaremap.core.designsystem.AppModalRole
import com.raddware.flaremap.core.designsystem.AppPaneRole
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.designsystem.AppWindowSizeProvider
import com.raddware.flaremap.core.designsystem.currentAppWindowSize
import com.raddware.flaremap.core.designsystem.isListBesideDetail
import com.raddware.flaremap.core.navigation.NavigationSnapshot
import com.raddware.flaremap.core.navigation.Navigator
import com.raddware.flaremap.feature.checkin.api.CheckInRoute
import com.raddware.flaremap.feature.checkin.impl.checkInEntries
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

private const val WIDE_DP = 1000
private const val COMPACT_DP = 400
private const val MEDIUM_DP = 700
private const val HEIGHT_DP = 800

/** UI-09: the host reads the window once, gives it to every entry, and lays pane roles out as list and detail. */
@OptIn(ExperimentalTestApi::class)
class AppNavHostScenesTest {
    @Test
    fun aWideWindowShowsTheListBesideItsDetail() = runComposeUiTest {
        show(widthDp = WIDE_DP)

        onNodeWithTag(LIST).assertIsDisplayed()
        onNodeWithTag(DETAIL).assertIsDisplayed()
    }

    @Test
    fun aCompactWindowShowsOnlyTheDetail() = runComposeUiTest {
        show(widthDp = COMPACT_DP)

        onNodeWithTag(DETAIL).assertIsDisplayed()
        onNodeWithTag(LIST).assertDoesNotExist()
    }

    @Test
    fun aMediumWindowShowsOnlyTheDetail() = runComposeUiTest {
        // DESIGN_SYSTEM.md sections 9.3 and 10: one pane up to 839dp.
        show(widthDp = MEDIUM_DP)

        onNodeWithTag(DETAIL).assertIsDisplayed().assertTextEquals("Medium")
        onNodeWithTag(LIST).assertDoesNotExist()
    }

    @Test
    fun everyEntryReadsTheWindowSizeTheHostRead() = runComposeUiTest {
        show(widthDp = WIDE_DP)
        onNodeWithTag(DETAIL).assertTextEquals("Expanded")
    }

    @Test
    fun aCompactWindowIsCompactForTheEntries() = runComposeUiTest {
        show(widthDp = COMPACT_DP)
        onNodeWithTag(DETAIL).assertTextEquals("Compact")
    }

    @Test
    fun aListWithNoDetailOpenHasItsPlaceholderBesideIt() = runComposeUiTest {
        val navigator = show(widthDp = WIDE_DP)

        onNodeWithTag(PLACEHOLDER).assertDoesNotExist()
        navigator.goBack()
        waitForIdle()
        onNodeWithTag(PLACEHOLDER).assertIsDisplayed()
        onNodeWithTag(LIST).assertIsDisplayed()

        navigator.navigate(DetailRoute)
        waitForIdle()
        onNodeWithTag(PLACEHOLDER).assertDoesNotExist()
    }

    @Test
    fun aCompactWindowShowsNoPlaceholder() = runComposeUiTest {
        val navigator = show(widthDp = COMPACT_DP)
        navigator.goBack()
        waitForIdle()

        onNodeWithTag(LIST).assertIsDisplayed()
        onNodeWithTag(PLACEHOLDER).assertDoesNotExist()
    }

    @Test
    fun aListBesideTheDetailPaneKnowsItWithOrWithoutADetail() = runComposeUiTest {
        val navigator = show(widthDp = WIDE_DP)

        onNodeWithTag(LIST).assertTextEquals("beside: true")
        navigator.goBack()
        waitForIdle()
        onNodeWithTag(LIST).assertTextEquals("beside: true")
    }

    @Test
    fun aListInACompactWindowIsNotBesideADetail() = runComposeUiTest {
        val navigator = show(widthDp = COMPACT_DP)
        navigator.goBack()
        waitForIdle()

        onNodeWithTag(LIST).assertTextEquals("beside: false")
    }

    @Test
    fun aListInAMediumWindowIsNotBesideADetail() = runComposeUiTest {
        // One pane up to 839dp (DESIGN_SYSTEM.md section 10).
        val navigator = show(widthDp = MEDIUM_DP)
        navigator.goBack()
        waitForIdle()

        onNodeWithTag(LIST).assertTextEquals("beside: false")
    }

    @Test
    fun theDetailBesideTheListIsNotTheList() = runComposeUiTest {
        show(widthDp = WIDE_DP, detailReadsBeside = true)

        onNodeWithTag(DETAIL).assertTextEquals("beside: false")
    }

    /**
     * Check-in is a form (DS2; plan S5), drawn here as a tagged [AppModalForm] under the check-in entry's own metadata
     * (the blank check-in screen has nothing to measure): a sheet on the window's bottom edge filling its width at
     * Compact, a centred dialog 560dp wide above the bottom edge at Medium, and the same entry moves from the one to
     * the other.
     */
    @Test
    fun checkInIsASheetAtCompactAndACentredDialogAtMediumAndMovesBetweenThem() = runComposeUiTest {
        val width = mutableStateOf(COMPACT_DP)
        val navigator = showCheckIn(width)

        val window = windowBounds()
        val sheet = boundsOf(FORM)
        assertEquals(window.bottom, sheet.bottom, "The sheet rests on the window's bottom edge")
        assertEquals(minOf(window.width.value, SHEET_MAX_DP), sheet.width.value, "The sheet fills its window")
        onNodeWithTag(SCREEN).assertIsDisplayed()

        width.value = MEDIUM_DP
        waitUntil(timeoutMillis = SETTLE_MILLIS) { boundsOf(FORM).width.value == MAX_DIALOG_DP }
        waitForIdle()
        val dialog = boundsOf(FORM)
        val dialogWindow = windowBounds()
        assertEquals(MAX_DIALOG_DP, dialog.width.value, "The dialog is 560dp wide")
        assertEquals(
            (dialogWindow.left + dialogWindow.right).value / 2,
            (dialog.left + dialog.right).value / 2,
            "Centred across",
        )
        assertTrue(dialog.bottom < dialogWindow.bottom, "Not on the bottom edge: a dialog, not the sheet")
        assertEquals(1, onAllNodes(isDialog()).fetchSemanticsNodes().size, "Moved, not duplicated")
        assertIs<CheckInRoute>(navigator.backStack.last(), "Still open")
    }

    /**
     * At Expanded the form is a 400dp pane on the trailing side, beside the screen (which ends 16dp before it), so no
     * window opens; a size-class change while it is open re-hosts the same entry, back into a sheet at Compact.
     */
    @Test
    fun checkInIsAPaneAtExpandedAndMovesToASheetWhenTheWindowNarrows() = runComposeUiTest {
        val width = mutableStateOf(WIDE_DP)
        val navigator = showCheckIn(width)

        onAllNodes(isDialog()).assertCountEquals(0)
        assertEquals(PANE_SCREEN_RIGHT, boundsOf(SCREEN).right.value, "The screen ends 16dp before the 400dp pane")
        assertEquals(PANE_WIDTH, boundsOf(FORM).width.value, "The pane is 400dp wide")
        assertEquals((WIDE_DP - PANE_MARGIN), boundsOf(FORM).right.value, "On the trailing side")

        width.value = COMPACT_DP
        waitUntil(timeoutMillis = SETTLE_MILLIS) { onAllNodes(isDialog()).fetchSemanticsNodes().size == 1 }
        waitForIdle()
        val sheet = boundsOf(FORM)
        assertEquals(1, onAllNodes(isDialog()).fetchSemanticsNodes().size, "Exactly one window, the sheet")
        assertEquals(windowBounds().bottom, sheet.bottom, "On the window's bottom edge")
        assertEquals(minOf(windowBounds().width.value, SHEET_MAX_DP), sheet.width.value, "The sheet fills its window")
        assertIs<CheckInRoute>(navigator.backStack.last(), "Still open")
    }

    /** What the scenes read: the entry's role is the form's. */
    @Test
    fun checkInsEntryIsMarkedAsAForm() {
        val provider = entryProvider<NavKey> { checkInEntries() }

        assertEquals(AppModalRole.form(), provider(CheckInRoute()).metadata)
    }

    private fun ComposeUiTest.showCheckIn(widthDp: MutableState<Int>): TwoRouteNavigator {
        val navigator = TwoRouteNavigator(top = CheckInRoute())
        val owner = object : ViewModelStoreOwner {
            override val viewModelStore = ViewModelStore()
        }
        val formMetadata = entryProvider<NavKey> { checkInEntries() }(CheckInRoute()).metadata
        setContent {
            val window = FixedWindow(widthDp.value, density.density)
            CompositionLocalProvider(LocalViewModelStoreOwner provides owner, LocalWindowInfo provides window) {
                AppTheme(darkTheme = false, reducedMotion = true) {
                    AppWindowSizeProvider(currentAppWindowSize()) {
                        Box(
                            Modifier
                                .wrapContentSize(Alignment.TopStart, unbounded = true)
                                .size(Dp(widthDp.value.toFloat()), Dp(HEIGHT_DP.toFloat())),
                        ) {
                            AppNavHost(navigator = navigator, goBackFrom = navigator::goBackFrom) {
                                entry<ListRoute> { Box(Modifier.fillMaxSize().testTag(SCREEN)) }
                                entry<CheckInRoute>(metadata = formMetadata) {
                                    AppModalForm(
                                        title = "Check-in",
                                        close = AppModalClose("Close") { navigator.goBack() },
                                        footer = { BasicText("footer") },
                                        modifier = Modifier.testTag(FORM),
                                    ) { BasicText("body") }
                                }
                            }
                        }
                    }
                }
            }
        }
        waitForIdle()
        return navigator
    }

    private fun ComposeUiTest.boundsOf(tag: String): DpRect =
        onNodeWithTag(tag, useUnmergedTree = true).getUnclippedBoundsInRoot()

    private fun ComposeUiTest.windowBounds(): DpRect = onNode(isDialog()).getUnclippedBoundsInRoot()

    private fun ComposeUiTest.show(widthDp: Int, detailReadsBeside: Boolean = false): TwoRouteNavigator {
        val navigator = TwoRouteNavigator()
        val owner = object : ViewModelStoreOwner {
            override val viewModelStore = ViewModelStore()
        }
        val window = FixedWindow(widthDp, density.density)
        setContent {
            CompositionLocalProvider(LocalViewModelStoreOwner provides owner, LocalWindowInfo provides window) {
                AppWindowSizeProvider(currentAppWindowSize()) {
                    AppNavHost(navigator = navigator, goBackFrom = navigator::goBackFrom) {
                        val placeholder = AppPaneRole.list { BasicText("Pick an item", Modifier.testTag(PLACEHOLDER)) }
                        entry<ListRoute>(metadata = placeholder) {
                            BasicText("beside: ${isListBesideDetail()}", Modifier.testTag(LIST))
                        }
                        entry<DetailRoute>(metadata = AppPaneRole.detail()) {
                            val beside = "beside: ${isListBesideDetail()}"
                            BasicText(
                                if (detailReadsBeside) beside else AppTheme.windowSize.name,
                                Modifier.testTag(DETAIL),
                            )
                        }
                    }
                }
            }
        }
        return navigator
    }

    private companion object {
        const val SCREEN = "screen"
        const val FORM = "form"
        const val MAX_DIALOG_DP = 560f

        /** Material's sheet is at most 640dp wide; the test host's windows are 1024dp wide whatever width is set. */
        const val SHEET_MAX_DP = 640f
        const val PANE_WIDTH = 400f
        const val PANE_MARGIN = 32f
        const val PANE_SCREEN_RIGHT = 552f
        const val SETTLE_MILLIS = 5000L
        const val LIST = "list"
        const val DETAIL = "detail"
        const val PLACEHOLDER = "placeholder"
    }
}

private data object ListRoute : NavKey

private data object DetailRoute : NavKey

/** A list with its detail open on top. */
private class TwoRouteNavigator(top: NavKey = DetailRoute) : Navigator {
    private val stack = mutableStateListOf<NavKey>(ListRoute, top)

    override val backStack: List<NavKey> get() = stack

    override val canGoBack: Boolean get() = stack.size > 1

    override fun navigate(route: NavKey) {
        stack += route
    }

    override fun goBack() {
        if (canGoBack) stack.removeAt(stack.lastIndex)
    }

    override fun snapshot(): NavigationSnapshot = NavigationSnapshot(listOf(stack.toList()))

    override fun restore(snapshot: NavigationSnapshot) {
        stack.clear()
        stack.addAll(snapshot.stacks.flatten())
    }
}

/** A window of [widthDp] by [HEIGHT_DP], in pixels at the test's density. */
private class FixedWindow(widthDp: Int, density: Float) : WindowInfo {
    override val isWindowFocused: Boolean = true
    override val containerSize: IntSize = IntSize((widthDp * density).toInt(), (HEIGHT_DP * density).toInt())
}
