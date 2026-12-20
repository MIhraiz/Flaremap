package com.raddware.flaremap

import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import com.raddware.flaremap.core.designsystem.AppMenuAnchor
import com.raddware.flaremap.core.designsystem.AppModalRole
import com.raddware.flaremap.core.designsystem.AppPaneRole
import com.raddware.flaremap.core.mvi.Reducer
import com.raddware.flaremap.core.mvi.StoreLogic
import com.raddware.flaremap.core.navigation.EditorDraft
import com.raddware.flaremap.core.testing.StoreHarness
import com.raddware.flaremap.core.testing.TestAppDispatchers
import com.raddware.flaremap.feature.checkin.api.CheckInRoute
import com.raddware.flaremap.feature.illnessdetail.api.IllnessDetailRoute
import com.raddware.flaremap.feature.illnesses.api.AddIllnessRoute
import com.raddware.flaremap.feature.illnesses.api.IllnessEditorRoute
import com.raddware.flaremap.feature.illnesses.api.IllnessesRoute
import com.raddware.flaremap.feature.illnesses.api.MetricEditorRoute
import com.raddware.flaremap.feature.illnesses.api.ThresholdRoute
import com.raddware.flaremap.feature.insights.api.InsightsRoute
import com.raddware.flaremap.feature.onboarding.api.OnboardingRoute
import com.raddware.flaremap.feature.people.api.PersonSwitcherRoute
import com.raddware.flaremap.feature.settings.api.SettingsRoute
import com.raddware.flaremap.feature.today.api.TodayRoute
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** The shell's Processor, Reducer and policy on a real Store (StoreHarness), over a real `AppNavigator`. */
@OptIn(ExperimentalCoroutinesApi::class) // runCurrent
class ShellProcessorTest {
    /** Every `DestinationChanged` the Store reduces, in order, so a second subscription shows. */
    private val changes = mutableListOf<ShellDestination?>()

    private val countingReducer = Reducer<ShellState, ShellPartial> { state, partial ->
        if (partial is ShellPartial.DestinationChanged) changes += partial.destination
        ShellReducer.reduce(state, partial)
    }

    private fun TestScope.navigator() = AppNavigator(TestAppDispatchers(testScheduler))

    private fun TestScope.harness(navigator: AppNavigator, state: ShellState = ShellState()) = StoreHarness(
        this,
        state,
        StoreLogic(ShellProcessor(navigator), countingReducer, ::shellPolicy),
        startIntents = listOf(ShellIntent.ObserveDestination, ShellIntent.ObserveHeldChange),
    )

    @Test
    fun theStartIntentShowsToday() = runTest {
        val harness = harness(navigator())
        assertNull(harness.state.destination)

        runCurrent()
        assertEquals(ShellDestination.Today, harness.state.destination)
    }

    @Test
    fun aRootOutsideTheThreeIsNoDestination() = runTest {
        val navigator = navigator()
        val harness = harness(navigator)
        navigator.switchTo(SettingsRoute)
        runCurrent()

        assertNull(harness.state.destination)
    }

    @Test
    fun pickingADestinationSwitchesTheNavigatorAndTheStateFollows() = runTest {
        val navigator = navigator()
        val harness = harness(navigator)
        runCurrent()

        for (destination in ShellDestination.entries) {
            harness.dispatch(ShellIntent.SelectDestination(destination))
            runCurrent()

            assertEquals(rootOf(destination), navigator.activeDestination.value)
            assertEquals(destination, harness.state.destination)
        }
    }

    /** Owner, 2026-12-20 (S995): the shell asks, and its two answers apply the held change or drop it. */
    @Test
    fun aHeldChangeIsAskedAboutAndAnswered() = runTest {
        val navigator = navigator()
        val harness = harness(navigator)
        navigator.switchTo(IllnessesRoute)
        navigator.navigate(IllnessEditorRoute())
        navigator.heldChange.register(IllnessEditorRoute()) { EditorDraft.Changed }
        runCurrent()

        for (answer in listOf(ShellIntent.KeepEditing, ShellIntent.DiscardChanges)) {
            harness.dispatch(ShellIntent.SelectDestination(ShellDestination.Today))
            runCurrent()
            assertEquals(true, harness.state.asksToDiscard)
            assertEquals(ShellDestination.Illnesses, harness.state.destination)

            harness.dispatch(answer)
            runCurrent()
            assertEquals(false, harness.state.asksToDiscard)
        }
        assertEquals(ShellDestination.Today, harness.state.destination)
    }

