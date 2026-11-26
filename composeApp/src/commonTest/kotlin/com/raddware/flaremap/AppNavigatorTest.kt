package com.raddware.flaremap

import androidx.navigation3.runtime.NavKey
import com.raddware.flaremap.core.common.AppDispatchers
import com.raddware.flaremap.core.testing.TestAppDispatchers
import com.raddware.flaremap.feature.demo.api.DemoDetailRoute
import com.raddware.flaremap.feature.demo.api.DemoRoute
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Runnable
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.runTest
import kotlin.coroutines.CoroutineContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AppNavigatorTest {
    @Test
    fun startsAtTheDemoWithNothingToGoBackTo() = runTest {
        val navigator = AppNavigator(TestAppDispatchers(testScheduler))

        assertEquals(listOf<NavKey>(DemoRoute), navigator.backStack)
        assertFalse(navigator.canGoBack)
    }

    @Test
    fun navigateFromAnotherDispatcherChangesTheStackOnlyOnTheMainDispatcher() = runTest {
        val dispatchers = RecordingMainDispatchers(testScheduler)
        val navigator = AppNavigator(dispatchers)
        var seenByCaller = emptyList<NavKey>()

        launch(dispatchers.io) {
            navigator.navigate(DemoDetailRoute(itemId = "1"))
            seenByCaller = navigator.backStack.toList()
        }
        testScheduler.runCurrent()

        assertEquals(listOf<NavKey>(DemoRoute), seenByCaller)
        assertEquals(listOf(DemoRoute, DemoDetailRoute(itemId = "1")), navigator.backStack)
        assertTrue(navigator.canGoBack)
        assertEquals(1, dispatchers.mainDispatches)
    }

    @Test
    fun goBackFromAnotherDispatcherRemovesTheTopRouteOnTheMainDispatcher() = runTest {
        val dispatchers = RecordingMainDispatchers(testScheduler)
        val navigator = AppNavigator(dispatchers)
        navigator.navigate(DemoDetailRoute(itemId = "1"))
        testScheduler.runCurrent()
        var seenByCaller = emptyList<NavKey>()

        launch(dispatchers.default) {
            navigator.goBack()
            seenByCaller = navigator.backStack.toList()
        }
        testScheduler.runCurrent()

        assertEquals(listOf(DemoRoute, DemoDetailRoute(itemId = "1")), seenByCaller)
        assertEquals(listOf<NavKey>(DemoRoute), navigator.backStack)
        assertFalse(navigator.canGoBack)
        assertEquals(2, dispatchers.mainDispatches)
    }

    @Test
    fun callsApplyInTheOrderTheyWereMade() = runTest {
        val navigator = AppNavigator(TestAppDispatchers(testScheduler))

        navigator.navigate(DemoDetailRoute(itemId = "1"))
        navigator.navigate(DemoDetailRoute(itemId = "2"))
        navigator.goBack()
        testScheduler.runCurrent()

        assertEquals(listOf(DemoRoute, DemoDetailRoute(itemId = "1")), navigator.backStack)
    }

    @Test
    fun goBackAtTheRootDoesNothing() = runTest {
        val navigator = AppNavigator(TestAppDispatchers(testScheduler))

        navigator.goBack()
        testScheduler.runCurrent()

        assertEquals(listOf<NavKey>(DemoRoute), navigator.backStack)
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
