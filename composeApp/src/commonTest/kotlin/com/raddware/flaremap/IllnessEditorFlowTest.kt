package com.raddware.flaremap

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.WindowInfo
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.IntSize
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.navigation3.runtime.NavKey
import androidx.navigationevent.DirectNavigationEventInput
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.illnesses.Illness
import com.raddware.flaremap.core.data.illnesses.IllnessDetails
import com.raddware.flaremap.core.data.illnesses.IllnessRepository
import com.raddware.flaremap.core.data.illnesses.MetricSave
import com.raddware.flaremap.core.data.people.ActivePerson
import com.raddware.flaremap.core.data.people.Person
import com.raddware.flaremap.core.data.people.PersonDetails
import com.raddware.flaremap.core.data.people.PersonRepository
import com.raddware.flaremap.core.data.people.Relation
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.designsystem.AppWindowSizeProvider
import com.raddware.flaremap.core.designsystem.currentAppWindowSize
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import com.raddware.flaremap.core.navigation.NavigationSnapshot
import com.raddware.flaremap.feature.illnesses.api.AddIllnessRoute
import com.raddware.flaremap.feature.illnesses.api.IllnessEditorRoute
import com.raddware.flaremap.feature.illnesses.api.IllnessesRoute
import com.raddware.flaremap.feature.illnesses.api.MetricEditorRoute
import com.raddware.flaremap.feature.illnesses.impl.illnessesStrings
import com.raddware.flaremap.feature.today.api.TodayRoute
import org.koin.core.Koin
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

private const val WINDOW_HEIGHT_DP = 800
private const val HIVES = "Hives"
private const val ITCH = "Itch"

/** A width of each window size class (`DESIGN_SYSTEM.md` section 10). */
private val WidthsDp = listOf(400, 700, 1000, 1300)

/**
 * The illness editor on the app's own host and entries, opened from the templates: a full screen in a compact or medium
 * window and beside the list in a wider one (owner, 2026-12-19, S850, S991), where every back reaches its own Back
 * intent (MVI-11, NAV-06). The metric editor opens over it as the only modal, a bottom sheet in a compact window and a
 * dialog in any other, and answers into its draft.
 */
@OptIn(ExperimentalTestApi::class)
class IllnessEditorFlowTest {
    private lateinit var koin: Koin
    private val strings = illnessesStrings(AppLanguage.English)
    private val editor = strings.editor
    private val metric = strings.metricEditor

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

    /** Owner, 2026-12-19 (S991): from 840dp the editor is beside the list. */
    @Test
    fun theEditorIsBesideTheListInAnExpandedWindow() = runComposeUiTest { editorIsAPane(WidthsDp[2]) }

    @Test
    fun theEditorIsBesideTheListInALargeWindow() = runComposeUiTest { editorIsAPane(WidthsDp[3]) }

    /** A saved illness opened from the list, with no templates under it. */
    @Test
    fun aSavedIllnessIsBesideTheListInAnExpandedWindow() = runComposeUiTest {
        val person = PersonDetails("Sam", Accent.Blue, IdentityShape.Square, Relation.Me)
        val sam = assertIs<Outcome.Success<Person>>(koin.get<PersonRepository>().create(person)).value
        koin.get<ActivePerson>().select(sam.id)
        val details = IllnessDetails(HIVES, Accent.Olive, IdentityShape.Arch)
        val created = koin.get<IllnessRepository>().create(sam.id, details)
        val saved = assertIs<Outcome.Success<MetricSave<Illness>>>(created).value
        val hives = assertIs<MetricSave.Saved<Illness>>(saved).value

        show(WidthsDp[2], IllnessesRoute, IllnessEditorRoute(illnessId = hives.id))
        waitFor(editor.save)

        onNodeWithText(editor.editTitle).assertIsDisplayed()
        onNode(isDialog()).assertDoesNotExist()
        onNodeWithText(strings.title).assertIsDisplayed()
        nameField().assertTextContains(HIVES)
    }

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

