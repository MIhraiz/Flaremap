package com.raddware.flaremap

import androidx.navigation3.runtime.NavKey
import com.raddware.flaremap.core.navigation.EditorDraft
import com.raddware.flaremap.core.navigation.NavigationSnapshot
import com.raddware.flaremap.core.testing.TestAppDispatchers
import com.raddware.flaremap.feature.checkin.api.CheckInRoute
import com.raddware.flaremap.feature.illnesses.api.AddIllnessRoute
import com.raddware.flaremap.feature.illnesses.api.IllnessEditorRoute
import com.raddware.flaremap.feature.illnesses.api.IllnessesRoute
import com.raddware.flaremap.feature.insights.api.InsightsRoute
import com.raddware.flaremap.feature.onboarding.api.OnboardingRoute
import com.raddware.flaremap.feature.today.api.TodayRoute
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private val EDITOR = IllnessEditorRoute(illnessId = "i1")
private val OTHER = IllnessEditorRoute(illnessId = "i2")

/** The user's navigation waits while it would drop an editor with something to lose (ADR 0004, 2026-12-20). */
@OptIn(ExperimentalCoroutinesApi::class) // runCurrent
class HeldChangeTest {
    /** What the editor of [EDITOR] says it has to lose. */
    private var draft = EditorDraft.Changed

    /** The Illnesses list with [above] over it, and the editor of [EDITOR] registered. */
    private fun TestScope.navigator(vararg above: NavKey = arrayOf(EDITOR)): AppNavigator {
        val navigator = AppNavigator(TestAppDispatchers(testScheduler))
        navigator.switchTo(IllnessesRoute)
        above.forEach(navigator::navigate)
        runCurrent()
        navigator.heldChange.register(EDITOR) { draft }
        return navigator
    }

    private suspend fun AppNavigator.isHeld() = heldChange.isHeld.first()

    private suspend fun TestScope.assertWaits(navigator: AppNavigator, change: AppNavigator.() -> Unit) {
        val before = navigator.backStack.toList()
        navigator.change()
        runCurrent()
        assertTrue(navigator.isHeld())
        assertEquals(before, navigator.backStack.toList())
    }

    private suspend fun TestScope.assertGoesOn(navigator: AppNavigator, change: AppNavigator.() -> Unit) {
        val before = navigator.backStack.toList()
        navigator.change()
        runCurrent()
        assertFalse(navigator.isHeld())
        assertTrue(before != navigator.backStack.toList())
    }

    @Test
    fun goingToTodayWaitsAndDiscardGoesThere() = runTest {
        val navigator = navigator()
        assertWaits(navigator) { switchTo(TodayRoute) }

        navigator.answerHeldChange(discard = true)
        runCurrent()

        assertFalse(navigator.isHeld())
        assertEquals(listOf<NavKey>(TodayRoute), navigator.backStack)
    }

    /** "Keep editing" changes nothing, so what covers the editor stays too (owner, 2026-12-20, S995). */
    @Test
    fun keepEditingLeavesTheCheckInOverTheEditorToo() = runTest {
        val navigator = navigator(EDITOR, CheckInRoute())
        assertWaits(navigator) { switchTo(TodayRoute) }

        navigator.answerHeldChange(discard = false)
        runCurrent()

        assertFalse(navigator.isHeld())
        assertEquals(listOf(TodayRoute, IllnessesRoute, EDITOR, CheckInRoute()), navigator.backStack)
    }

    @Test
    fun discardGoesOnceWhenQueuedTwice() = runTest {
        val navigator = navigator()
        assertWaits(navigator) { switchTo(TodayRoute) }

        navigator.answerHeldChange(discard = true)
        navigator.answerHeldChange(discard = true)
        navigator.navigate(CheckInRoute())
        runCurrent()

        assertEquals(listOf(TodayRoute, CheckInRoute()), navigator.backStack)
    }

    @Test
    fun replacingTheEditorWaitsAndTheLastOneAskedForOpens() = runTest {
        val navigator = navigator(AddIllnessRoute, EDITOR)
        val third = IllnessEditorRoute(illnessId = "i3")
        val isInPane = { route: NavKey -> route is IllnessEditorRoute || route == AddIllnessRoute }
        assertWaits(navigator) {
            navigateReplacing(OTHER, replaceRun = true, replaces = isInPane)
            navigateReplacing(third, replaceRun = true, replaces = isInPane)
        }

        navigator.answerHeldChange(discard = true)
        runCurrent()

        assertEquals(listOf(TodayRoute, IllnessesRoute, third), navigator.backStack)
    }

    @Test
    fun withNothingToLoseTheChangeGoesOnAtOnce() = runTest {
        draft = EditorDraft.Unchanged
        assertGoesOn(navigator()) { switchTo(TodayRoute) }
    }

    @Test
    fun anEditorNobodyRegisteredIsNotAskedFor() = runTest {
        val navigator = navigator(OTHER)
        assertGoesOn(navigator) { switchTo(TodayRoute) }
    }

