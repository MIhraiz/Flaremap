package com.raddware.flaremap

import androidx.navigation3.runtime.NavKey
import com.raddware.flaremap.core.navigation.NavigationSnapshot
import com.raddware.flaremap.core.navigation.Navigator
import com.raddware.flaremap.feature.demo.api.DemoRoute
import com.raddware.flaremap.feature.demodetail.api.DemoDetailRoute
import kotlin.test.Test
import kotlin.test.assertEquals

class AppDemoNavigationTest {
    private val navigator = ImmediateNavigator()
    private val navigation = AppDemoNavigation(navigator)

    @Test
    fun openDetailOpensTheProofSlicesDetailOfThatItem() {
        navigation.openDetail("2")

        assertEquals(listOf(DemoRoute, DemoDetailRoute(itemId = "2")), navigator.backStack)
    }

    @Test
    fun theDetailsBackGoesBack() {
        navigation.openDetail("2")

        AppDemoDetailNavigation(navigator).back()

        assertEquals(listOf<NavKey>(DemoRoute), navigator.backStack)
    }

    @Test
    fun backGoesBack() {
        navigator.navigate(TestDetailRoute(itemId = "7"))

        navigation.back()

        assertEquals(listOf<NavKey>(DemoRoute), navigator.backStack)
    }
}

/** Applies each call at once, with no dispatcher. */
private class ImmediateNavigator : Navigator {
    override var backStack: List<NavKey> = listOf(DemoRoute)
        private set

    override val canGoBack: Boolean get() = backStack.size > 1

    override fun navigate(route: NavKey) {
        backStack = backStack + route
    }

    override fun goBack() {
        if (canGoBack) backStack = backStack.dropLast(1)
    }

    override fun snapshot(): NavigationSnapshot = NavigationSnapshot(backStack)

    override fun restore(snapshot: NavigationSnapshot) {
        backStack = snapshot.stack
    }
}
