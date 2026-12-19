package com.raddware.flaremap

import androidx.navigation3.runtime.NavKey
import com.raddware.flaremap.core.testing.TestAppDispatchers
import com.raddware.flaremap.feature.people.api.PersonSwitcherRoute
import com.raddware.flaremap.feature.settings.api.SettingsRoute
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** Today's wishes on the real navigator, with no Compose host (NAV-02, NAV-04). */
class AppTodayNavigationTest {
    private fun TestScope.navigator() = AppNavigator(TestAppDispatchers(testScheduler))

    @Test
    fun theAvatarOpensThePersonSwitcherOnceHoweverOftenItIsTapped() = runTest {
        val navigator = navigator()
        val today = AppTodayNavigation(navigator)

        today.openPersonSwitcher()
        today.openPersonSwitcher()
        testScheduler.runCurrent()
        today.openPersonSwitcher()
        testScheduler.runCurrent()

        assertEquals(listOf<NavKey>(StartRoute, PersonSwitcherRoute), navigator.backStack)
    }

    /** S973: taps on both buttons before the first screen covers Today open the first one only. */
    @Test
    fun settingsDoesNotOpenOverTheSwitcher() = runTest {
        val navigator = navigator()
        val today = AppTodayNavigation(navigator)

        today.openPersonSwitcher()
        today.openSettings()
        testScheduler.runCurrent()
        today.openSettings()
        testScheduler.runCurrent()

        assertEquals(listOf<NavKey>(StartRoute, PersonSwitcherRoute), navigator.backStack)
    }

    @Test
    fun theSwitcherDoesNotOpenOverSettings() = runTest {
        val navigator = navigator()
        val today = AppTodayNavigation(navigator)

        today.openSettings()
        today.openPersonSwitcher()
        testScheduler.runCurrent()
        today.openPersonSwitcher()
        testScheduler.runCurrent()

        assertEquals(listOf<NavKey>(StartRoute, SettingsRoute), navigator.backStack)
    }

    @Test
    fun settingsOpensOnceHoweverOftenItIsTappedAndAgainAfterBack() = runTest {
        val navigator = navigator()
        val today = AppTodayNavigation(navigator)

        today.openSettings()
        today.openSettings()
        testScheduler.runCurrent()
        today.openSettings()
        testScheduler.runCurrent()
        assertEquals(listOf<NavKey>(StartRoute, SettingsRoute), navigator.backStack)

        navigator.goBack()
        testScheduler.runCurrent()
        assertEquals(listOf<NavKey>(StartRoute), navigator.backStack)

        today.openSettings()
        testScheduler.runCurrent()
        assertEquals(listOf<NavKey>(StartRoute, SettingsRoute), navigator.backStack)
    }
}
