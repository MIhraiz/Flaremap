package com.raddware.flaremap

import androidx.navigation3.runtime.NavKey
import com.raddware.flaremap.core.testing.TestAppDispatchers
import com.raddware.flaremap.feature.checkin.api.CheckInRoute
import com.raddware.flaremap.feature.illnesses.api.AddIllnessRoute
import com.raddware.flaremap.feature.illnesses.api.IllnessesRoute
import com.raddware.flaremap.feature.insights.api.InsightsRoute
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The check-in's wishes on the real navigator, with no Compose host (NAV-02, NAV-04, NAV-06). */
class AppCheckInNavigationTest {
    private fun TestScope.navigator() = AppNavigator(TestAppDispatchers(testScheduler)).apply {
        openCheckIn()
        testScheduler.runCurrent()
    }

    /** The templates open over the check-in, so the way back leads to it, and a second tap opens nothing more. */
    @Test
    fun addIllnessOpensTheTemplatesOnceOverTheCheckIn() = runTest {
        val navigator = navigator()
        val checkIn = AppCheckInNavigation(navigator)

        checkIn.addIllness()
        checkIn.addIllness()
        testScheduler.runCurrent()

        assertEquals(listOf(StartRoute, CheckInRoute(), AddIllnessRoute), navigator.backStack)
    }

    @Test
    fun closingTwiceLeavesTheScreenUnderTheCheckIn() = runTest {
        val navigator = AppNavigator(TestAppDispatchers(testScheduler))
        navigator.switchTo(IllnessesRoute)
        navigator.openCheckIn()
        val checkIn = AppCheckInNavigation(navigator)

        checkIn.closeCheckIn(opening = 0)
        checkIn.closeCheckIn(opening = 0)
        testScheduler.runCurrent()

        assertEquals(listOf<NavKey>(StartRoute, IllnessesRoute), navigator.backStack)
    }

    /** Saved in the pane while another screen was opened over it: it goes once that screen closes. */
    @Test
    fun aCoveredCheckInLeavesOnceItIsOnTop() = runTest {
        val navigator = navigator()
        navigator.navigate(AddIllnessRoute)

        AppCheckInNavigation(navigator).closeCheckIn(opening = 0)
        testScheduler.runCurrent()
        assertEquals(listOf(StartRoute, CheckInRoute(), AddIllnessRoute), navigator.backStack)
        navigator.goBackFrom { it is AddIllnessRoute }
        testScheduler.runCurrent()

        assertEquals(listOf(StartRoute), navigator.backStack)
    }

    /** A save that ends after the user opened another check-in elsewhere closes its own, never the one on top. */
    @Test
    fun closingACheckInOfAnotherDestinationKeepsTheOneOnTop() = runTest {
        val navigator = AppNavigator(TestAppDispatchers(testScheduler))
        navigator.switchTo(IllnessesRoute)
        navigator.openCheckIn()
        navigator.switchTo(InsightsRoute)
        navigator.openCheckIn()
        testScheduler.runCurrent()

        AppCheckInNavigation(navigator).closeCheckIn(opening = 0)
        testScheduler.runCurrent()

        assertEquals(
            listOf(IllnessesRoute, StartRoute, InsightsRoute, CheckInRoute(opening = 1)),
            navigator.backStack,
        )
    }
}