    @Test
    fun aChangeThatKeepsTheEditorDoesNotWait() = runTest {
        assertGoesOn(navigator()) { switchTo(InsightsRoute) }
        assertGoesOn(navigator()) { openCheckIn() }
    }

    /** Back at Insights' root goes to Today and drops Illnesses: what is held is that, whatever is shown by then. */
    @Test
    fun goingToTodayFromInsightsWaitsThereWithTheTapAndWithBack() = runTest {
        val changes = listOf<AppNavigator.() -> Unit>(
            { switchTo(TodayRoute) },
            { goBack() },
            { goBackFrom(InsightsRoute, backStack.size) },
        )
        for (change in changes) {
            val navigator = navigator()
            navigator.switchTo(InsightsRoute)
            runCurrent()
            assertTrue(navigator.backWouldAsk)
            assertWaits(navigator, change)
            assertEquals(InsightsRoute, navigator.activeDestination.value)

            navigator.answerHeldChange(discard = true)
            runCurrent()

            assertEquals(listOf<NavKey>(TodayRoute), navigator.backStack)
        }
    }

    @Test
    fun aBackWouldNotAskWithNothingToLoseOrWithNothingDropped() = runTest {
        val navigator = navigator()
        navigator.openCheckIn()
        runCurrent()
        assertFalse(navigator.backWouldAsk)

        draft = EditorDraft.Unchanged
        navigator.goBack()
        navigator.switchTo(InsightsRoute)
        runCurrent()
        assertFalse(navigator.backWouldAsk)
    }

    /** The screen asked or saved already; `closeEditor` leaves this way (NAV-06). */
    @Test
    fun theEditorsOwnLeaveNeverWaits() = runTest {
        assertGoesOn(navigator()) { goBackFrom { it is IllnessEditorRoute } }
        assertGoesOn(navigator(AddIllnessRoute, EDITOR)) {
            goBackFrom(leaving = { it is IllnessEditorRoute }, alsoLeaving = { it == AddIllnessRoute })
        }
    }

    /** The host pops only when the editor's interceptor is off, which can be a frame late. */
    @Test
    fun theHostsPopOfAChangedEditorWaits() = runTest {
        assertWaits(navigator()) { goBackFrom(EDITOR, backStack.size) }
    }

    /** Covered while it saves, the editor could not close itself when the save ends (NAV-06). */
    @Test
    fun whileTheEditorOnTopSavesNothingElseOpens() = runTest {
        draft = EditorDraft.Saving
        val navigator = navigator()
        val before = navigator.backStack.toList()

        navigator.switchTo(TodayRoute)
        navigator.switchTo(InsightsRoute)
        navigator.openCheckIn()
        navigator.goBack()
        runCurrent()

        assertFalse(navigator.isHeld())
        assertEquals(before, navigator.backStack.toList())

        // The refused changes are gone: the save that failed leaves the editor, and the one that worked closes it.
        draft = EditorDraft.Changed
        runCurrent()
        assertEquals(before, navigator.backStack.toList())
        assertGoesOn(navigator) { goBackFrom { it is IllnessEditorRoute } }
        assertEquals(IllnessesRoute, navigator.backStack.last())
    }

    @Test
    fun anotherChangeThatIsAppliedDropsTheHeldOne() = runTest {
        val navigator = navigator()
        assertWaits(navigator) { switchTo(TodayRoute) }

        navigator.openCheckIn()
        runCurrent()
        assertFalse(navigator.isHeld())
        navigator.answerHeldChange(discard = true)
        runCurrent()

        assertEquals(listOf(TodayRoute, IllnessesRoute, EDITOR, CheckInRoute()), navigator.backStack)
    }

    @Test
    fun aChangeThatAltersNothingKeepsTheHeldOne() = runTest {
        val navigator = navigator()
        assertWaits(navigator) { switchTo(TodayRoute) }

        navigator.switchTo(IllnessesRoute)
        runCurrent()

        assertTrue(navigator.isHeld())
    }

    @Test
    fun theEditorLeavingByItselfDropsTheHeldChange() = runTest {
        val navigator = navigator()
        assertWaits(navigator) { switchTo(TodayRoute) }

        navigator.goBackFrom { it is IllnessEditorRoute }
        runCurrent()

        assertFalse(navigator.isHeld())
        assertEquals(listOf(TodayRoute, IllnessesRoute), navigator.backStack)
    }

    /** The app's own resets never wait; `startOver` (ADR 0014) is like this one. */
    @Test
    fun aRestoreWithOtherStacksAppliesAndDropsTheHeldChange() = runTest {
        val navigator = navigator()
        assertWaits(navigator) { switchTo(TodayRoute) }

        navigator.restore(NavigationSnapshot(listOf(listOf(InsightsRoute))))

        assertFalse(navigator.isHeld())
        assertEquals(listOf(TodayRoute, InsightsRoute), navigator.backStack)
    }

