package com.raddware.flaremap

import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.WindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.IntSize
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import androidx.navigationevent.DirectNavigationEventInput
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.people.Person
import com.raddware.flaremap.core.data.people.PersonDetails
import com.raddware.flaremap.core.data.people.PersonRepository
import com.raddware.flaremap.core.data.people.Relation
import com.raddware.flaremap.core.designsystem.AppBackInterceptor
import com.raddware.flaremap.core.designsystem.AppModalClose
import com.raddware.flaremap.core.designsystem.AppModalForm
import com.raddware.flaremap.core.designsystem.AppModalRole
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.designsystem.AppWindowSizeProvider
import com.raddware.flaremap.core.designsystem.currentAppWindowSize
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import com.raddware.flaremap.core.navigation.NavigationSnapshot
import com.raddware.flaremap.feature.people.api.PeopleNavigation
import com.raddware.flaremap.feature.people.api.PeopleRoute
import com.raddware.flaremap.feature.people.api.PersonEditorRoute
import com.raddware.flaremap.feature.people.impl.peopleEntries
import com.raddware.flaremap.feature.people.impl.peopleStrings
import com.raddware.flaremap.feature.today.impl.todayEntries
import kotlinx.coroutines.flow.first
import org.koin.core.Koin
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

private const val COMPACT_WIDTH_DP = 400
private const val MEDIUM_WIDTH_DP = 700
private const val EXPANDED_WIDTH_DP = 1000
private const val WINDOW_HEIGHT_DP = 800

/**
 * Every back reaches the editor's own Back intent in each container (P1 plan, section 7.7, people row 2; MVI-11): the
 * system's, Escape, a tap on the scrim and dragging the sheet. With typed changes the editor asks "Discard changes?"
 * first and stays open, in the sheet, the dialog and the pane, on the app's own host.
 */
class PersonEditorBackTest {
    private lateinit var koin: Koin
    private val strings = peopleStrings(AppLanguage.English)

    /** The entries' ViewModels, cleared after each test so no Store outlives it. */
    private val viewModels = ViewModelStore()

    /** The platform's back, as the window's back input sends it. */
    private val back = DirectNavigationEventInput()

    @BeforeTest
    fun start() {
        koin = startTestApp()
    }

    @AfterTest
    fun stop() {
        viewModels.clear()
        stopTestApp()
    }

    @Test
    fun theSystemBackAsksFirstInTheSheet() = runComposeUiTest { systemBackAsks(COMPACT_WIDTH_DP) }

    @Test
    fun theSystemBackAsksFirstInTheDialog() = runComposeUiTest { systemBackAsks(MEDIUM_WIDTH_DP) }

    @Test
    fun theSystemBackAsksFirstInThePane() = runComposeUiTest { systemBackAsks(EXPANDED_WIDTH_DP) }

    @Test
    fun escapeAsksFirstInTheSheet() = runComposeUiTest { escapeAsks(COMPACT_WIDTH_DP) }

    @Test
    fun escapeAsksFirstInTheDialog() = runComposeUiTest { escapeAsks(MEDIUM_WIDTH_DP) }

    @Test
    fun escapeAsksFirstInThePane() = runComposeUiTest { escapeAsks(EXPANDED_WIDTH_DP) }

    @Test
    fun aTapOnTheSheetsScrimAsksFirst() = runComposeUiTest {
        openWithChanges(COMPACT_WIDTH_DP)

        onNode(isDialog()).performTouchInput { click(Offset(8f, 8f)) }

        assertAskedAndStillOpen()
    }

    @Test
    fun aTapOutsideTheDialogAsksFirst() = runComposeUiTest {
        openWithChanges(MEDIUM_WIDTH_DP)

        onNode(isDialog()).performTouchInput { click(Offset(4f, 4f)) }

        assertAskedAndStillOpen()
    }

    @Test
    fun draggingTheSheetDownAsksFirst() = runComposeUiTest {
        openWithChanges(COMPACT_WIDTH_DP)

        onNode(hasText(strings.save)).performTouchInput { swipeDown() }

        assertAskedAndStillOpen()
    }

    /** With nothing changed, the same back closes the editor at once. */
    @Test
    fun backWithNothingChangedClosesTheEditor() = runComposeUiTest {
        seed(SAM)
        show(COMPACT_WIDTH_DP, PeopleRoute, PersonEditorRoute())
        waitUntil { onAllNodes(hasText(strings.save)).fetchSemanticsNodes().isNotEmpty() }

        back.backCompleted()

        waitUntil { onAllNodes(hasText(strings.save)).fetchSemanticsNodes().isEmpty() }
        onNodeWithText(strings.discardTitle).assertDoesNotExist()
    }

    /** NAV-06: a drag of an unchanged editor closes it and only it, however often the sheet settles. */
    @Test
    fun draggingAnUnchangedEditorDownLeavesExactlyTheList() = runComposeUiTest {
        seed(SAM)
        show(COMPACT_WIDTH_DP, PeopleRoute, PersonEditorRoute())
        waitUntil { onAllNodes(hasText(strings.save)).fetchSemanticsNodes().isNotEmpty() }

        onNode(hasText(strings.save)).performTouchInput { swipeDown() }
        waitForIdle()

        assertEquals(listOf(StartRoute, PeopleRoute), runOnIdle { koin.get<AppNavigator>().backStack.toList() })
    }

