package com.raddware.flaremap

import androidx.navigation3.runtime.NavKey
import com.raddware.flaremap.core.mvi.Reducer
import com.raddware.flaremap.core.mvi.StoreLogic
import com.raddware.flaremap.core.testing.StoreHarness
import com.raddware.flaremap.core.testing.TestAppDispatchers
import com.raddware.flaremap.feature.checkin.api.CheckInRoute
import com.raddware.flaremap.feature.demo.api.DemoListRoute
import com.raddware.flaremap.feature.illnesses.api.IllnessesRoute
import com.raddware.flaremap.feature.insights.api.InsightsRoute
import com.raddware.flaremap.feature.today.api.TodayRoute
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** The shell's Processor, Reducer and policy on a real Store (StoreHarness), over a real `AppNavigator`. */
@OptIn(ExperimentalCoroutinesApi::class) // runCurrent
class ShellProcessorTest {
    /** Every `DestinationChanged` the Store reduces, in order, so a second subscription shows. */
    private val changes = mutableListOf<ShellDestination?>()

    private val countingReducer = Reducer<ShellState, ShellPartial> { state, partial ->
        if (partial is ShellPartial.DestinationChanged) changes += partial.destination
        ShellReducer.reduce(state, partial)
    }

    private fun TestScope.navigator() = AppNavigator(TestAppDispatchers(testScheduler))

    private fun TestScope.harness(navigator: AppNavigator, state: ShellState = ShellState()) = StoreHarness(
        this,
        state,
        StoreLogic(ShellProcessor(navigator), countingReducer, ::shellPolicy),
        startIntents = listOf<ShellIntent>(ShellIntent.ObserveDestination),
    )

    @Test
    fun theStartIntentShowsNoDestinationWhileTheRootIsOutsideTheThree() = runTest {
        val harness = harness(navigator())
        runCurrent()

        assertNull(harness.state.destination)
    }

    @Test
    fun pickingADestinationSwitchesTheNavigatorAndTheStateFollows() = runTest {
        val navigator = navigator()
        val harness = harness(navigator)
        runCurrent()

        for (destination in ShellDestination.entries) {
            harness.dispatch(ShellIntent.SelectDestination(destination))
            runCurrent()

            assertEquals(rootOf(destination), navigator.activeDestination.value)
            assertEquals(destination, harness.state.destination)
        }
    }

    @Test
    fun aSwitchMadeElsewhereIsFollowedToo() = runTest {
        val navigator = navigator()
        val harness = harness(navigator)
        runCurrent()

        navigator.switchTo(InsightsRoute)
        runCurrent()
        assertEquals(ShellDestination.Insights, harness.state.destination)

        navigator.goBack()
        runCurrent()
        assertNull(harness.state.destination)
    }

    /** The pill depends on this one State: the destination and whether it is at its root change together. */
    @Test
    fun theDestinationAndWhetherItIsAtItsRootChangeInOneStep() = runTest {
        val navigator = navigator()
        val harness = harness(navigator)
        runCurrent()
        assertEquals(ShellState(destination = null, atRoot = true), harness.state)

        navigator.switchTo(IllnessesRoute)
        runCurrent()
        assertEquals(ShellState(ShellDestination.Illnesses, atRoot = true), harness.state)

        navigator.navigate(CheckInRoute())
        runCurrent()
        assertEquals(ShellState(ShellDestination.Illnesses, atRoot = false), harness.state)

        navigator.goBack()
        runCurrent()
        assertEquals(ShellState(ShellDestination.Illnesses, atRoot = true), harness.state)

        navigator.switchTo(TodayRoute)
        runCurrent()
        assertEquals(ShellState(ShellDestination.Today, atRoot = true), harness.state)
    }

    @Test
    fun aSecondStartIntentDoesNotFollowTwice() = runTest {
        val navigator = navigator()
        val harness = harness(navigator)
        harness.dispatch(ShellIntent.ObserveDestination)
        runCurrent()

        navigator.switchTo(IllnessesRoute)
        runCurrent()

        assertEquals(listOf(null, ShellDestination.Illnesses), changes)
    }

    @Test
    fun eachDestinationHasItsOwnRootAndOnlyThoseRootsAreDestinations() {
        assertEquals(
            listOf<NavKey>(TodayRoute, IllnessesRoute, InsightsRoute),
            ShellDestination.entries.map(::rootOf),
        )
        for (destination in ShellDestination.entries) assertEquals(destination, destinationOf(rootOf(destination)))
        assertNull(destinationOf(DemoListRoute))
    }

    @Test
    fun theQuickLogOpensTheCheckInOnTopOfTheShownStack() = runTest {
        val navigator = navigator()
        val harness = harness(navigator)
        navigator.switchTo(IllnessesRoute)
        runCurrent()

        harness.dispatch(ShellIntent.OpenQuickLog)
        runCurrent()

        assertEquals(listOf<NavKey>(DemoListRoute, IllnessesRoute, CheckInRoute()), navigator.backStack.toList())
    }

    @Test
    fun theQuickLogIsIgnoredWhileACheckInIsOnTopOfTheShownStack() = runTest {
        val navigator = navigator()
        val harness = harness(navigator)
        runCurrent()

        harness.dispatch(ShellIntent.OpenQuickLog)
        runCurrent()
        harness.dispatch(ShellIntent.OpenQuickLog)
        runCurrent()

        assertEquals(1, navigator.backStack.count { it is CheckInRoute })
    }

    @Test
    fun theQuickLogOpensANewCheckInInTheShownDestinationAlthoughAnotherKeepsOne() = runTest {
        val navigator = navigator()
        val harness = harness(navigator)
        navigator.switchTo(TodayRoute)
        runCurrent()
        harness.dispatch(ShellIntent.OpenQuickLog)
        runCurrent()
        navigator.switchTo(IllnessesRoute)
        runCurrent()

        harness.dispatch(ShellIntent.OpenQuickLog)
        runCurrent()

        assertEquals(IllnessesRoute, navigator.activeDestination.value)
        val checkIns = navigator.backStack.filterIsInstance<CheckInRoute>()
        assertEquals(listOf(CheckInRoute(), CheckInRoute(opening = 1)), checkIns)
        assertEquals(CheckInRoute(opening = 1), navigator.backStack.last())
    }

    @Test
    fun nothingIsDoneWhileTheShellIsHidden() = runTest {
        for (reason in ShellHideReason.entries) {
            val navigator = navigator()
            val before = navigator.backStack.toList()
            val harness = harness(navigator, ShellState(hiddenFor = setOf(reason)))
            runCurrent()

            harness.dispatch(ShellIntent.OpenQuickLog)
            harness.dispatch(ShellIntent.SelectDestination(ShellDestination.Insights))
            runCurrent()

            assertEquals(before, navigator.backStack.toList())
        }
    }
}
