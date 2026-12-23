package com.raddware.flaremap

import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.WindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.IntSize
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import androidx.navigationevent.DirectNavigationEventInput
import androidx.navigationevent.NavigationEvent
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import com.raddware.flaremap.core.designsystem.AppModalRole
import com.raddware.flaremap.core.navigation.EditorDraft
import com.raddware.flaremap.core.navigation.EditorDrafts
import com.raddware.flaremap.core.navigation.NavigationSnapshot
import com.raddware.flaremap.core.toast.Toast
import com.raddware.flaremap.core.toast.Toaster
import com.raddware.flaremap.feature.checkin.api.CheckInRoute
import com.raddware.flaremap.feature.illnesses.api.IllnessEditorRoute
import com.raddware.flaremap.feature.illnesses.api.IllnessesRoute
import com.raddware.flaremap.feature.illnesses.api.MetricEditorRoute
import com.raddware.flaremap.feature.insights.api.InsightsRoute
import com.raddware.flaremap.feature.today.api.TodayRoute
import org.koin.core.Koin
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

private const val COMPACT = 400
private const val MEDIUM = 700
private const val EXPANDED = 1000
private const val HEIGHT = 800
private const val WAIT = 10_000L
private const val HALF = 0.5f

/**
 * "Discard changes?" on the whole root (owner, 2026-12-20, S995): above whatever is open, with "Keep editing" changing
 * nothing. The screens are stand-ins with the app's routes and roles, and the editor's draft is the test's.
 */
@OptIn(ExperimentalTestApi::class)
class DiscardQuestionTest {
    private lateinit var koin: Koin
    private val strings = EnglishShellStrings
    private val back = DirectNavigationEventInput()
    private var draft = EditorDraft.Changed

    /** Changing it composes the root anew, as a recreated activity does. */
    private var generation by mutableIntStateOf(0)

    /** The window's width in dp. */
    private var windowWidth by mutableIntStateOf(0)

    private val navigator get() = koin.get<AppNavigator>()

    @BeforeTest
    fun start() {
        koin = startTestApp()
    }

    @AfterTest
    fun stop() {
        stopTestApp()
    }

    private val entries: EntryProviderScope<NavKey>.() -> Unit = {
        entry<TodayRoute> { BasicText("t", Modifier.testTag(TODAY)) }
        entry<InsightsRoute> { BasicText("s", Modifier.testTag(INSIGHTS)) }
        entry<IllnessesRoute> { BasicText("l") }
        entry<IllnessEditorRoute> { BasicText("e", Modifier.testTag(EDITOR)) }
        entry<CheckInRoute>(metadata = AppModalRole.form()) { BasicText("c", Modifier.testTag(COVER)) }
        entry<MetricEditorRoute>(metadata = AppModalRole.dialog()) { BasicText("m", Modifier.testTag(COVER)) }
    }

    /** The app's root over the Illnesses list, a changed editor and [above], with a person, so the app starts. */
    private fun withRoot(width: Int, vararg above: NavKey, block: ComposeUiTest.() -> Unit) = runComposeUiTest {
        koin.seedPerson()
        koin = restartTestApp()
        windowWidth = width
        val editor = IllnessEditorRoute()
        navigator.restore(NavigationSnapshot(listOf(listOf(IllnessesRoute, editor) + above)))
        koin.get<EditorDrafts>().register(editor) { draft }
        val owner = object : ViewModelStoreOwner {
            override val viewModelStore = ViewModelStore()
        }
        setContent {
            val dispatcher = LocalNavigationEventDispatcherOwner.current?.navigationEventDispatcher
            DisposableEffect(dispatcher) {
                dispatcher?.addInput(back)
                onDispose { dispatcher?.removeInput(back) }
            }
            val window = object : WindowInfo {
                override val isWindowFocused: Boolean = true
                override val containerSize =
                    IntSize((windowWidth * density.density).toInt(), (HEIGHT * density.density).toInt())
            }
            CompositionLocalProvider(LocalViewModelStoreOwner provides owner, LocalWindowInfo provides window) {
                key(generation) { AppRoot(entries) }
            }
        }
        // The first frame waits for the start-up read of the settings and of the start.
        waitUntil(timeoutMillis = WAIT) { koin.isAppShown() }
        // The shell acts on a pick only once it has seen the destination.
        waitUntil(timeoutMillis = WAIT) { koin.get<ShellStore>().state.value.destination != null }
        block()
    }

