package com.raddware.flaremap

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.LocalSaveableStateRegistry
import androidx.compose.runtime.saveable.SaveableStateRegistry
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.navigation3.runtime.NavKey
import androidx.navigationevent.DirectNavigationEventInput
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.raddware.flaremap.core.navigation.NavigationSnapshot
import com.raddware.flaremap.core.navigation.Navigator
import com.raddware.flaremap.feature.illnesses.api.IllnessesRoute
import com.raddware.flaremap.feature.today.api.TodayRoute
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Owner, 2026-12-05: on Android the first Back at the start destination's root shows "Press Back again to exit", and
 * only a second Back within the toast's time leaves the app. A handler composed before it stands in for the platform:
 * a Back it receives is one that leaves the app.
 */
class ExitOnSecondBackTest {
    private val messages = mutableListOf<ShellMessage>()
    private var reachedPlatform = 0
    private val input = DirectNavigationEventInput()

    @Test
    fun theFirstBackAtTheRootShowsTheMessageAndDoesNotLeave() = runComposeUiTest {
        show()

        back()

        assertEquals(listOf(ShellMessage.PressBackAgainToExit), messages)
        assertEquals(0, reachedPlatform)
    }

    @Test
    fun aSecondBackWithinTheToastsTimeLeaves() = runComposeUiTest {
        show()
        back()

        mainClock.advanceTimeBy(ExitConfirmationWindow.inWholeMilliseconds - JUST_BEFORE)
        back()

        assertEquals(1, reachedPlatform)
        assertEquals(listOf(ShellMessage.PressBackAgainToExit), messages)
    }

    @Test
    fun aBackAfterTheToastsTimeShowsTheMessageAgain() = runComposeUiTest {
        show()
        back()

        mainClock.advanceTimeBy(ExitConfirmationWindow.inWholeMilliseconds + JUST_BEFORE)
        back()

        assertEquals(0, reachedPlatform)
        assertEquals(listOf(ShellMessage.PressBackAgainToExit, ShellMessage.PressBackAgainToExit), messages)
    }

    @Test
    fun aRootRestoredDuringTheWaitAsksAgainAndDoesNotLeave() {
        val firstRegistry = SaveableStateRegistry(restoredValues = null) { true }
        var saved: Map<String, List<Any?>> = emptyMap()
        runComposeUiTest {
            show(registry = firstRegistry)
            back()
            runOnIdle { saved = firstRegistry.performSave() }
        }
        assertEquals(listOf(ShellMessage.PressBackAgainToExit), messages)

        runComposeUiTest {
            show(registry = SaveableStateRegistry(saved) { true })
            back()
        }

        assertEquals(0, reachedPlatform)
        assertEquals(listOf(ShellMessage.PressBackAgainToExit, ShellMessage.PressBackAgainToExit), messages)
    }

    @Test
    fun whereBackNeverLeavesTheAppItTakesNoBack() = runComposeUiTest {
        show(leavesAppAtRoot = false)

        back()

        assertEquals(1, reachedPlatform)
        assertEquals(emptyList(), messages)
    }

    @Test
    fun awayFromTheRootItTakesNoBack() = runComposeUiTest {
        show(navigator = FixedNavigator(canGoBack = true))

        back()

        assertEquals(1, reachedPlatform)
        assertEquals(emptyList(), messages)
    }

    /** ADR 0014: the app's own navigator, whose root is Today; another tab is not a root to leave from. */
    @Test
    fun onTheAppsNavigatorTodayAsksAndAnotherTabReturnsToTodayFirst() = runComposeUiTest {
        val navigator = AppNavigator(ImmediateMainDispatchers)
        navigator.switchTo(IllnessesRoute)
        show(navigator = navigator)

        back()
        assertEquals(1, reachedPlatform, "above Today the host takes Back, which has no host here")
        assertEquals(emptyList(), messages)

        navigator.goBack()
        assertEquals(listOf<NavKey>(TodayRoute), navigator.backStack.toList())
        mainClock.advanceTimeByFrame()
        back()
        assertEquals(listOf(ShellMessage.PressBackAgainToExit), messages)
        assertEquals(1, reachedPlatform)
    }

    private fun ComposeUiTest.show(
        navigator: Navigator = FixedNavigator(canGoBack = false),
        leavesAppAtRoot: Boolean = true,
        registry: SaveableStateRegistry = SaveableStateRegistry(restoredValues = null) { true },
    ) {
        mainClock.autoAdvance = false
        setContent {
            CompositionLocalProvider(LocalSaveableStateRegistry provides registry) {
                BackInput()
                NavigationBackHandler(rememberNavigationEventState(NavigationEventInfo.None)) { reachedPlatform++ }
                ExitOnSecondBack(navigator, leavesAppAtRoot, { messages += it })
            }
        }
        mainClock.advanceTimeByFrame()
    }

    /** Sends a completed Back, as the system does, and lets the frame after it run. */
    private fun ComposeUiTest.back() {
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
        const val JUST_BEFORE = 100L
    }
}

/** A navigator that stays where it is, with or without something to go back to. */
private class FixedNavigator(override val canGoBack: Boolean) : Navigator {
    override val backStack: List<NavKey> = listOf(TestDetailRoute(itemId = "root"))

    override fun navigate(route: NavKey) = Unit

    override fun goBack() = Unit

    override fun snapshot(): NavigationSnapshot = NavigationSnapshot(listOf(backStack))

    override fun restore(snapshot: NavigationSnapshot) = Unit
}
