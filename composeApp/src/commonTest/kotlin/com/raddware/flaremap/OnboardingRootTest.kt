package com.raddware.flaremap

import androidx.navigation3.runtime.NavKey
import com.raddware.flaremap.core.navigation.NavigationSnapshot
import com.raddware.flaremap.core.testing.RecordingLogger
import com.raddware.flaremap.core.testing.TestAppDispatchers
import com.raddware.flaremap.feature.checkin.api.CheckInRoute
import com.raddware.flaremap.feature.illnesses.api.IllnessesRoute
import com.raddware.flaremap.feature.insights.api.InsightsRoute
import com.raddware.flaremap.feature.onboarding.api.OnboardingRoute
import com.raddware.flaremap.feature.settings.api.SettingsRoute
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

/** ADR 0014, decision 4, and ADR 0004's amendment of 2026-12-20: onboarding as the only stack of the navigator. */
@OptIn(ExperimentalCoroutinesApi::class) // runCurrent, UnconfinedTestDispatcher
class OnboardingRootTest {
    private val onboardingAlone = listOf(listOf<NavKey>(OnboardingRoute))
    private val todayAlone = listOf(listOf(StartRoute))

    private fun TestScope.navigator() = AppNavigator(TestAppDispatchers(testScheduler))

    private val AppNavigator.stacks: List<List<NavKey>> get() = snapshot().stacks

    @Test
    fun enteringOnboardingReplacesEveryStackInOneChange() = runTest {
        val navigator = navigator()
        navigator.navigate(SettingsRoute)
        navigator.switchTo(IllnessesRoute)
        navigator.switchTo(InsightsRoute)
        navigator.navigate(TestDetailRoute(itemId = "1"))
        runCurrent()
        val before = navigator.backStack.toList()
        val seen = mutableListOf<List<NavKey>>()
        val everyValue = UnconfinedTestDispatcher(testScheduler)
        backgroundScope.launch(everyValue) { navigator.backStackFlow.collect { seen += it } }

        navigator.enterOnboarding()
        assertEquals(before, navigator.backStack.toList(), "queued, not done in the call (NAV-04)")
        runCurrent()

        assertEquals(onboardingAlone, navigator.stacks)
        assertEquals(listOf(before, listOf(OnboardingRoute)), seen)
        assertEquals(OnboardingRoute, navigator.activeDestination.value)
        assertEquals(listOf<NavKey>(OnboardingRoute), navigator.shownStackFlow.value)
        assertFalse(navigator.canGoBack)
    }

    @Test
    fun leavingOnboardingShowsTodayAloneAndAScreenOpenedRightAfterItOpensOverToday() = runTest {
        val navigator = navigator()
        navigator.enterOnboarding()
        runCurrent()

        navigator.leaveOnboarding()
        navigator.navigateUnlessOnTop(SettingsRoute) { it == SettingsRoute }
        runCurrent()

        assertEquals(listOf(listOf(StartRoute, SettingsRoute)), navigator.stacks)
        assertEquals(StartRoute, navigator.activeDestination.value)
    }

    /** Two queued enters are one change; what opened between two leaves stays, which a second would take away. */
    @Test
    fun aSecondCallChangesNothing() = runTest {
        val navigator = navigator()
        val seen = mutableListOf<List<NavKey>>()
        val everyValue = UnconfinedTestDispatcher(testScheduler)
        backgroundScope.launch(everyValue) { navigator.shownStackFlow.collect { seen += it } }

        navigator.enterOnboarding()
        navigator.enterOnboarding()
        runCurrent()
        assertEquals(listOf(listOf(StartRoute), listOf(OnboardingRoute)), seen)

        navigator.leaveOnboarding()
        navigator.navigate(SettingsRoute)
        navigator.leaveOnboarding()
        runCurrent()
        assertEquals(listOf(listOf(StartRoute, SettingsRoute)), navigator.stacks)
    }

    @Test
    fun leavingChangesNothingWhileOnboardingIsNotShown() = runTest {
        val navigator = navigator()
        navigator.switchTo(IllnessesRoute)
        navigator.navigate(TestDetailRoute(itemId = "1"))

        navigator.leaveOnboarding()
        runCurrent()

        assertEquals(
            listOf(listOf(StartRoute), listOf(IllnessesRoute, TestDetailRoute(itemId = "1"))),
            navigator.stacks,
        )
    }

    /** The shown root is judged when the change runs, behind the changes that were waiting when it was called. */
    @Test
    fun aCallIsJudgedAfterTheChangesQueuedBeforeIt() = runTest {
        val navigator = navigator()
        navigator.switchTo(IllnessesRoute)
        navigator.navigate(TestDetailRoute(itemId = "1"))
        navigator.enterOnboarding()
        runCurrent()
        assertEquals(onboardingAlone, navigator.stacks, "the changes that waited are gone with their stacks")

        navigator.leaveOnboarding()
        navigator.enterOnboarding()
        runCurrent()
        assertEquals(onboardingAlone, navigator.stacks, "called while onboarding was still shown")

        navigator.leaveOnboarding()
        navigator.enterOnboarding()
        navigator.leaveOnboarding()
        runCurrent()
        assertEquals(todayAlone, navigator.stacks)
    }

