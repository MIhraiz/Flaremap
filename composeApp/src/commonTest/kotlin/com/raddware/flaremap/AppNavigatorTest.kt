package com.raddware.flaremap

import androidx.navigation3.runtime.NavKey
import com.raddware.flaremap.core.common.AppDispatchers
import com.raddware.flaremap.core.navigation.NavigationSnapshot
import com.raddware.flaremap.core.testing.TestAppDispatchers
import com.raddware.flaremap.feature.checkin.api.CheckInRoute
import com.raddware.flaremap.feature.today.api.TodayRoute
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Runnable
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.coroutines.CoroutineContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AppNavigatorTest {
    @Test
    fun startsAtTodayWithNothingToGoBackTo() = runTest {
        val navigator = AppNavigator(TestAppDispatchers(testScheduler))

        assertEquals(listOf<NavKey>(TodayRoute), navigator.backStack)
        assertFalse(navigator.canGoBack)
    }

    @Test
    fun navigateFromAnotherDispatcherChangesTheStackOnlyOnTheMainDispatcher() = runTest {
        val dispatchers = RecordingMainDispatchers(testScheduler)
        val navigator = AppNavigator(dispatchers)
        var seenByCaller = emptyList<NavKey>()

        launch(dispatchers.io) {
            navigator.navigate(TestDetailRoute(itemId = "1"))
            seenByCaller = navigator.backStack.toList()
        }
        testScheduler.runCurrent()

        assertEquals(listOf<NavKey>(StartRoute), seenByCaller)
        assertEquals(listOf(StartRoute, TestDetailRoute(itemId = "1")), navigator.backStack)
        assertTrue(navigator.canGoBack)
        assertEquals(1, dispatchers.mainDispatches)
    }

    @Test
    fun goBackFromAnotherDispatcherRemovesTheTopRouteOnTheMainDispatcher() = runTest {
        val dispatchers = RecordingMainDispatchers(testScheduler)
        val navigator = AppNavigator(dispatchers)
        navigator.navigate(TestDetailRoute(itemId = "1"))
        testScheduler.runCurrent()
        var seenByCaller = emptyList<NavKey>()

        launch(dispatchers.default) {
            navigator.goBack()
            seenByCaller = navigator.backStack.toList()
        }
        testScheduler.runCurrent()

        assertEquals(listOf(StartRoute, TestDetailRoute(itemId = "1")), seenByCaller)
        assertEquals(listOf<NavKey>(StartRoute), navigator.backStack)
        assertFalse(navigator.canGoBack)
        assertEquals(2, dispatchers.mainDispatches)
    }

    @Test
    fun callsApplyInTheOrderTheyWereMade() = runTest {
        val navigator = AppNavigator(TestAppDispatchers(testScheduler))

        navigator.navigate(TestDetailRoute(itemId = "1"))
        navigator.navigate(TestDetailRoute(itemId = "2"))
        navigator.goBack()
        testScheduler.runCurrent()

        assertEquals(listOf(StartRoute, TestDetailRoute(itemId = "1")), navigator.backStack)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun openCheckInPushesTheFirstOneNumberedZero() = runTest {
        val navigator = AppNavigator(TestAppDispatchers(testScheduler))

        navigator.openCheckIn()
        testScheduler.runCurrent()

        assertEquals(listOf(StartRoute, CheckInRoute(opening = 0)), navigator.backStack.toList())
    }

    /** Owner, 2026-12-07 ("Ignore if one is on top"): the decision is made in the main block, after earlier changes. */
    @Test
    fun openCheckInDoesNothingWhenACheckInIsOnTopOfTheShownStack() = runTest {
        val navigator = AppNavigator(TestAppDispatchers(testScheduler))

        navigator.openCheckIn()
        navigator.openCheckIn()
        navigator.openCheckIn()
        testScheduler.runCurrent()

        assertEquals(listOf(StartRoute, CheckInRoute(opening = 0)), navigator.backStack.toList())
    }

    @Test
    fun openCheckInOpensANewOneInAnotherDestinationNumberedPastTheKeptOnes() = runTest {
        val navigator = AppNavigator(TestAppDispatchers(testScheduler))
        navigator.switchTo(Illnesses)
        navigator.openCheckIn()
        navigator.switchTo(Insights)
        navigator.openCheckIn()
        testScheduler.runCurrent()

        assertEquals(
            listOf(0, 1),
            navigator.backStack.filterIsInstance<CheckInRoute>().map { it.opening },
        )
        assertEquals(CheckInRoute(opening = 1), navigator.backStack.last())
    }

    /** The first may still slide out, so the second is not equal to it, whose finished State it would get. */
    @Test
    fun openCheckInOpensANewOneOnceTheFirstHasBeenClosed() = runTest {
        val navigator = AppNavigator(TestAppDispatchers(testScheduler))
        navigator.openCheckIn()
        navigator.goBack()
        navigator.openCheckIn()
        testScheduler.runCurrent()

        assertEquals(listOf(StartRoute, CheckInRoute(opening = 1)), navigator.backStack.toList())
    }

    /** After a process end the numbers go on from the restored check-in, also once that one has been closed. */
    @Test
    fun openCheckInNeverReusesARestoredOnesNumber() = runTest {
        val navigator = AppNavigator(TestAppDispatchers(testScheduler))
        navigator.restore(NavigationSnapshot(listOf(listOf(StartRoute, CheckInRoute(opening = 4)))))
        navigator.goBack()
        navigator.openCheckIn()
        testScheduler.runCurrent()

        assertEquals(listOf(StartRoute, CheckInRoute(opening = 5)), navigator.backStack.toList())
    }

    /** One that waited to leave is not in the saved stacks, but its saved state is still the host's. */
    @Test
    fun openCheckInNeverReusesTheNumberOfOneThatWasLeavingWhenTheProcessEnded() = runTest {
        val navigator = AppNavigator(TestAppDispatchers(testScheduler))
        navigator.openCheckIn()
        navigator.navigate(TestDetailRoute(itemId = "1"))
        AppCheckInNavigation(navigator).closeCheckIn(opening = 0)
        testScheduler.runCurrent()
        val saved = navigator.snapshot()
        assertEquals(listOf(listOf(StartRoute, TestDetailRoute(itemId = "1"))), saved.stacks)

        val restored = AppNavigator(TestAppDispatchers(testScheduler))
        restored.restore(saved)
        restored.openCheckIn()
        testScheduler.runCurrent()

        assertEquals(CheckInRoute(opening = 1), restored.backStack.last())
    }

    @Test
    fun navigateReplacingSwapsAMatchingTopRouteInOneMainBlock() = runTest {
        val dispatchers = RecordingMainDispatchers(testScheduler)
        val navigator = AppNavigator(dispatchers)
        navigator.navigate(TestDetailRoute(itemId = "1"))
        testScheduler.runCurrent()
        val seen = mutableListOf<List<NavKey>>()
        // Unconfined, so the collector sees every value set, not only the last one of a block.
        val everyValue = UnconfinedTestDispatcher(testScheduler)
        backgroundScope.launch(everyValue) { navigator.backStackFlow.collect { seen += it } }

        launch(dispatchers.io) { navigator.navigateReplacing(TestDetailRoute(itemId = "2")) { it is TestDetailRoute } }
        testScheduler.runCurrent()

        assertEquals(listOf(StartRoute, TestDetailRoute(itemId = "2")), navigator.backStack)
        assertEquals(2, dispatchers.mainDispatches)
        // Never the stack without a detail between the two: one change, one emission.
        assertEquals(
            listOf(listOf(StartRoute, TestDetailRoute("1")), listOf(StartRoute, TestDetailRoute("2"))),
            seen,
        )
    }

    @Test
    fun navigateReplacingPushesWhenTheTopRouteDoesNotMatch() = runTest {
        val navigator = AppNavigator(TestAppDispatchers(testScheduler))

        navigator.navigateReplacing(TestDetailRoute(itemId = "2")) { it is TestDetailRoute }
        testScheduler.runCurrent()

        assertEquals(listOf(StartRoute, TestDetailRoute(itemId = "2")), navigator.backStack)
    }

    /** Whether the top matches is decided when the change runs, after the changes queued before it (NAV-04). */
    @Test
    fun navigateReplacingSeesTheChangesQueuedBeforeIt() = runTest {
        val navigator = AppNavigator(TestAppDispatchers(testScheduler))

        navigator.navigate(TestDetailRoute(itemId = "1"))
        navigator.navigateReplacing(TestDetailRoute(itemId = "2")) { it is TestDetailRoute }
        testScheduler.runCurrent()

        assertEquals(listOf(StartRoute, TestDetailRoute(itemId = "2")), navigator.backStack)
    }

    @Test
    fun navigateReplacingARunTakesEveryMatchingRouteAtTheTop() = runTest {
        val navigator = AppNavigator(TestAppDispatchers(testScheduler))
        navigator.navigate(TestDetailRoute(itemId = "1"))
        navigator.navigate(TestDetailRoute(itemId = "2"))

        navigator.navigateReplacing(TestDetailRoute(itemId = "3"), replaceRun = true) { it is TestDetailRoute }
        testScheduler.runCurrent()

        assertEquals(listOf(StartRoute, TestDetailRoute(itemId = "3")), navigator.backStack)
    }

    @Test
    fun navigateReplacingARunPushesWhenTheTopDoesNotMatchAndKeepsTheRootWhenEverythingDoes() = runTest {
        val navigator = AppNavigator(TestAppDispatchers(testScheduler))

        navigator.navigateReplacing(TestDetailRoute(itemId = "1"), replaceRun = true) { it is TestDetailRoute }
        testScheduler.runCurrent()
        assertEquals(listOf(StartRoute, TestDetailRoute(itemId = "1")), navigator.backStack)

        navigator.navigateReplacing(TestDetailRoute(itemId = "2"), replaceRun = true) { true }
        testScheduler.runCurrent()
        assertEquals(listOf(StartRoute, TestDetailRoute(itemId = "2")), navigator.backStack)
    }

    @Test
    fun goBackAtTheRootDoesNothing() = runTest {
        val navigator = AppNavigator(TestAppDispatchers(testScheduler))

        navigator.goBack()
        testScheduler.runCurrent()

        assertEquals(listOf<NavKey>(StartRoute), navigator.backStack)
    }

    @Test
    fun switchingToAnotherDestinationShowsItsRootAboveTheStartStack() = runTest {
        val navigator = AppNavigator(TestAppDispatchers(testScheduler))
        navigator.navigate(TestDetailRoute(itemId = "1"))

        navigator.switchTo(Illnesses)
        testScheduler.runCurrent()

        assertEquals(listOf(StartRoute, TestDetailRoute(itemId = "1"), Illnesses), navigator.backStack)
        assertEquals(Illnesses, navigator.activeDestination.value)
        assertTrue(navigator.canGoBack)
    }

    @Test
    fun switchingBetweenOtherDestinationsKeepsBothStacksWithTheStartStackDirectlyBelow() = runTest {
        val navigator = AppNavigator(TestAppDispatchers(testScheduler))
        navigator.switchTo(Illnesses)
        navigator.navigate(TestDetailRoute(itemId = "i"))
        navigator.switchTo(Insights)
        navigator.navigate(TestDetailRoute(itemId = "s"))

        navigator.switchTo(Illnesses)
        testScheduler.runCurrent()

        assertEquals(
            listOf(Insights, TestDetailRoute("s"), StartRoute, Illnesses, TestDetailRoute("i")),
            navigator.backStack,
        )
        assertEquals(Illnesses, navigator.activeDestination.value)
    }

    @Test
    fun switchingToTheStartDestinationDropsEveryOtherStackAndKeepsItsOwn() = runTest {
        val navigator = AppNavigator(TestAppDispatchers(testScheduler))
        navigator.navigate(TestDetailRoute(itemId = "1"))
        navigator.switchTo(Illnesses)
        navigator.switchTo(Insights)

        navigator.switchTo(StartRoute)
        testScheduler.runCurrent()

        assertEquals(listOf(StartRoute, TestDetailRoute(itemId = "1")), navigator.backStack)
        assertEquals(StartRoute, navigator.activeDestination.value)
    }

    @Test
    fun switchingToTheShownDestinationChangesNothing() = runTest {
        val navigator = AppNavigator(TestAppDispatchers(testScheduler))
        navigator.switchTo(Illnesses)
        navigator.navigate(TestDetailRoute(itemId = "1"))

        navigator.switchTo(Illnesses)
        testScheduler.runCurrent()

        assertEquals(listOf(StartRoute, Illnesses, TestDetailRoute(itemId = "1")), navigator.backStack)
    }

    @Test
    fun backAtAnotherDestinationsRootReturnsToTheStartDestinationAndDropsTheOthers() = runTest {
        val navigator = AppNavigator(TestAppDispatchers(testScheduler))
        navigator.navigate(TestDetailRoute(itemId = "1"))
        navigator.switchTo(Illnesses)
        navigator.switchTo(Insights)

        navigator.goBack()
        testScheduler.runCurrent()

        assertEquals(listOf(StartRoute, TestDetailRoute(itemId = "1")), navigator.backStack)
        assertEquals(StartRoute, navigator.activeDestination.value)
    }

    @Test
    fun backInsideAnotherDestinationPopsOnlyItsStack() = runTest {
        val navigator = AppNavigator(TestAppDispatchers(testScheduler))
        navigator.switchTo(Illnesses)
        navigator.navigate(TestDetailRoute(itemId = "1"))

        navigator.goBack()
        testScheduler.runCurrent()

        assertEquals(listOf(StartRoute, Illnesses), navigator.backStack)
        assertEquals(Illnesses, navigator.activeDestination.value)
    }

    @Test
    fun aSwitchFromAnotherDispatcherChangesTheStacksOnlyOnTheMainDispatcherInOneBlock() = runTest {
        val dispatchers = RecordingMainDispatchers(testScheduler)
        val navigator = AppNavigator(dispatchers)
        var seenByCaller = emptyList<NavKey>()

        launch(dispatchers.io) {
            navigator.switchTo(Illnesses)
            seenByCaller = navigator.backStack.toList()
        }
        testScheduler.runCurrent()

        assertEquals(listOf<NavKey>(StartRoute), seenByCaller)
        assertEquals(listOf(StartRoute, Illnesses), navigator.backStackFlow.value)
        assertEquals(1, dispatchers.mainDispatches)
    }

    @Test
    fun aSnapshotHoldsEachStackAndRestoresThemIntoANewNavigator() = runTest {
        val navigator = AppNavigator(TestAppDispatchers(testScheduler))
        navigator.switchTo(Illnesses)
        navigator.switchTo(Insights)
        navigator.navigate(TestDetailRoute(itemId = "1"))
        testScheduler.runCurrent()
        val restored = AppNavigator(TestAppDispatchers(testScheduler))

        restored.restore(navigator.snapshot())

        assertEquals(
            listOf(listOf(Illnesses), listOf(StartRoute), listOf(Insights, TestDetailRoute("1"))),
            restored.snapshot().stacks,
        )
        assertEquals(Insights, restored.activeDestination.value)
    }

    @Test
    fun restoringStacksWithoutTheStartDestinationPutsItBelowTheShownStack() = runTest {
        val navigator = AppNavigator(TestAppDispatchers(testScheduler))

        navigator.restore(NavigationSnapshot(listOf(listOf(Illnesses), listOf(Insights))))

        assertEquals(listOf(Illnesses, StartRoute, Insights), navigator.backStack)
    }

    @Test
    fun restoringStacksInAnotherOrderPutsTheStartStackDirectlyBelowTheShownOne() = runTest {
        val navigator = AppNavigator(TestAppDispatchers(testScheduler))

        navigator.restore(NavigationSnapshot(listOf(listOf(StartRoute), listOf(Illnesses), listOf(Insights))))

        assertEquals(listOf(Illnesses, StartRoute, Insights), navigator.backStack)
    }

    @Test
    fun restoringWithTheStartDestinationShownKeepsOnlyItsStack() = runTest {
        val navigator = AppNavigator(TestAppDispatchers(testScheduler))

        navigator.restore(NavigationSnapshot(listOf(listOf(Illnesses), listOf(StartRoute, TestDetailRoute("1")))))

        assertEquals(listOf(StartRoute, TestDetailRoute(itemId = "1")), navigator.backStack)
    }

    // NAV-06: a pop applies only if its entry is still on top when the change runs.

    @Test
    fun twoPopsOfOneEntryByRouteAndSizeQueuedTogetherPopOnce() = runTest {
        val navigator = AppNavigator(TestAppDispatchers(testScheduler))
        navigator.navigate(TestDetailRoute(itemId = "1"))
        navigator.navigate(TestDetailRoute(itemId = "2"))
        testScheduler.runCurrent()

        navigator.goBackFrom(TestDetailRoute(itemId = "2"), size = 3)
        navigator.goBackFrom(TestDetailRoute(itemId = "2"), size = 3)
        testScheduler.runCurrent()

        assertEquals(listOf(StartRoute, TestDetailRoute(itemId = "1")), navigator.backStack)
    }

    @Test
    fun twoLeavesOfOneScreenByItsRouteTypeQueuedTogetherPopOnce() = runTest {
        val navigator = AppNavigator(TestAppDispatchers(testScheduler))
        navigator.navigate(TestDetailRoute(itemId = "1"))
        testScheduler.runCurrent()

        navigator.goBackFrom { it is TestDetailRoute }
        navigator.goBackFrom { it is TestDetailRoute }
        testScheduler.runCurrent()

        assertEquals(listOf<NavKey>(StartRoute), navigator.backStack)
    }

    @Test
    fun aLeaveWithTheScreenUnderItPopsBothInOneChange() = runTest {
        val navigator = AppNavigator(TestAppDispatchers(testScheduler))
        navigator.navigate(TestDetailRoute(itemId = "templates"))
        navigator.navigate(TestDetailRoute(itemId = "editor"))
        testScheduler.runCurrent()
        val seen = mutableListOf<List<NavKey>>()
        val everyValue = UnconfinedTestDispatcher(testScheduler)
        backgroundScope.launch(everyValue) { navigator.backStackFlow.collect { seen += it } }

        navigator.goBackFrom(leaving = { it == EDITOR }, alsoLeaving = { it == TEMPLATES })
        testScheduler.runCurrent()

        assertEquals(listOf<NavKey>(StartRoute), navigator.backStack)
        assertEquals(listOf(listOf(StartRoute, TEMPLATES, EDITOR), listOf<NavKey>(StartRoute)), seen)
    }

    @Test
    fun aLeaveWithTheScreenUnderItAtAnotherDestinationReturnsToThatDestinationsRoot() = runTest {
        val navigator = AppNavigator(TestAppDispatchers(testScheduler))
        navigator.switchTo(Illnesses)
        navigator.navigate(TEMPLATES)
        navigator.navigate(EDITOR)
        testScheduler.runCurrent()

        navigator.goBackFrom(leaving = { it == EDITOR }, alsoLeaving = { it == TEMPLATES })
        testScheduler.runCurrent()

        assertEquals(listOf(StartRoute, Illnesses), navigator.backStack)
        assertEquals(Illnesses, navigator.activeDestination.value)
    }

    @Test
    fun aLeaveWithTheScreenUnderItPopsOnlyItselfWhenAnotherScreenIsUnderIt() = runTest {
        val navigator = AppNavigator(TestAppDispatchers(testScheduler))
        navigator.navigate(TestDetailRoute(itemId = "list"))
        navigator.navigate(EDITOR)
        testScheduler.runCurrent()

        navigator.goBackFrom(leaving = { it == EDITOR }, alsoLeaving = { it == TEMPLATES })
        testScheduler.runCurrent()

        assertEquals(listOf(StartRoute, TestDetailRoute(itemId = "list")), navigator.backStack)
    }

    @Test
    fun aLeaveWithTheScreenUnderItWhoseScreenIsNotOnTopPopsNothing() = runTest {
        val navigator = AppNavigator(TestAppDispatchers(testScheduler))
        navigator.navigate(TEMPLATES)
        testScheduler.runCurrent()

        navigator.goBackFrom(leaving = { it == EDITOR }, alsoLeaving = { it == TEMPLATES })
        testScheduler.runCurrent()

        assertEquals(listOf(StartRoute, TEMPLATES), navigator.backStack)
    }

    @Test
    fun twoLeavesWithTheScreenUnderItQueuedTogetherPopTheTwoScreensOnce() = runTest {
        val navigator = AppNavigator(TestAppDispatchers(testScheduler))
        navigator.navigate(TestDetailRoute(itemId = "list"))
        navigator.navigate(TEMPLATES)
        navigator.navigate(EDITOR)
        testScheduler.runCurrent()

        navigator.goBackFrom(leaving = { it == EDITOR }, alsoLeaving = { it == TEMPLATES })
        navigator.goBackFrom(leaving = { it == EDITOR }, alsoLeaving = { it == TEMPLATES })
        testScheduler.runCurrent()

        assertEquals(listOf(StartRoute, TestDetailRoute(itemId = "list")), navigator.backStack)
    }

    @Test
    fun withEqualRoutesOneAboveTheOtherTheRouteAndSizeFormPopsOne() = runTest {
        val navigator = AppNavigator(TestAppDispatchers(testScheduler))
        navigator.navigate(TestDetailRoute(itemId = "1"))
        navigator.navigate(TestDetailRoute(itemId = "1"))
        testScheduler.runCurrent()

        navigator.goBackFrom(TestDetailRoute(itemId = "1"), size = 3)
        navigator.goBackFrom(TestDetailRoute(itemId = "1"), size = 3)
        testScheduler.runCurrent()

        assertEquals(listOf(StartRoute, TestDetailRoute(itemId = "1")), navigator.backStack)
    }

    @Test
    fun aPopWhoseEntryIsNoLongerOnTopChangesNothing() = runTest {
        val navigator = AppNavigator(TestAppDispatchers(testScheduler))
        navigator.navigate(TestDetailRoute(itemId = "1"))
        testScheduler.runCurrent()

        navigator.goBackFrom(TestDetailRoute(itemId = "2"), size = 2)
        navigator.goBackFrom(TestDetailRoute(itemId = "1"), size = 3)
        navigator.goBackFrom { it is CheckInRoute }
        testScheduler.runCurrent()

        assertEquals(listOf(StartRoute, TestDetailRoute(itemId = "1")), navigator.backStack)
    }

    @Test
    fun twoPopsAtAnotherDestinationsRootReturnToTheStartDestinationOnce() = runTest {
        val navigator = AppNavigator(TestAppDispatchers(testScheduler))
        navigator.navigate(TestDetailRoute(itemId = "1"))
        navigator.switchTo(Illnesses)
        testScheduler.runCurrent()

        navigator.goBackFrom(Illnesses, size = 3)
        navigator.goBackFrom(Illnesses, size = 3)
        navigator.goBackFrom { it == Illnesses }
        testScheduler.runCurrent()

        assertEquals(listOf(StartRoute, TestDetailRoute(itemId = "1")), navigator.backStack)
        assertEquals(StartRoute, navigator.activeDestination.value)
    }

    @Test
    fun aPushUnlessOnTopQueuedTwiceOpensOne() = runTest {
        val navigator = AppNavigator(TestAppDispatchers(testScheduler))

        navigator.navigateUnlessOnTop(TestDetailRoute(itemId = "1")) { it is TestDetailRoute }
        navigator.navigateUnlessOnTop(TestDetailRoute(itemId = "1")) { it is TestDetailRoute }
        testScheduler.runCurrent()

        assertEquals(listOf(StartRoute, TestDetailRoute(itemId = "1")), navigator.backStack)
    }
}

/** Stand-ins for the roots of two destinations other than the start one. */
private data object Illnesses : NavKey

private data object Insights : NavKey

/** [TestAppDispatchers] whose main dispatcher counts the blocks it is given. */
internal class RecordingMainDispatchers(scheduler: TestCoroutineScheduler) : AppDispatchers {
    private val delegate = TestAppDispatchers(scheduler)

    var mainDispatches = 0
        private set

    override val main: CoroutineDispatcher = object : CoroutineDispatcher() {
        override fun dispatch(context: CoroutineContext, block: Runnable) {
            mainDispatches++
            delegate.main.dispatch(context, block)
        }
    }
    override val default: CoroutineDispatcher = delegate.default
    override val io: CoroutineDispatcher = delegate.io
}

private val TEMPLATES = TestDetailRoute(itemId = "templates")
private val EDITOR = TestDetailRoute(itemId = "editor")
