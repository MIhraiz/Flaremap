package com.raddware.flaremap

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.WindowInfo
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.IntSize
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.navigation3.runtime.NavKey
import androidx.navigationevent.DirectNavigationEventInput
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.designsystem.AppWindowSizeProvider
import com.raddware.flaremap.core.designsystem.currentAppWindowSize
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.navigation.NavigationSnapshot
import com.raddware.flaremap.feature.illnesses.api.AddIllnessRoute
import com.raddware.flaremap.feature.illnesses.api.IllnessEditorRoute
import com.raddware.flaremap.feature.illnesses.api.IllnessesRoute
import com.raddware.flaremap.feature.illnesses.impl.illnessesStrings
import org.koin.core.Koin
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

private const val WINDOW_HEIGHT_DP = 800
private const val HIVES = "Hives"

/** A width of each window size class (`DESIGN_SYSTEM.md` section 10). */
private val WidthsDp = listOf(400, 700, 1000, 1300)

/**
 * The illness editor on the app's own host and entries, opened from the templates (owner, 2026-12-19, S850): a full
 * screen at every window size, where every back reaches its own Back intent (MVI-11, NAV-06).
 */
@OptIn(ExperimentalTestApi::class)
class IllnessEditorFlowTest {
    private lateinit var koin: Koin
    private val strings = illnessesStrings(AppLanguage.English)
    private val editor = strings.editor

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
    fun theEditorIsAScreenAndNotAModalInACompactWindow() = runComposeUiTest { editorIsAScreen(WidthsDp[0]) }

    @Test
    fun theEditorIsAScreenAndNotAModalInAMediumWindow() = runComposeUiTest { editorIsAScreen(WidthsDp[1]) }

    @Test
    fun theEditorIsAScreenAndNotAPaneInAnExpandedWindow() = runComposeUiTest { editorIsAScreen(WidthsDp[2]) }

    @Test
    fun theEditorIsAScreenAndNotAPaneInALargeWindow() = runComposeUiTest { editorIsAScreen(WidthsDp[3]) }

    @Test
    fun theSystemBackAsksFirstAndDiscardReturnsToTheTemplates() = runComposeUiTest {
        openWithAName(WidthsDp[0])

        back.backCompleted()

        waitFor(editor.discardTitle)
        onNodeWithText(editor.discard).performClick()
        waitUntil { stack() == listOf(IllnessesRoute, AddIllnessRoute) }
    }

    /**
     * In a desktop window an Escape nothing used becomes this same back through Compose's own route (ADR 0004, "Escape
     * on one pane"); the test window has no such route, so a real Escape on the screen is not tested (`UNVERIFIED.md`).
     */
    @Test
    fun theSystemBackAsksFirstInAnExpandedWindowAndKeepEditingKeepsTheForm() = runComposeUiTest {
        openWithAName(WidthsDp[2])

        back.backCompleted()

        waitFor(editor.discardTitle)
        onNodeWithText(editor.keepEditing).performClick()
        waitUntil { onAllNodes(hasText(editor.discardTitle)).fetchSemanticsNodes().isEmpty() }
        nameField().assertTextContains(HIVES)
        assertEquals(listOf(IllnessesRoute, AddIllnessRoute, IllnessEditorRoute()), stack())
    }

    private fun ComposeUiTest.editorIsAScreen(width: Int) {
        open(width)

        onNodeWithText(editor.newTitle).assertIsDisplayed()
        onNode(isDialog()).assertDoesNotExist()
        onNodeWithText(strings.addIllness).assertDoesNotExist()
    }

    private fun ComposeUiTest.openWithAName(width: Int) {
        open(width)
        nameField().performTextReplacement(HIVES)
        waitUntil { onAllNodes(hasText(editor.save) and isEnabled()).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun ComposeUiTest.open(width: Int) {
        show(width, IllnessesRoute, AddIllnessRoute, IllnessEditorRoute())
        waitFor(editor.save)
    }

    private fun ComposeUiTest.nameField() = onNode(hasSetTextAction() and hasText(editor.nameLabel))

    private fun ComposeUiTest.waitFor(text: String) =
        waitUntil { onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty() }

    /** The shown stack above the start destination's. */
    private fun ComposeUiTest.stack(): List<NavKey> =
        runOnIdle { koin.get<AppNavigator>().backStack.toList().dropWhile { it != IllnessesRoute } }

    /** The app's host with all its entries over [stack], in a window [width] wide. */
    private fun ComposeUiTest.show(width: Int, vararg stack: NavKey) {
        val navigator = koin.get<AppNavigator>()
        navigator.restore(NavigationSnapshot(listOf(stack.toList())))
        val owner = object : ViewModelStoreOwner {
            override val viewModelStore = viewModels
        }
        val window = FlowTestWindow(width, density.density)
        setContent {
            val dispatcher = LocalNavigationEventDispatcherOwner.current?.navigationEventDispatcher
            DisposableEffect(dispatcher) {
                dispatcher?.addInput(back)
                onDispose { dispatcher?.removeInput(back) }
            }
            CompositionLocalProvider(LocalViewModelStoreOwner provides owner, LocalWindowInfo provides window) {
                AppTheme(darkTheme = false, reducedMotion = true) {
                    AppWindowSizeProvider(currentAppWindowSize()) {
                        AppNavHost(navigator = navigator, goBackFrom = navigator::goBackFrom, entries = appEntries)
                    }
                }
            }
        }
        waitForIdle()
    }
}

/** A window [widthDp] wide, in pixels at the test's density. */
private class FlowTestWindow(widthDp: Int, density: Float) : WindowInfo {
    override val isWindowFocused: Boolean = true
    override val containerSize: IntSize = IntSize((widthDp * density).toInt(), (WINDOW_HEIGHT_DP * density).toInt())
}