    @Test
    fun aSwitchMadeElsewhereIsFollowedToo() = runTest {
        val navigator = navigator()
        val harness = harness(navigator)
        runCurrent()

        navigator.switchTo(InsightsRoute)
        runCurrent()
        assertEquals(ShellDestination.Insights, harness.state.destination)

        navigator.goBack()
        runCurrent()
        assertEquals(ShellDestination.Today, harness.state.destination)
    }

    /** The pill depends on this one State: the destination and whether it is at its root change together. */
    @Test
    fun theDestinationAndWhetherItIsAtItsRootChangeInOneStep() = runTest {
        val navigator = navigator()
        val harness = harness(navigator)
        runCurrent()
        assertEquals(ShellState(ShellDestination.Today, above = ShellAbove.None), harness.state)

        navigator.switchTo(IllnessesRoute)
        runCurrent()
        assertEquals(ShellState(ShellDestination.Illnesses, above = ShellAbove.None), harness.state)

        navigator.navigate(CheckInRoute())
        runCurrent()
        assertEquals(ShellState(ShellDestination.Illnesses, above = ShellAbove.Forms), harness.state)

        navigator.goBack()
        navigator.navigate(IllnessDetailRoute("a"))
        runCurrent()
        assertEquals(ShellState(ShellDestination.Illnesses, above = ShellAbove.Details), harness.state)

        navigator.navigate(TodayRoute)
        runCurrent()
        assertEquals(ShellAbove.Screens, harness.state.above)

        navigator.goBack()
        navigator.goBack()
        runCurrent()
        assertEquals(ShellState(ShellDestination.Illnesses, above = ShellAbove.None), harness.state)

        navigator.switchTo(TodayRoute)
        runCurrent()
        assertEquals(ShellState(ShellDestination.Today, above = ShellAbove.None), harness.state)
    }

    /** The roles come from the entries' own metadata: forms, details, anything else. */
    @Test
    fun whatIsAboveTheRootComesFromTheEntriesRoles() {
        val roles = mapOf<NavKey, EntryRole>(
            CheckInRoute() to EntryRole.Form,
            AddIllnessRoute to EntryRole.Detail,
            IllnessEditorRoute() to EntryRole.Detail,
            MetricEditorRoute("r") to EntryRole.Form,
            ThresholdRoute("i") to EntryRole.Screen,
            PersonSwitcherRoute to EntryRole.Form,
            IllnessDetailRoute("a") to EntryRole.Detail,
            TodayRoute to EntryRole.Screen,
        )

        assertEquals(roles, roles.keys.associateWith(::appEntryRole))
        assertEquals(ShellAbove.None, aboveRoot(listOf(IllnessesRoute), ::appEntryRole))
        assertEquals(ShellAbove.Forms, aboveRoot(listOf(IllnessesRoute, CheckInRoute()), ::appEntryRole))
        assertEquals(ShellAbove.Details, aboveRoot(listOf(IllnessesRoute, IllnessDetailRoute("a")), ::appEntryRole))
        assertEquals(ShellAbove.Screens, aboveRoot(listOf(IllnessesRoute, TodayRoute), ::appEntryRole))
        assertEquals(
            ShellAbove.Details,
            aboveRoot(listOf(IllnessesRoute, IllnessEditorRoute(), MetricEditorRoute("r")), ::appEntryRole),
            "The rail stays when a dialog opens over the editor (S997)",
        )
        assertEquals(
            ShellAbove.Screens,
            aboveRoot(listOf(IllnessesRoute, CheckInRoute(), IllnessEditorRoute()), ::appEntryRole),
            "A form under a detail is not judged to leave the root shown",
        )
        assertEquals(
            ShellAbove.Screens,
            aboveRoot(listOf(IllnessesRoute, IllnessEditorRoute(), ThresholdRoute("i")), ::appEntryRole),
        )
    }