    /** As after a rotation: the editor's ViewModel is still there, so the question still makes sense. */
    @Test
    fun aRestoreWithTheSameStacksKeepsTheHeldChange() = runTest {
        val navigator = navigator()
        assertWaits(navigator) { switchTo(TodayRoute) }

        navigator.restore(navigator.snapshot())

        assertTrue(navigator.isHeld())
        navigator.answerHeldChange(discard = true)
        runCurrent()
        assertEquals(listOf<NavKey>(TodayRoute), navigator.backStack)
    }

    // The start over and onboarding (S1000, S1003)

    @Test
    fun anAcceptedStartOverAppliesAtOnceAndDropsTheHeldChange() = runTest {
        val navigator = navigator()
        navigator.switchTo(TodayRoute)
        runCurrent()
        assertTrue(navigator.isHeld())

        navigator.enterOnboarding()
        runCurrent()

        assertEquals(listOf<NavKey>(OnboardingRoute), navigator.backStack.toList())
        assertFalse(navigator.isHeld())
        navigator.answerHeldChange(discard = true)
        runCurrent()
        assertEquals(listOf<NavKey>(OnboardingRoute), navigator.backStack.toList(), "no late answer applies")
    }

    /** Onboarding's end opens "Other" over Today in the same reset (S907): it is opened and the held change dropped. */
    @Test
    fun anAcceptedStartOverWithARouteAboveOpensItAndDropsTheHeldChange() = runTest {
        val navigator = navigator()
        navigator.switchTo(TodayRoute)
        runCurrent()
        assertTrue(navigator.isHeld())
        val other = IllnessEditorRoute(illnessId = "other", opening = 9)

        navigator.startOver(TodayRoute, above = listOf(other)) { true }
        runCurrent()

        assertEquals(listOf(TodayRoute, other), navigator.backStack.toList())
        assertFalse(navigator.isHeld())
        navigator.answerHeldChange(discard = true)
        runCurrent()
        assertEquals(listOf(TodayRoute, other), navigator.backStack.toList(), "no late answer applies")
    }

    @Test
    fun aRefusedStartOverKeepsTheHeldChange() = runTest {
        val navigator = navigator()
        navigator.switchTo(TodayRoute)
        runCurrent()
        val before = navigator.backStack.toList()

        navigator.leaveOnboarding()
        runCurrent()
        assertEquals(before, navigator.backStack.toList())
        assertTrue(navigator.isHeld())

        navigator.answerHeldChange(discard = true)
        runCurrent()
        assertEquals(listOf<NavKey>(TodayRoute), navigator.backStack.toList())
    }

    /** No change of the user's applies there, so none is judged: not even an editor registered for it is asked. */
    @Test
    fun nothingIsHeldWhileOnboardingIsShown() = runTest {
        val navigator = navigator()
        navigator.enterOnboarding()
        navigator.heldChange.register(OnboardingRoute) { EditorDraft.Changed }
        runCurrent()

        navigator.switchTo(TodayRoute)
        runCurrent()

        assertEquals(listOf<NavKey>(OnboardingRoute), navigator.backStack.toList())
        assertFalse(navigator.isHeld())
    }

    @Test
    fun afterTheProcessEndedNothingIsHeld() = runTest {
        val navigator = navigator()
        assertWaits(navigator) { switchTo(TodayRoute) }
        val restored = AppNavigator(TestAppDispatchers(testScheduler))

        restored.restore(navigator.snapshot())

        assertFalse(restored.isHeld())
        // The restored editor has no ViewModel yet, so no draft: going to Today does not wait.
        assertGoesOn(restored) { switchTo(TodayRoute) }
    }

    @Test
    fun theHeldChangeGoesWithTheLastEditorItWaitsFor() = runTest {
        val navigator = navigator(EDITOR, OTHER)
        val other = navigator.heldChange.register(OTHER) { EditorDraft.Changed }
        val unchanged = navigator.heldChange.register(InsightsRoute) { EditorDraft.Unchanged }
        assertWaits(navigator) { switchTo(TodayRoute) }

        unchanged.close()
        other.close()
        assertTrue(navigator.isHeld())

        navigator.restore(NavigationSnapshot(listOf(listOf(IllnessesRoute, OTHER))))
        val last = navigator.heldChange.register(OTHER) { EditorDraft.Changed }
        assertWaits(navigator) { switchTo(TodayRoute) }
        last.close()
        assertFalse(navigator.isHeld())
    }

    /** ADR 0014 opens an illness editor over Today, so two can be open: only the one that goes is asked for. */
    @Test
    fun onlyAnEditorTheChangeDropsIsAskedFor() = runTest {
        draft = EditorDraft.Unchanged
        val navigator = AppNavigator(TestAppDispatchers(testScheduler))
        navigator.navigate(OTHER)
        navigator.switchTo(IllnessesRoute)
        navigator.navigate(EDITOR)
        runCurrent()
        navigator.heldChange.register(OTHER) { EditorDraft.Changed }
        navigator.heldChange.register(EDITOR) { draft }

        assertGoesOn(navigator) { switchTo(TodayRoute) }

        assertEquals(listOf(TodayRoute, OTHER), navigator.backStack)
    }
}
