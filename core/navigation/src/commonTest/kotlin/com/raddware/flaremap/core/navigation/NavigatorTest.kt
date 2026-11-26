package com.raddware.flaremap.core.navigation

import androidx.navigation3.runtime.NavKey
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The contract can be implemented over `NavKey` from common code; `AppNavigator` is tested in C11. */
class NavigatorTest {
    private val navigator: Navigator = ListNavigator(Home)

    @Test
    fun navigateAddsTheRouteOnTop() {
        navigator.navigate(Detail("1"))

        assertEquals(listOf(Home, Detail("1")), navigator.backStack)
        assertTrue(navigator.canGoBack)
    }

    @Test
    fun goBackRemovesTheTopRoute() {
        navigator.navigate(Detail("1"))

        navigator.goBack()

        assertEquals(listOf<NavKey>(Home), navigator.backStack)
    }

    @Test
    fun goBackAtTheRootDoesNothing() {
        assertFalse(navigator.canGoBack)

        navigator.goBack()

        assertEquals(listOf<NavKey>(Home), navigator.backStack)
    }
}

private data object Home : NavKey

private data class Detail(val id: String) : NavKey

private class ListNavigator(root: NavKey) : Navigator {
    override var backStack: List<NavKey> = listOf(root)
        private set

    override val canGoBack: Boolean get() = backStack.size > 1

    override fun navigate(route: NavKey) {
        backStack = backStack + route
    }

    override fun goBack() {
        if (canGoBack) backStack = backStack.dropLast(1)
    }
}