    // What the app is told of the draft (ADR 0004, amendment of 2026-12-20)

    /** A letter still in the field's pause counts (S999), and deleting it again leaves nothing to ask about. */
    @Test
    fun typingThatIsNotInStateYetIsAskedAbout() = runComposeUiTest {
        open(WidthsDp[0])
        val shell = koin.get<ShellStore>()
        waitUntil { shell.state.value.destination != null }
        mainClock.autoAdvance = false

        nameField().performTextReplacement(HIVES)
        runOnUiThread { shell.dispatch(ShellIntent.SelectDestination(ShellDestination.Today)) }

        waitUntil {
            mainClock.advanceTimeByFrame()
            shell.state.value.asksToDiscard
        }
        assertEquals(editorOnTop, stack())
    }

    @Test
    fun typingThatWasDeletedAgainIsNotAskedAbout() = runComposeUiTest {
        openWithAName(WidthsDp[0])
        nameField().performTextReplacement("")
        val navigator = koin.get<AppNavigator>()

        // Until the field's pause has ended and State has the empty name, it would still ask.
        waitUntil {
            navigator.switchTo(TodayRoute)
            navigator.backStackFlow.value == listOf<NavKey>(TodayRoute)
        }
    }

    // The metric editor over the illness editor (S850)

    @Test
    fun theMetricEditorIsTheOnlyModalInACompactWindow() = runComposeUiTest { metricEditorIsTheOnlyModal(WidthsDp[0]) }

    @Test
    fun theMetricEditorIsTheOnlyModalInAMediumWindow() = runComposeUiTest { metricEditorIsTheOnlyModal(WidthsDp[1]) }

    @Test
    fun theMetricEditorIsTheOnlyModalInAnExpandedWindow() = runComposeUiTest { metricEditorIsTheOnlyModal(WidthsDp[2]) }

    @Test
    fun aSavedMetricIsInTheDraftAndCanBeEditedAndRemoved() = runComposeUiTest {
        openAMetricNamed(ITCH, WidthsDp[0])
        onNodeWithText(metric.newTitle).assertExists()
        saveMetric()

        waitFor(ITCH)
        assertEquals(editorOnTop, stack())

        onNodeWithText(ITCH).performScrollTo().performClick()
        waitFor(metric.editTitle)
        onNodeWithText(metric.removeMetric).performScrollTo().performClick()
        waitFor(metric.removeTitle(ITCH))
        onNodeWithText(metric.remove).performClick()

        waitUntil { stack() == editorOnTop && onAllNodes(hasText(ITCH)).fetchSemanticsNodes().isEmpty() }
    }

