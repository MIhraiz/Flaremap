package com.raddware.flaremap

import androidx.navigation3.runtime.NavKey
import com.raddware.flaremap.core.navigation.EditorDraft
import com.raddware.flaremap.core.testing.TestAppDispatchers
import com.raddware.flaremap.feature.checkin.api.CheckInRoute
import com.raddware.flaremap.feature.illnesses.api.IllnessEditorRoute
import com.raddware.flaremap.feature.illnesses.api.IllnessesRoute
import com.raddware.flaremap.feature.insights.api.InsightsRoute
import com.raddware.flaremap.feature.today.api.TodayRoute
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private val EDITOR = IllnessEditorRoute(illnessId = "i1")
private val CHECK_IN = CheckInRoute(opening = 0)
private val COVERED = listOf(TodayRoute, IllnessesRoute, EDITOR, CHECK_IN)

/**
 * The user's navigation with a check-in that has something to lose, alone or over an illness editor that has (ADR 0004,
 * addendum of 2026-12-23; S1129). The drafts are the test's: what each one answers is tested with its own ViewModel.
 */
class CheckInDraftTest {
    private var editor = EditorDraft.Changed
    private var checkIn = EditorDraft.Changed

    /** The check-in over the editor of an illness, both registered. */
    private fun TestScope.navigator(): AppNavigator {
        val navigator = AppNavigator(TestAppDispatchers(testScheduler))
        navigator.switchTo(IllnessesRoute)
        navigator.navigate(EDITOR)
        navigator.openCheckIn()
        testScheduler.runCurrent()
        navigator.heldChange.register(EDITOR) { editor }
        navigator.heldChange.register(CHECK_IN) { checkIn }
        return navigator
    }

    private suspend fun AppNavigator.isHeld() = heldChange.isHeld.first()

    /** One question for the two of them: "Discard" answers for both, and nothing is asked after it. */
    @Test
    fun aChangedCheckInOverAChangedEditorIsOneQuestionAndDiscardDropsBoth() = runTest {
        val navigator = navigator()
        val asked = mutableListOf<Boolean>()
        navigator.heldChange.isHeld.onEach { asked += it }.launchIn(backgroundScope)
        testScheduler.runCurrent()

        navigator.switchTo(TodayRoute)
        testScheduler.runCurrent()
        assertEquals<List<NavKey>>(COVERED, navigator.backStack.toList())
        navigator.answerHeldChange(discard = true)
        testScheduler.runCurrent()

        assertEquals(listOf<NavKey>(TodayRoute), navigator.backStack.toList())
        assertEquals(listOf(false, true, false), asked)
    }

    @Test
    fun keepEditingKeepsBoth() = runTest {
        val navigator = navigator()
        navigator.switchTo(TodayRoute)
        testScheduler.runCurrent()

        navigator.answerHeldChange(discard = false)
        testScheduler.runCurrent()

        assertFalse(navigator.isHeld())
        assertEquals<List<NavKey>>(COVERED, navigator.backStack.toList())
    }

    @Test
    fun eitherOneChangedIsEnoughToAskAndNeitherIsNot() = runTest {
        val drafts = listOf(EditorDraft.Unchanged, EditorDraft.Changed)
        for (ofEditor in drafts) {
            for (ofCheckIn in drafts) {
                editor = ofEditor
                checkIn = ofCheckIn
                val navigator = navigator()

                navigator.switchTo(TodayRoute)
                testScheduler.runCurrent()

                val asks = EditorDraft.Changed in listOf(ofEditor, ofCheckIn)
                assertEquals(asks, navigator.isHeld(), "Editor $ofEditor, check-in $ofCheckIn")
            }
        }
    }

    /** The host's back drops the check-in alone, so the editor under it, changed too, is not what it asks about. */
    @Test
    fun aBackFromTheCheckInAsksForTheCheckInAlone() = runTest {
        val navigator = navigator()
        navigator.goBackFrom(CHECK_IN, navigator.backStack.size)
        testScheduler.runCurrent()
        assertTrue(navigator.isHeld())

        navigator.answerHeldChange(discard = true)
        testScheduler.runCurrent()
        assertEquals(listOf(TodayRoute, IllnessesRoute, EDITOR), navigator.backStack.toList())

        val unchanged = navigator()
        checkIn = EditorDraft.Unchanged
        unchanged.goBackFrom(CHECK_IN, unchanged.backStack.size)
        testScheduler.runCurrent()
        assertFalse(unchanged.isHeld())
        assertEquals(listOf(TodayRoute, IllnessesRoute, EDITOR), unchanged.backStack.toList())
    }

    /** Saved or discarded by its own question, the check-in goes unasked, and the changed editor is still there. */
    @Test
    fun theCheckInsOwnLeaveNeverAsksAndKeepsTheEditor() = runTest {
        val navigator = navigator()

        AppCheckInNavigation(navigator).closeCheckIn(opening = 0)
        testScheduler.runCurrent()

        assertFalse(navigator.isHeld())
        assertEquals(listOf(TodayRoute, IllnessesRoute, EDITOR), navigator.backStack.toList())
    }

    @Test
    fun whileTheCheckInSavesNothingLeavesOrCoversIt() = runTest {
        checkIn = EditorDraft.Saving
        val navigator = navigator()
        val changes = listOf<AppNavigator.() -> Unit>(
            { switchTo(TodayRoute) },
            { switchTo(InsightsRoute) },
            { navigate(IllnessEditorRoute(illnessId = "i2")) },
            { goBack() },
        )
        for (change in changes) {
            navigator.change()
            testScheduler.runCurrent()

            assertFalse(navigator.isHeld())
            assertEquals<List<NavKey>>(COVERED, navigator.backStack.toList())
        }
    }

    /** Left under Illnesses while Insights is shown: going to Today drops that stack, so it asks from there. */
    @Test
    fun aChangedCheckInInAnotherDestinationIsAskedForToo() = runTest {
        editor = EditorDraft.Unchanged
        val navigator = navigator()
        navigator.switchTo(InsightsRoute)
        testScheduler.runCurrent()
        assertFalse(navigator.isHeld(), "Another tab keeps it")

        navigator.switchTo(TodayRoute)
        testScheduler.runCurrent()

        assertTrue(navigator.isHeld())
        assertEquals(InsightsRoute, navigator.activeDestination.value)
    }
}