    /**
     * NAV-06: an editor whose interceptor is forced on and that leaves on every ask. However often a drag asks, only
     * the editor leaves. On the desktop this drag asks once (counted while writing it), so it does not reach two asks
     * before the pop runs; the navigator's guard for that case is shown by `AppNavigatorTest` and
     * `AppPeopleNavigationTest`.
     */
    @Test
    fun anEditorThatLeavesOnEveryAskOfADragLeavesExactlyTheList() = runComposeUiTest {
        show(COMPACT_WIDTH_DP, PeopleRoute, PersonEditorRoute()) {
            todayEntries()
            entry<PeopleRoute> { BasicText("people") }
            entry<PersonEditorRoute>(metadata = AppModalRole.form()) { route ->
                LeavingEditor(route, koin.get<AppPeopleNavigation>())
            }
        }

        onNodeWithTag(LEAVING_EDITOR).performTouchInput { swipeDown() }
        waitForIdle()

        assertEquals(listOf(StartRoute, PeopleRoute), runOnIdle { koin.get<AppNavigator>().backStack.toList() })
    }

    /** "Keep editing" keeps the form with what was typed; "Discard" closes it. */
    @Test
    fun keepEditingKeepsTheTypedNameAndDiscardClosesTheEditor() = runComposeUiTest {
        openWithChanges(COMPACT_WIDTH_DP)
        back.backCompleted()
        waitUntil { onAllNodes(hasText(strings.discardTitle)).fetchSemanticsNodes().isNotEmpty() }

        onNodeWithText(strings.keepEditing).performClick()
        waitUntil { onAllNodes(hasText(strings.discardTitle)).fetchSemanticsNodes().isEmpty() }
        onNode(hasSetTextAction()).assertTextContains(RAMI)

        back.backCompleted()
        waitUntil { onAllNodes(hasText(strings.discardTitle)).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithText(strings.discard).performClick()

        waitUntil { onAllNodes(hasText(strings.save)).fetchSemanticsNodes().isEmpty() }
        assertEquals(listOf(SAM), people().map { it.name })
    }

    private suspend fun ComposeUiTest.openWithChanges(width: Int) {
        seed(SAM)
        show(width, PeopleRoute, PersonEditorRoute())
        waitUntil { onAllNodes(hasText(strings.save)).fetchSemanticsNodes().isNotEmpty() }
        onNode(hasSetTextAction()).performTextReplacement(RAMI)
        waitUntil { enabled(strings.save) }
    }

    private suspend fun ComposeUiTest.systemBackAsks(width: Int) {
        openWithChanges(width)

        back.backCompleted()

        assertAskedAndStillOpen()
    }

    private suspend fun ComposeUiTest.escapeAsks(width: Int) {
        openWithChanges(width)

        onNode(hasSetTextAction()).requestFocus().performKeyInput { pressKey(Key.Escape) }

        assertAskedAndStillOpen()
    }

    private fun ComposeUiTest.assertAskedAndStillOpen() {
        waitUntil { onAllNodes(hasText(strings.discardTitle)).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithText(strings.discardTitle).assertIsDisplayed()
        onNode(hasSetTextAction()).assertTextContains(RAMI)
    }

    private fun ComposeUiTest.enabled(text: String): Boolean =
        onAllNodes(hasText(text) and isEnabled()).fetchSemanticsNodes().isNotEmpty()

    private suspend fun people(): List<Person> =
        assertIs<Outcome.Success<List<Person>>>(koin.get<PersonRepository>().observeVisible().first()).value

    private suspend fun seed(name: String): Person {
        val details = PersonDetails(name, Accent.Blue, IdentityShape.Square, Relation.CaredFor)
        return assertIs<Outcome.Success<Person>>(koin.get<PersonRepository>().create(details)).value
    }

    /** The app's host with the people entries, or [entries], over [stack], in a window [width] wide. */
    private fun ComposeUiTest.show(
        width: Int,
        vararg stack: NavKey,
        entries: EntryProviderScope<NavKey>.() -> Unit = {
            // The start destination's stack stays below the restored one (`AppNavigator.restore`).
            todayEntries()
            peopleEntries()
        },
    ) {
        val navigator = koin.get<AppNavigator>()
        navigator.restore(NavigationSnapshot(listOf(stack.toList())))
        val owner = object : ViewModelStoreOwner {
            override val viewModelStore = viewModels
        }
        val window = BackTestWindow(width, density.density)
        setContent {
            val dispatcher = LocalNavigationEventDispatcherOwner.current?.navigationEventDispatcher
            DisposableEffect(dispatcher) {
                dispatcher?.addInput(back)
                onDispose { dispatcher?.removeInput(back) }
            }
            CompositionLocalProvider(LocalViewModelStoreOwner provides owner, LocalWindowInfo provides window) {
                AppTheme(darkTheme = false, reducedMotion = true) {
                    AppWindowSizeProvider(currentAppWindowSize()) {
                        AppNavHost(navigator = navigator, goBackFrom = navigator::goBackFrom, entries = entries)
                    }
                }
            }
        }
        waitForIdle()
    }

    private companion object {
        const val SAM = "Sam"
        const val NOOR = "Noor"
        const val RAMI = "Rami"
    }
}

/** A window [widthDp] wide, in pixels at the test's density. */
private class BackTestWindow(widthDp: Int, density: Float) : WindowInfo {
    override val isWindowFocused: Boolean = true
    override val containerSize: IntSize = IntSize((widthDp * density).toInt(), (WINDOW_HEIGHT_DP * density).toInt())
}

private const val LEAVING_EDITOR = "leaving-editor"

/** A form that always intercepts and, asked, closes the editor through the app's people navigation. */
@Composable
private fun LeavingEditor(route: PersonEditorRoute, navigation: PeopleNavigation) {
    AppBackInterceptor(enabled = true, onBack = { navigation.closeEditor(route.opening) })
    AppModalForm(
        title = "Editor",
        close = AppModalClose("Close", onClick = { navigation.closeEditor(route.opening) }),
        footer = { BasicText("footer") },
        modifier = Modifier.testTag(LEAVING_EDITOR),
    ) {
        BasicText("body")
    }
}