    /** Owner, 2026-12-19 (S856): the second metric of one name is refused in the form, against the unsaved draft. */
    @Test
    fun aNameTheDraftAlreadyHasIsRefused() = runComposeUiTest {
        openAMetricNamed(ITCH, WidthsDp[2])
        saveMetric()
        waitFor(ITCH)

        onNodeWithText(editor.addMetric).performScrollTo().performClick()
        waitFor(metric.newTitle)
        metricNameField().performTextReplacement(" itch")

        waitUntil {
            onAllNodes(hasText(metric.nameTaken, substring = true), useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        onNode(hasText(editor.save) and hasAnyAncestor(isDialog())).assertIsNotEnabled()
    }

    @Test
    fun theSystemBackAsksFirstInTheMetricSheet() = runComposeUiTest {
        metricBackAsks(WidthsDp[0]) { back.backCompleted() }
    }

    @Test
    fun theSystemBackAsksFirstInTheMetricDialog() = runComposeUiTest {
        metricBackAsks(WidthsDp[2]) { back.backCompleted() }
    }

    @Test
    fun escapeAsksFirstInTheMetricSheet() = runComposeUiTest { metricBackAsks(WidthsDp[0]) { escape() } }

    @Test
    fun escapeAsksFirstInTheMetricDialog() = runComposeUiTest { metricBackAsks(WidthsDp[2]) { escape() } }

    @Test
    fun aTapOutsideAsksFirstInTheMetricSheet() = runComposeUiTest {
        metricBackAsks(WidthsDp[0]) { onNode(isDialog()).performTouchInput { click(Offset(8f, 8f)) } }
    }

    @Test
    fun aTapOutsideAsksFirstInTheMetricDialog() = runComposeUiTest {
        metricBackAsks(WidthsDp[2]) { onNode(isDialog()).performTouchInput { click(Offset(4f, 4f)) } }
    }

    /** Owner, 2026-12-19 (S855): a route whose request is gone, as after the process ended. */
    @Test
    fun aMetricEditorWhoseRequestIsGoneSaysSoAndOkReturnsToTheIllnessEditor() = runComposeUiTest {
        show(WidthsDp[0], IllnessesRoute, AddIllnessRoute, IllnessEditorRoute(), MetricEditorRoute("gone"))
        waitFor(metric.requestLostTitle)

        onNodeWithText(metric.ok).performClick()

        waitUntil { stack() == editorOnTop }
        onNodeWithText(editor.save).assertIsDisplayed()
    }

    private val editorOnTop = listOf(IllnessesRoute, AddIllnessRoute, IllnessEditorRoute())

    private fun ComposeUiTest.metricEditorIsTheOnlyModal(width: Int) {
        openAMetricNamed(ITCH, width)

        onNode(isDialog()).assertExists()
        onNode(hasText(editor.newTitle) and !hasAnyAncestor(isDialog())).assertExists()
        onNode(hasText(metric.newTitle) and hasAnyAncestor(isDialog())).assertIsDisplayed()
    }

    /** With a typed name, [leave] asks first, "Keep editing" keeps it and "Discard" returns to the draft unchanged. */
    private fun ComposeUiTest.metricBackAsks(width: Int, leave: ComposeUiTest.() -> Unit) {
        openAMetricNamed(ITCH, width)

        leave()
        waitFor(metric.discardBody)
        onNodeWithText(editor.keepEditing).performClick()
        waitUntil { onAllNodes(hasText(metric.discardBody)).fetchSemanticsNodes().isEmpty() }
        metricNameField().assertTextContains(ITCH)

        leave()
        waitFor(metric.discardBody)
        onNodeWithText(editor.discard).performClick()
        waitUntil { stack() == editorOnTop && onAllNodes(hasText(ITCH)).fetchSemanticsNodes().isEmpty() }
    }

    private fun ComposeUiTest.escape() {
        metricNameField().requestFocus().performKeyInput { pressKey(Key.Escape) }
    }

    private fun ComposeUiTest.openAMetricNamed(name: String, width: Int) {
        open(width)
        onNodeWithText(editor.addMetric).performScrollTo().performClick()
        waitFor(metric.newTitle)
        metricNameField().performTextReplacement(name)
        waitUntil { onAllNodes(metricSave and isEnabled()).fetchSemanticsNodes().isNotEmpty() }
    }

    private val metricSave = hasText(editor.save) and hasAnyAncestor(isDialog())

    private fun ComposeUiTest.saveMetric() = onNode(metricSave).performClick()

    private fun ComposeUiTest.metricNameField() =
        onNode(hasSetTextAction() and hasText(editor.nameLabel) and hasAnyAncestor(isDialog()))

    private fun ComposeUiTest.editorIsAScreen(width: Int) {
        open(width)

        onNodeWithText(editor.newTitle).assertIsDisplayed()
        onNode(isDialog()).assertDoesNotExist()
        onNodeWithText(strings.title).assertDoesNotExist()
        onNodeWithText(strings.addIllness).assertDoesNotExist()
    }

    private fun ComposeUiTest.editorIsAPane(width: Int) {
        open(width)

        onNodeWithText(editor.newTitle).assertIsDisplayed()
        onNodeWithText(strings.title).assertIsDisplayed()
        onNode(isDialog()).assertDoesNotExist()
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
