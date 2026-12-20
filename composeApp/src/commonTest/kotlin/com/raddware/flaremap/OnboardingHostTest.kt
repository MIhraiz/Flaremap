package com.raddware.flaremap

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.LocalSaveableStateRegistry
import androidx.compose.runtime.saveable.SaveableStateRegistry
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavKey
import androidx.navigationevent.DirectNavigationEventInput
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.raddware.flaremap.core.designsystem.AppBackInterceptor
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.designsystem.AppWindowSizeProvider
import com.raddware.flaremap.core.designsystem.currentAppWindowSize
import com.raddware.flaremap.core.testing.RecordingLogger
import com.raddware.flaremap.feature.illnesses.api.IllnessesRoute
import com.raddware.flaremap.feature.onboarding.api.OnboardingRoute
import com.raddware.flaremap.feature.today.api.TodayRoute
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals

/**
 * ADR 0014, decision 4, on the app's own host and saving, with stand-in entries: onboarding shown alone, what leaves
 * with the other stacks, where Back goes and what a new process shows.
 */
class OnboardingHostTest {
    private val navigator = AppNavigator(ImmediateMainDispatchers)
    private val messages = mutableListOf<ShellMessage>()
    private val cleared = mutableListOf<String>()
    private val composed = mutableListOf<String>()
    private val input = DirectNavigationEventInput()
    private var made = 0
    private var reachedPlatform = 0
    private var stepsBack = 0

    @Test
    fun enteringOnboardingTakesEveryOtherEntryWithItsViewModel() = runComposeUiTest {
        show()
        navigator.navigate(TestDetailRoute(itemId = "1"))
        waitForIdle()
        navigator.switchTo(IllnessesRoute)
        waitForIdle()

        navigator.enterOnboarding()

        onNodeWithTag(ONBOARDING).assertTextEquals("run 1: 0")
        onNodeWithTag(TODAY).assertDoesNotExist()
        onNodeWithTag(ILLNESSES).assertDoesNotExist()
        runOnIdle { assertEquals(setOf("today", "detail", "illnesses"), cleared.toSet()) }
    }

    /** The host keeps one saved state per entry; Today's must not outlive the stack it was in. */
    @Test
    fun todayAfterOnboardingStartsWithNothingOfTheOldToday() = runComposeUiTest {
        show()
        onNodeWithTag(TODAY).performClick().assertTextEquals("today: 1")

        navigator.enterOnboarding()
        onNodeWithTag(TODAY).assertDoesNotExist()
        navigator.leaveOnboarding()

        onNodeWithTag(TODAY).assertTextEquals("today: 0")
    }

    /** A second run, after everyone is deleted, must not meet the first one's Store or its typed text. */
    @Test
    fun aSecondRunOfOnboardingStartsWithNothingOfTheFirst() = runComposeUiTest {
        show()
        navigator.enterOnboarding()
        onNodeWithTag(ONBOARDING).performClick().assertTextEquals("run 1: 1")

        navigator.enterOnboarding()
        onNodeWithTag(ONBOARDING).assertTextEquals("run 1: 1")

        navigator.leaveOnboarding()
        onNodeWithTag(TODAY).assertExists()
        runOnIdle { assertEquals("onboarding 1", cleared.last()) }

        navigator.enterOnboarding()
        onNodeWithTag(ONBOARDING).assertTextEquals("run 2: 0")
    }

    /**
     * The known limit of ADR 0004's amendment of 2026-12-20, held here so a change of it is seen: with full motion the
     * screen that leaves is drawn until it has slid out, and the same root back before that is still the old entry.
     */
    @Test
    fun aRootThatReturnsWhileItsExitStillRunsIsTheOldEntry() = runComposeUiTest {
        show(reducedMotion = false)
        navigator.enterOnboarding()
        onNodeWithTag(ONBOARDING).performClick().assertTextEquals("run 1: 1")
        mainClock.autoAdvance = false

        navigator.leaveOnboarding()
        mainClock.advanceTimeByFrame()
        repeat(FRAMES_INTO_THE_PUSH) { mainClock.advanceTimeByFrame() }
        assertNotEquals(0f, onNodeWithTag(ONBOARDING).fetchSemanticsNode().positionInRoot.x, "still sliding out")
        onNodeWithTag(TODAY).assertExists("sliding in")

        navigator.enterOnboarding()
        mainClock.autoAdvance = true
        waitForIdle()

        onNodeWithTag(ONBOARDING).assertTextEquals("run 1: 1")
        onNodeWithTag(TODAY).assertDoesNotExist()
        runOnIdle { assertFalse("onboarding 1" in cleared) }
    }

    /** The same with the exit at its end: full motion keeps nothing of the first run. */
    @Test
    fun aRootThatReturnsOnceItsExitEndedStartsNew() = runComposeUiTest {
        show(reducedMotion = false)
        navigator.enterOnboarding()
        onNodeWithTag(ONBOARDING).performClick().assertTextEquals("run 1: 1")

        navigator.leaveOnboarding()
        onNodeWithTag(ONBOARDING).assertDoesNotExist()
        runOnIdle { assertEquals("onboarding 1", cleared.last()) }

        navigator.enterOnboarding()
        onNodeWithTag(ONBOARDING).assertTextEquals("run 2: 0")
    }