    @Test
    fun fromAnotherDispatcherItChangesTheStacksOnTheMainDispatcher() = runTest {
        val dispatchers = RecordingMainDispatchers(testScheduler)
        val navigator = AppNavigator(dispatchers)
        var seenByCaller = emptyList<NavKey>()

        launch(dispatchers.io) {
            navigator.enterOnboarding()
            seenByCaller = navigator.backStack.toList()
        }
        runCurrent()

        assertEquals(listOf(StartRoute), seenByCaller)
        assertEquals(1, dispatchers.mainDispatches)
        assertEquals(onboardingAlone, navigator.stacks)
    }

    /** S1003: each change the app's screens, its shell or Back can ask for, queued behind the enter and after it. */
    @Test
    fun noOtherChangeAppliesWhileOnboardingIsShown() = runTest {
        val detail = TestDetailRoute(itemId = "1")
        val changes = mapOf<String, AppNavigator.() -> Unit>(
            "navigate" to { navigate(detail) },
            "navigateReplacing" to { navigateReplacing(detail) { it == OnboardingRoute } },
            "navigateUnlessOnTop" to { navigateUnlessOnTop(detail) { it == detail } },
            "openCheckIn" to { openCheckIn() },
            "switchTo another" to { switchTo(InsightsRoute) },
            "switchTo the start" to { switchTo(StartRoute) },
            "goBack" to { goBack() },
            "goBackFrom the top" to { goBackFrom(OnboardingRoute, size = 1) },
            "goBackFrom a route" to { goBackFrom { it == OnboardingRoute } },
        )
        for ((name, change) in changes) {
            val navigator = navigator()
            navigator.enterOnboarding()
            navigator.change()
            runCurrent()
            assertEquals(onboardingAlone, navigator.stacks, "$name, queued behind the enter")

            navigator.change()
            runCurrent()
            assertEquals(onboardingAlone, navigator.stacks, "$name, while onboarding is shown")
        }
    }

    @Test
    fun theShellsChangesApplyAgainBehindTheLeave() = runTest {
        val navigator = navigator()
        navigator.enterOnboarding()
        runCurrent()

        navigator.leaveOnboarding()
        navigator.switchTo(InsightsRoute)
        navigator.openCheckIn()
        runCurrent()

        assertEquals(listOf(listOf(StartRoute), listOf(InsightsRoute, CheckInRoute(opening = 0))), navigator.stacks)
    }

    @Test
    fun onboardingSavedAloneComesBackAloneThroughSavedState() = runTest {
        val navigator = navigator()
        navigator.enterOnboarding()
        runCurrent()
        val saved = encodeBackStack(navigator.snapshot())
        val restored = navigator()
        val logger = RecordingLogger()

        restoreBackStack(restored, saved, logger)

        assertEquals(onboardingAlone, restored.stacks)
        assertEquals(OnboardingRoute, restored.activeDestination.value)
        assertFalse(restored.canGoBack)
        assertEquals(emptyList(), logger.entries)
    }

    /** S1001: the app never writes these; nothing is ever above or under onboarding, and it is never under the app. */
    @Test
    fun onboardingInSavedStacksComesBackAloneOrNotAtAll() = runTest {
        val onboarding = listOf(OnboardingRoute, TestDetailRoute(itemId = "1"))
        val today = listOf(StartRoute)
        val illnesses = listOf(IllnessesRoute)
        val insights = listOf(InsightsRoute)
        val expected = listOf(
            listOf(illnesses, today, onboarding) to onboardingAlone,
            listOf(onboarding) to onboardingAlone,
            listOf(onboarding, illnesses, today, insights) to listOf(illnesses, today, insights),
            listOf(onboarding, insights) to listOf(today, insights),
            listOf(onboarding, today) to todayAlone,
        )
        for ((saved, stacks) in expected) {
            val navigator = navigator()

            navigator.restore(NavigationSnapshot(saved))

            assertEquals(stacks, navigator.stacks)
        }
    }

    /** A version without the start over never saved onboarding; a lone root other than Today gets Today under it. */
    @Test
    fun stacksSavedBeforeThisChangeComeBackAsBefore() = runTest {
        val settings = listOf(StartRoute, SettingsRoute)
        val illnesses = listOf(IllnessesRoute)
        val insights = listOf(InsightsRoute)
        val expected = listOf(
            listOf(settings) to listOf(settings),
            listOf(illnesses, settings, insights) to listOf(illnesses, settings, insights),
            listOf(illnesses) to listOf(listOf(StartRoute), illnesses),
        )
        for ((saved, stacks) in expected) {
            val navigator = navigator()

            restoreBackStack(navigator, encodeBackStack(NavigationSnapshot(saved)), RecordingLogger())

            assertEquals(stacks, navigator.stacks)
            navigator.goBack()
            navigator.goBack()
            runCurrent()
            assertEquals(todayAlone, navigator.stacks)
        }
    }
}