    /**
     * On the main thread, which takes the Store's intents. The test's own thread reads only
     * [AppNavigator.backStackFlow]: the navigator changes its live list on the main thread, and a read from here could
     * see it half changed.
     */
    private fun ComposeUiTest.goToToday() = runOnUiThread {
        koin.get<ShellStore>().dispatch(ShellIntent.SelectDestination(ShellDestination.Today))
    }

    private val question = isDialog() and hasAnyDescendant(hasText(strings.discardTitle))

    private fun ComposeUiTest.untilAsked() =
        waitUntil(timeoutMillis = WAIT) { onAllNodes(question).fetchSemanticsNodes().isNotEmpty() }

    private fun ComposeUiTest.untilNotAsked() =
        waitUntil(timeoutMillis = WAIT) { onAllNodes(question).fetchSemanticsNodes().isEmpty() }

    /** The question over [cover]: "Keep editing" leaves everything, "Discard" goes to Today. */
    private fun asksOver(width: Int, cover: NavKey) = withRoot(width, cover) {
        onNodeWithTag(COVER).assertIsDisplayed()
        val before = navigator.backStackFlow.value

        goToToday()
        untilAsked()
        onNodeWithText(strings.discardBody).assertIsDisplayed()
        onNodeWithText(strings.keepEditing).performClick()
        untilNotAsked()
        assertEquals(before, navigator.backStackFlow.value)
        onNodeWithTag(COVER).assertIsDisplayed()

        goToToday()
        untilAsked()
        onNodeWithText(strings.discard).performClick()
        waitUntil(timeoutMillis = WAIT) { navigator.backStackFlow.value == listOf<NavKey>(TodayRoute) }
        untilNotAsked()
    }

    @Test
    fun itOpensOverTheCheckInsSheet() = asksOver(COMPACT, CheckInRoute())

    @Test
    fun itOpensOverTheCheckInsDialog() = asksOver(MEDIUM, CheckInRoute())

    @Test
    fun itOpensOverTheCheckInsPane() = asksOver(EXPANDED, CheckInRoute())

    @Test
    fun itOpensOverTheMetricEditorsSheet() = asksOver(COMPACT, MetricEditorRoute("r"))

    @Test
    fun itOpensOverTheMetricEditorsDialog() = asksOver(EXPANDED, MetricEditorRoute("r"))

    /** The question, not what it covers, gets the tap: the tap outside is on both dialogs. */
    @Test
    fun itTakesTheTapOutsideAndKeepsWhatItCovers() = withRoot(MEDIUM, CheckInRoute()) {
        val before = navigator.backStackFlow.value
        goToToday()
        untilAsked()

        onNode(question).performTouchInput { click(Offset(4f, 4f)) }

        untilNotAsked()
        assertEquals(before, navigator.backStackFlow.value)
    }

    /** Escape, which reaches a dialog as the window's back, means "Keep editing", for the question alone. */
    @Test
    fun itHasTheFocusAndEscapeMeansKeepEditing() = withRoot(MEDIUM, CheckInRoute()) {
        val before = navigator.backStackFlow.value
        goToToday()
        untilAsked()
        waitForIdle()
        onAllNodes(isFocused() and !hasAnyAncestor(question)).assertCountEquals(0)

        back.backCompleted()

        untilNotAsked()
        assertEquals(before, navigator.backStackFlow.value)
    }

    /** Enter or Space at once, on what has the focus as it opens, never discards: its first focus is not "Discard". */
    @Test
    fun enterOrSpaceAtOnceNeverDiscards() = withRoot(MEDIUM, CheckInRoute()) {
        val before = navigator.backStackFlow.value
        for (key in listOf(Key.Enter, Key.Spacebar)) {
            goToToday()
            untilAsked()
            waitForIdle()

            onNode(question).performKeyInput { pressKey(key) }
            waitForIdle()

            assertEquals(before, navigator.backStackFlow.value, "After $key")
            val stillAsked = onAllNodes(question).fetchSemanticsNodes().isNotEmpty()
            if (stillAsked) onNodeWithText(strings.keepEditing).performClick()
            untilNotAsked()
        }
    }