    /** S715: a menu above the root is treated as a form, so the rail stays and the pill gives way to its sheet. */
    @Test
    fun aMenuCountsAsAForm() {
        assertEquals(EntryRole.Form, entryRoleOf(NavEntry<NavKey>(TodayRoute, metadata = AppModalRole.menu()) {}))
        assertEquals(
            EntryRole.Form,
            entryRoleOf(NavEntry<NavKey>(TodayRoute, metadata = AppModalRole.menu(AppMenuAnchor.PersonAvatar)) {}),
        )
        assertEquals(EntryRole.Form, entryRoleOf(NavEntry<NavKey>(TodayRoute, metadata = AppModalRole.form()) {}))
        assertEquals(EntryRole.Form, entryRoleOf(NavEntry<NavKey>(TodayRoute, metadata = AppModalRole.dialog()) {}))
        assertEquals(EntryRole.Detail, entryRoleOf(NavEntry<NavKey>(TodayRoute, metadata = AppPaneRole.detail()) {}))
        assertEquals(EntryRole.Screen, entryRoleOf(NavEntry<NavKey>(TodayRoute) {}))
        val menuAbove = { key: NavKey ->
            if (key == TodayRoute) entryRoleOf(NavEntry(key, metadata = AppModalRole.menu()) {}) else appEntryRole(key)
        }
        assertEquals(ShellAbove.Forms, aboveRoot(listOf(IllnessesRoute, TodayRoute), menuAbove))
    }

    @Test
    fun aSecondStartIntentDoesNotFollowTwice() = runTest {
        val navigator = navigator()
        val harness = harness(navigator)
        harness.dispatch(ShellIntent.ObserveDestination)
        runCurrent()

        navigator.switchTo(IllnessesRoute)
        runCurrent()

        assertEquals(listOf<ShellDestination?>(ShellDestination.Today, ShellDestination.Illnesses), changes)
    }

    @Test
    fun eachDestinationHasItsOwnRootAndOnlyThoseRootsAreDestinations() {
        assertEquals(
            listOf<NavKey>(TodayRoute, IllnessesRoute, InsightsRoute),
            ShellDestination.entries.map(::rootOf),
        )
        for (destination in ShellDestination.entries) assertEquals(destination, destinationOf(rootOf(destination)))
        assertNull(destinationOf(SettingsRoute))
    }

    @Test
    fun theQuickLogOpensTheCheckInOnTopOfTheShownStack() = runTest {
        val navigator = navigator()
        val harness = harness(navigator)
        navigator.switchTo(IllnessesRoute)
        runCurrent()

        harness.dispatch(ShellIntent.OpenQuickLog)
        runCurrent()

        assertEquals(listOf(StartRoute, IllnessesRoute, CheckInRoute()), navigator.backStack.toList())
    }

    @Test
    fun theQuickLogIsIgnoredWhileACheckInIsOnTopOfTheShownStack() = runTest {
        val navigator = navigator()
        val harness = harness(navigator)
        runCurrent()

        harness.dispatch(ShellIntent.OpenQuickLog)
        runCurrent()
        harness.dispatch(ShellIntent.OpenQuickLog)
        runCurrent()

        assertEquals(1, navigator.backStack.count { it is CheckInRoute })
    }

    @Test
    fun theQuickLogOpensANewCheckInInTheShownDestinationAlthoughAnotherKeepsOne() = runTest {
        val navigator = navigator()
        val harness = harness(navigator)
        navigator.switchTo(TodayRoute)
        runCurrent()
        harness.dispatch(ShellIntent.OpenQuickLog)
        runCurrent()
        navigator.switchTo(IllnessesRoute)
        runCurrent()

        harness.dispatch(ShellIntent.OpenQuickLog)
        runCurrent()

        assertEquals(IllnessesRoute, navigator.activeDestination.value)
        val checkIns = navigator.backStack.filterIsInstance<CheckInRoute>()
        assertEquals(listOf(CheckInRoute(), CheckInRoute(opening = 1)), checkIns)
        assertEquals(CheckInRoute(opening = 1), navigator.backStackFlow.value.last())
    }

