package com.raddware.flaremap

import androidx.navigation3.runtime.NavKey
import com.raddware.flaremap.core.testing.TestAppDispatchers
import com.raddware.flaremap.feature.demo.api.DemoListRoute
import com.raddware.flaremap.feature.demo.api.DemoRoute
import com.raddware.flaremap.feature.demodetail.api.DemoDetailRoute
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The demo's navigation on the real navigator, with no Compose host (ADR 0010, decision 1). */
class AppDemoNavigationTest {
    private fun TestScope.navigator() = AppNavigator(TestAppDispatchers(testScheduler))

    @Test
    fun openDetailOpensTheProofSlicesDetailOfThatItem() = runTest {
        val navigator = navigator()

        AppDemoNavigation(navigator).openDetail("2")
        testScheduler.runCurrent()

        assertEquals(listOf(DemoRoute, DemoDetailRoute(itemId = "2")), navigator.backStack)
    }

    @Test
    fun theDetailsBackGoesBack() = runTest {
        val navigator = navigator()
        AppDemoNavigation(navigator).openDetail("2")
        testScheduler.runCurrent()

        AppDemoDetailNavigation(navigator).back()
        testScheduler.runCurrent()

        assertEquals(listOf<NavKey>(DemoRoute), navigator.backStack)
    }

    @Test
    fun backGoesBack() = runTest {
        val navigator = navigator()
        navigator.navigate(TestDetailRoute(itemId = "7"))
        testScheduler.runCurrent()

        AppDemoNavigation(navigator).back()
        testScheduler.runCurrent()

        assertEquals(listOf<NavKey>(DemoRoute), navigator.backStack)
    }

    /** Navigate, run the main dispatcher, expect an emission: no composition is needed (ADR 0010, "Not verified"). */
    @Test
    fun theOpenItemIsTheTopDetailsIdAndFollowsTheStack() = runTest {
        val navigator = navigator()
        val navigation = AppDemoNavigation(navigator)
        val seen = mutableListOf<String?>()
        backgroundScope.launch { navigation.openItemId.collect { seen += it } }
        testScheduler.runCurrent()

        navigator.navigate(DemoListRoute)
        testScheduler.runCurrent()
        navigation.openDetail("1")
        testScheduler.runCurrent()
        navigation.openDetail("2")
        testScheduler.runCurrent()
        navigation.back()
        testScheduler.runCurrent()
        navigation.back()
        testScheduler.runCurrent()

        // `[list]`, `[list, 1]`, `[list, 1, 2]`, `[list, 1]`, `[list]`; the list itself opens nothing.
        assertEquals(listOf(null, "1", "2", "1", null), seen)
    }

    @Test
    fun anotherRouteOnTopIsNoOpenItem() = runTest {
        val navigator = navigator()
        val navigation = AppDemoNavigation(navigator)
        val seen = mutableListOf<String?>()
        backgroundScope.launch { navigation.openItemId.collect { seen += it } }
        navigation.openDetail("1")
        testScheduler.runCurrent()

        navigator.navigate(TestDetailRoute(itemId = "1"))
        testScheduler.runCurrent()

        assertEquals(listOf(null, "1", null), seen)
    }
}