    /**
     * A toast is drawn above the question too, by the question: a toast is under the window's dialogs without it, and
     * only one copy of it is in the semantics tree (ADR 0011).
     */
    @Test
    fun aToastIsDrawnAboveIt() = withRoot(COMPACT) {
        goToToday()
        untilAsked()

        koin.get<Toaster>().show(Toast.Info(ShellMessage.PressBackAgainToExit))

        val above = hasText(strings.exitHint) and hasAnyAncestor(isPopup())
        waitUntil(timeoutMillis = WAIT) { onAllNodes(above).fetchSemanticsNodes().isNotEmpty() }
        onAllNodes(hasText(strings.exitHint)).assertCountEquals(1)
    }

    /** From Insights it is asked right there (S995), and "Keep editing" stays there. */
    @Test
    fun fromInsightsItOpensOverInsights() = withRoot(EXPANDED) {
        navigator.switchTo(InsightsRoute)
        waitUntil(timeoutMillis = WAIT) { onAllNodesWithTag(INSIGHTS).fetchSemanticsNodes().isNotEmpty() }

        goToToday()
        untilAsked()
        onNodeWithTag(INSIGHTS).assertExists()
        onNodeWithTag(EDITOR).assertDoesNotExist()
        onNodeWithText(strings.keepEditing).performClick()

        untilNotAsked()
        assertEquals(InsightsRoute, navigator.activeDestination.value)
    }

    @Test
    fun itIsStillThereAndWorksAfterTheRootIsRecreated() = withRoot(COMPACT) {
        goToToday()
        untilAsked()

        generation++
        waitForIdle()

        untilAsked()
        onNodeWithText(strings.discard).performClick()
        waitUntil(timeoutMillis = WAIT) { navigator.backStackFlow.value == listOf<NavKey>(TodayRoute) }
    }

    /** Whatever order the recreated root composes the two in, the question is the one that gets the tap. */
    @Test
    fun afterTheRootIsRecreatedItIsStillOverTheCheckIn() {
        for (width in listOf(COMPACT, MEDIUM)) {
            withRoot(width, CheckInRoute()) {
                goToToday()
                untilAsked()

                generation++
                waitForIdle()
                untilAsked()
                waitUntil(timeoutMillis = WAIT) { onAllNodesWithTag(COVER).fetchSemanticsNodes().isNotEmpty() }
                waitForIdle()

                onNodeWithText(strings.discard).performClick()
                waitUntil(timeoutMillis = WAIT) { navigator.backStackFlow.value == listOf<NavKey>(TodayRoute) }
            }
            stopTestApp()
            koin = startTestApp()
        }
    }

    /** A resize that turns the check-in's sheet into a dialog opens it anew, after the question. */
    @Test
    fun afterAResizeItIsStillOverTheCheckIn() = withRoot(COMPACT, CheckInRoute()) {
        goToToday()
        untilAsked()

        windowWidth = MEDIUM
        waitForIdle()
        untilAsked()

        onNodeWithText(strings.discard).performClick()
        waitUntil(timeoutMillis = WAIT) { navigator.backStackFlow.value == listOf<NavKey>(TodayRoute) }
    }

    // The back gesture from Insights to Today (S996)

    private fun ComposeUiTest.halfABackFromInsights() {
        navigator.switchTo(InsightsRoute)
        waitUntil(timeoutMillis = WAIT) { onAllNodesWithTag(INSIGHTS).fetchSemanticsNodes().isNotEmpty() }
        waitForIdle()
        back.backStarted(NavigationEvent(progress = 0f))
        waitForIdle()
        back.backProgressed(NavigationEvent(progress = HALF))
        waitForIdle()
    }

    @Test
    fun withChangesTheGestureShowsNoTodayAndAsksWhenItEnds() = withRoot(COMPACT) {
        halfABackFromInsights()
        onNodeWithTag(TODAY).assertDoesNotExist()

        back.backCompleted()

        untilAsked()
        onNodeWithTag(TODAY).assertDoesNotExist()
        assertEquals(InsightsRoute, navigator.activeDestination.value)
    }

    @Test
    fun withNothingToLoseTheGestureShowsTodayAndGoesThere() {
        draft = EditorDraft.Unchanged
        withRoot(COMPACT) {
            halfABackFromInsights()
            onNodeWithTag(TODAY).assertExists()

            back.backCompleted()

            waitUntil(timeoutMillis = WAIT) { navigator.backStackFlow.value == listOf<NavKey>(TodayRoute) }
            onAllNodes(question).assertCountEquals(0)
        }
    }

    private companion object {
        const val TODAY = "today"
        const val INSIGHTS = "insights"
        const val EDITOR = "editor"
        const val COVER = "cover"
    }
}
