package com.raddware.flaremap

import androidx.navigation3.runtime.NavKey
import com.raddware.flaremap.core.common.AppDispatchers
import com.raddware.flaremap.core.testing.TestAppDispatchers
import com.raddware.flaremap.feature.demo.api.DemoListRoute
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
    fun startsAtTheProofListWithNothingToGoBackTo() = runTest {
        val navigator = AppNavigator(TestAppDispatchers(testScheduler))

        assertEquals(listOf<NavKey>(DemoListRoute), navigator.backStack)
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

        assertEquals(listOf<NavKey>(DemoListRoute), seenByCaller)
        assertEquals(listOf(DemoListRoute, TestDetailRoute(itemId = "1")), navigator.backStack)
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

        assertEquals(listOf(DemoListRoute, TestDetailRoute(itemId = "1")), seenByCaller)
        assertEquals(listOf<NavKey>(DemoListRoute), navigator.backStack)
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

        assertEquals(listOf(DemoListRoute, TestDetailRoute(itemId = "1")), navigator.backStack)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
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

        assertEquals(listOf(DemoListRoute, TestDetailRoute(itemId = "2")), navigator.backStack)
        assertEquals(2, dispatchers.mainDispatches)
        // Never the stack without a detail between the two: one change, one emission.
        assertEquals(
            listOf(listOf(DemoListRoute, TestDetailRoute("1")), listOf(DemoListRoute, TestDetailRoute("2"))),
            seen,
        )
    }

    @Test
    fun navigateReplacingPushesWhenTheTopRouteDoesNotMatch() = runTest {
        val navigator = AppNavigator(TestAppDispatchers(testScheduler))

        navigator.navigateReplacing(TestDetailRoute(itemId = "2")) { it is TestDetailRoute }
        testScheduler.runCurrent()

        assertEquals(listOf(DemoListRoute, TestDetailRoute(itemId = "2")), navigator.backStack)
    }

    /** Whether the top matches is decided when the change runs, after the changes queued before it (NAV-04). */
    @Test
    fun navigateReplacingSeesTheChangesQueuedBeforeIt() = runTest {
        val navigator = AppNavigator(TestAppDispatchers(testScheduler))

        navigator.navigate(TestDetailRoute(itemId = "1"))
        navigator.navigateReplacing(TestDetailRoute(itemId = "2")) { it is TestDetailRoute }
        testScheduler.runCurrent()

        assertEquals(listOf(DemoListRoute, TestDetailRoute(itemId = "2")), navigator.backStack)
    }

    @Test
    fun goBackAtTheRootDoesNothing() = runTest {
        val navigator = AppNavigator(TestAppDispatchers(testScheduler))

        navigator.goBack()
        testScheduler.runCurrent()

        assertEquals(listOf<NavKey>(DemoListRoute), navigator.backStack)
    }
}

/** [TestAppDispatchers] whose main dispatcher counts the blocks it is given. */
private class RecordingMainDispatchers(scheduler: TestCoroutineScheduler) : AppDispatchers {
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