    @Test
    fun backAtTheFirstStepGoesToThePlatformAfterTheExitMessage() = runComposeUiTest {
        show()
        navigator.enterOnboarding()
        waitForIdle()

        back()
        assertEquals(listOf(ShellMessage.PressBackAgainToExit), messages)
        assertEquals(0, reachedPlatform)

        back()
        assertEquals(1, reachedPlatform)
        assertEquals(listOf<NavKey>(OnboardingRoute), navigator.backStack.toList())
    }

    @Test
    fun backAtALaterStepIsAnsweredByTheStepWithNoExitMessage() = runComposeUiTest {
        show(laterStep = true)
        navigator.enterOnboarding()
        waitForIdle()

        back()
        back()

        assertEquals(2, stepsBack)
        assertEquals(emptyList(), messages)
        assertEquals(0, reachedPlatform)
        assertEquals(listOf<NavKey>(OnboardingRoute), navigator.backStack.toList())
    }

    /** A new navigator and only the saved values stand in for a process that ended, as in [SavedBackStackTest]. */
    @Test
    fun afterTheProcessEndedOnboardingComesBackAloneWithItsSavedState() {
        val registry = SaveableStateRegistry(restoredValues = null) { true }
        var saved: Map<String, List<Any?>> = emptyMap()
        runComposeUiTest {
            show(registry = registry)
            navigator.enterOnboarding()
            onNodeWithTag(ONBOARDING).performClick().assertTextEquals("run 1: 1")
            runOnIdle { saved = registry.performSave() }
        }
        composed.clear()

        runComposeUiTest {
            val restarted = AppNavigator(ImmediateMainDispatchers)
            show(restarted, SaveableStateRegistry(saved) { true })

            onNodeWithTag(ONBOARDING).assertTextEquals("run 2: 1")
            assertEquals(listOf(listOf<NavKey>(OnboardingRoute)), restarted.snapshot().stacks)
            assertEquals(setOf("onboarding"), composed.toSet(), "Today is never composed under it")

            back()
            assertEquals(listOf(ShellMessage.PressBackAgainToExit), messages)
            assertEquals(listOf<NavKey>(OnboardingRoute), restarted.backStack.toList())
        }
    }

    /** What `App` composes around the host that matters here, in its order: the saving, the exit rule, the host. */
    private fun ComposeUiTest.show(
        shown: AppNavigator = navigator,
        registry: SaveableStateRegistry = SaveableStateRegistry(restoredValues = null) { true },
        laterStep: Boolean = false,
        reducedMotion: Boolean = true,
    ) {
        val owner = object : ViewModelStoreOwner {
            override val viewModelStore = ViewModelStore()
        }
        setContent {
            CompositionLocalProvider(
                LocalSaveableStateRegistry provides registry,
                LocalViewModelStoreOwner provides owner,
            ) {
                BackInput()
                NavigationBackHandler(rememberNavigationEventState(NavigationEventInfo.None)) { reachedPlatform++ }
                SavedBackStack(shown, RecordingLogger(), testRouteSerializers)
                ExitOnSecondBack(shown, leavesAppAtRoot = true, { messages += it })
                AppTheme(darkTheme = false, reducedMotion = reducedMotion) {
                    AppWindowSizeProvider(currentAppWindowSize()) { Host(shown, laterStep) }
                }
            }
        }
    }

    @Composable
    private fun Host(shown: AppNavigator, laterStep: Boolean) {
        AppNavHost(navigator = shown, goBackFrom = shown::goBackFrom) {
            entry<TodayRoute> { Screen("today", TODAY) }
            entry<IllnessesRoute> { Screen("illnesses", ILLNESSES) }
            entry<TestDetailRoute> { Screen("detail", DETAIL) }
            entry<OnboardingRoute> {
                composed += "onboarding"
                val run = viewModel { NamedViewModel("onboarding ${++made}", made, cleared) }.number
                var taps by rememberSaveable { mutableIntStateOf(0) }
                AppBackInterceptor(enabled = laterStep) { stepsBack++ }
                BasicText("run $run: $taps", Modifier.fillMaxSize().testTag(ONBOARDING).clickable { taps++ })
            }
        }
    }

    @Composable
    private fun Screen(name: String, tag: String) {
        composed += name
        viewModel { NamedViewModel(name, number = 0, cleared) }
        var taps by rememberSaveable { mutableIntStateOf(0) }
        BasicText("$name: $taps", Modifier.fillMaxSize().testTag(tag).clickable { taps++ })
    }

    /** Sends a completed Back, as the system does. */
    private fun ComposeUiTest.back() {
        mainClock.autoAdvance = false
        runOnUiThread { input.backCompleted() }
        mainClock.advanceTimeByFrame()
    }

    @Composable
    private fun BackInput() {
        val dispatcher = LocalNavigationEventDispatcherOwner.current?.navigationEventDispatcher
        val added = remember(dispatcher) { input }
        DisposableEffect(dispatcher) {
            dispatcher?.addInput(added)
            onDispose { dispatcher?.removeInput(added) }
        }
    }

    private companion object {
        const val TODAY = "today"
        const val ILLNESSES = "illnesses"
        const val DETAIL = "detail"
        const val ONBOARDING = "onboarding"

        // Well inside the push, as in `AppNavHostTest`.
        const val FRAMES_INTO_THE_PUSH = 8
    }
}

private class NamedViewModel(private val name: String, val number: Int, private val cleared: MutableList<String>) :
    ViewModel() {
    override fun onCleared() {
        cleared += name
    }
}
