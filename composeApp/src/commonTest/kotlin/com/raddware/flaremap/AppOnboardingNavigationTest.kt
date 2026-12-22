package com.raddware.flaremap

import androidx.navigation3.runtime.NavKey
import com.raddware.flaremap.core.testing.TestAppDispatchers
import com.raddware.flaremap.feature.illnesses.api.IllnessEditorRoute
import com.raddware.flaremap.feature.onboarding.api.OnboardingRoute
import com.raddware.flaremap.feature.today.api.TodayRoute
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlin.test.Test
import kotlin.test.assertEquals

/** Onboarding's way out on the real navigator, with no Compose host (NAV-02, NAV-04; ADR 0014, decision 4). */
class AppOnboardingNavigationTest {
    /** The navigator showing onboarding alone, as the start follower leaves it. */
    private fun TestScope.navigator() = AppNavigator(TestAppDispatchers(testScheduler)).also {
        it.enterOnboarding()
        testScheduler.runCurrent()
    }

    @Test
    fun finishingLeavesOnboardingForTheStartDestination() = runTest {
        val navigator = navigator()

        val navigation = AppOnboardingNavigation(navigator, AppIllnessesNavigation(navigator))
        withContext(TestAppDispatchers(testScheduler).default) { navigation.finish() }
        testScheduler.runCurrent()

        assertEquals(listOf(listOf<NavKey>(TodayRoute)), navigator.snapshot().stacks)
    }

    /** S907: the "Other" illness's editor opens over the start destination; finishing twice opens one editor. */
    @Test
    fun finishingWithAnIllnessOpensItsEditorOverTheStartDestinationOnce() = runTest {
        val navigator = navigator()
        val navigation = AppOnboardingNavigation(navigator, AppIllnessesNavigation(navigator))

        withContext(TestAppDispatchers(testScheduler).default) {
            navigation.finish(otherIllnessId = "i1")
            navigation.finish(otherIllnessId = "i1")
        }
        testScheduler.runCurrent()

        assertEquals(listOf(listOf(TodayRoute, IllnessEditorRoute(illnessId = "i1"))), navigator.snapshot().stacks)
    }

    /** The editor is numbered by the illnesses' navigation, past every editor it gave out before (S1040). */
    @Test
    fun theEditorTakesTheNextNumberOfTheIllnessEditors() = runTest {
        val navigator = navigator()
        val illnesses = AppIllnessesNavigation(navigator)
        // Refused while onboarding is shown, but its number is given out.
        illnesses.addBlankIllness()

        AppOnboardingNavigation(navigator, illnesses).finish(otherIllnessId = "i1")
        testScheduler.runCurrent()

        assertEquals(listOf(listOf(TodayRoute, IllnessEditorRoute("i1", null, 1))), navigator.snapshot().stacks)
    }

    /** A late second call, once the editor has closed, does not open it again. */
    @Test
    fun finishingAgainAfterTheEditorClosedOpensNothing() = runTest {
        val navigator = navigator()
        val navigation = AppOnboardingNavigation(navigator, AppIllnessesNavigation(navigator))
        navigation.finish(otherIllnessId = "i1")
        testScheduler.runCurrent()
        navigator.goBack()
        testScheduler.runCurrent()

        navigation.finish(otherIllnessId = "i1")
        testScheduler.runCurrent()

        assertEquals(listOf(listOf<NavKey>(TodayRoute)), navigator.snapshot().stacks)
    }

    @Test
    fun finishingWhenOnboardingIsNotShownChangesNothing() = runTest {
        val navigator = AppNavigator(TestAppDispatchers(testScheduler))
        testScheduler.runCurrent()
        val before = navigator.snapshot()

        AppOnboardingNavigation(navigator, AppIllnessesNavigation(navigator)).finish()
        testScheduler.runCurrent()

        assertEquals(before, navigator.snapshot())
        assertEquals(listOf<NavKey>(TodayRoute), navigator.shownStackFlow.value)
        assertEquals(false, OnboardingRoute in navigator.shownStackFlow.value)
    }
}