    /** ADR 0014, decision 4: the shortcuts do not depend on the bar, so they are stopped by the hide reason. */
    @Test
    fun onboardingHidesTheShellAndItsShortcutsUntilItIsLeft() = runTest {
        val navigator = navigator()
        val harness = harness(navigator)
        navigator.enterOnboarding()
        runCurrent()
        assertEquals(setOf(ShellHideReason.Onboarding), harness.state.hiddenFor)

        harness.dispatch(ShellIntent.OpenQuickLog)
        harness.dispatch(ShellIntent.SelectDestination(ShellDestination.Insights))
        runCurrent()
        assertEquals(listOf<NavKey>(OnboardingRoute), navigator.backStack.toList())

        navigator.leaveOnboarding()
        runCurrent()
        assertEquals(ShellState(ShellDestination.Today, above = ShellAbove.None), harness.state)
        harness.dispatch(ShellIntent.SelectDestination(ShellDestination.Insights))
        runCurrent()
        assertEquals(InsightsRoute, navigator.activeDestination.value)
    }

    @Test
    fun theShellIsHiddenBeforeTheDestinationOfOnboardingIsKnown() = runTest {
        val seen = mutableListOf<ShellState>()
        val navigator = navigator()
        val recording = Reducer<ShellState, ShellPartial> { state, partial ->
            ShellReducer.reduce(state, partial).also { seen += it }
        }
        StoreHarness(
            this,
            ShellState(),
            StoreLogic(ShellProcessor(navigator), recording, ::shellPolicy),
            startIntents = listOf<ShellIntent>(ShellIntent.ObserveDestination),
        )
        runCurrent()
        seen.clear()

        navigator.enterOnboarding()
        runCurrent()

        assertEquals(listOf(false, false), seen.map { it.isShown })
        assertEquals(listOf(ShellDestination.Today, null), seen.map { it.destination })
    }

    /** S1006: behind the start error a shortcut changes no stack; once it is gone, one does. */
    @Test
    fun theStartErrorHidesTheShellUntilItIsGone() = runTest {
        val navigator = navigator()
        val harness = harness(navigator)
        harness.dispatch(ShellIntent.StartErrorShown(isShown = true))
        runCurrent()
        assertEquals(setOf(ShellHideReason.StartError), harness.state.hiddenFor)

        harness.dispatch(ShellIntent.OpenQuickLog)
        harness.dispatch(ShellIntent.SelectDestination(ShellDestination.Insights))
        runCurrent()
        assertEquals(listOf<NavKey>(TodayRoute), navigator.backStack.toList())

        harness.dispatch(ShellIntent.StartErrorShown(isShown = false))
        runCurrent()
        assertEquals(emptySet(), harness.state.hiddenFor)
        harness.dispatch(ShellIntent.SelectDestination(ShellDestination.Insights))
        runCurrent()
        assertEquals(InsightsRoute, navigator.activeDestination.value)
    }

    @Test
    fun nothingIsDoneWhileTheShellIsHidden() = runTest {
        for (reason in ShellHideReason.entries) {
            val navigator = navigator()
            // The Store follows this reason from the navigator, so it must be true there too.
            if (reason == ShellHideReason.Onboarding) navigator.enterOnboarding()
            runCurrent()
            val before = navigator.backStack.toList()
            val harness = harness(navigator, ShellState(hiddenFor = setOf(reason)))
            runCurrent()

            harness.dispatch(ShellIntent.OpenQuickLog)
            harness.dispatch(ShellIntent.SelectDestination(ShellDestination.Insights))
            runCurrent()

            assertEquals(before, navigator.backStack.toList())
        }
    }
}
