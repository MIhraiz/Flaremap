package com.raddware.flaremap

import com.raddware.flaremap.core.testing.TestAppDispatchers
import com.raddware.flaremap.feature.checkin.api.CheckInRoute
import com.raddware.flaremap.feature.illnesses.api.IllnessesRoute
import com.raddware.flaremap.feature.treatments.api.AsNeededRoute
import com.raddware.flaremap.feature.treatments.api.TreatmentEditorRoute
import com.raddware.flaremap.feature.treatments.api.TreatmentsRoute
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The treatments' navigation on the real navigator, with no Compose host (NAV-02, NAV-04, NAV-06). */
@OptIn(ExperimentalCoroutinesApi::class)
class AppTreatmentsNavigationTest {
    /** The navigator with the treatments list shown over a destination's root. */
    private fun TestScope.navigator() = AppNavigator(TestAppDispatchers(testScheduler)).also {
        it.switchTo(IllnessesRoute)
        it.navigate(TreatmentsRoute)
        testScheduler.runCurrent()
    }

    private val list = listOf(IllnessesRoute, TreatmentsRoute)

    @Test
    fun openingATreatmentOpensItsEditorAndNamesItAsOpen() = runTest {
        val navigator = navigator()
        val navigation = AppTreatmentsNavigation(navigator)

        navigation.openTreatment("t1")
        testScheduler.runCurrent()

        assertEquals(list + TreatmentEditorRoute("t1"), navigator.shownStackFlow.value)
        assertEquals("t1", navigation.openTreatmentId.first())
    }

    @Test
    fun openingAnotherTreatmentTakesTheEditorsPlace() = runTest {
        val navigator = navigator()
        val navigation = AppTreatmentsNavigation(navigator)

        navigation.openTreatment("t1")
        navigation.openTreatment("t2")
        testScheduler.runCurrent()

        assertEquals(list + TreatmentEditorRoute("t2", opening = 1), navigator.shownStackFlow.value)
    }

    @Test
    fun addingTwiceOpensOneNewEditor() = runTest {
        val navigator = navigator()
        val navigation = AppTreatmentsNavigation(navigator)

        navigation.addTreatment()
        navigation.addTreatment()
        testScheduler.runCurrent()

        assertEquals(list + TreatmentEditorRoute(), navigator.shownStackFlow.value)
    }

    @Test
    fun theAsNeededLogOpensOnceAndClosesAlone() = runTest {
        val navigator = navigator()
        val navigation = AppTreatmentsNavigation(navigator)

        navigation.openAsNeeded("t1")
        navigation.openAsNeeded("t1")
        testScheduler.runCurrent()
        assertEquals(list + AsNeededRoute("t1"), navigator.shownStackFlow.value)

        navigation.closeAsNeeded(0)
        navigation.closeAsNeeded(0)
        testScheduler.runCurrent()
        assertEquals(list, navigator.shownStackFlow.value)
    }

    /** A log that has left and the one opened after it are not equal, and only the one named leaves. */
    @Test
    fun eachLogIsNumberedAndOnlyTheNamedOneLeaves() = runTest {
        val navigator = navigator()
        val navigation = AppTreatmentsNavigation(navigator)
        navigation.openAsNeeded("t1")
        navigation.closeAsNeeded(0)
        navigation.openAsNeeded("t1")
        navigation.closeAsNeeded(0)
        testScheduler.runCurrent()

        assertEquals(list + AsNeededRoute("t1", opening = 1), navigator.shownStackFlow.value)
    }

    /** Saved beside or under the check-in, the log leaves once that closes (ADR 0004, addendum of 2026-12-22). */
    @Test
    fun aCoveredAsNeededLogLeavesOnceUncovered() = runTest {
        val navigator = navigator()
        val navigation = AppTreatmentsNavigation(navigator)
        navigation.openAsNeeded("t1")
        navigator.openCheckIn()
        testScheduler.runCurrent()
        val covered = navigator.shownStackFlow.value

        navigation.closeAsNeeded(0)
        testScheduler.runCurrent()
        assertEquals(covered, navigator.shownStackFlow.value)

        navigator.goBackFrom { it is CheckInRoute }
        testScheduler.runCurrent()
        assertEquals(list, navigator.shownStackFlow.value)
    }

    @Test
    fun closingTheListTwiceLeavesItOnce() = runTest {
        val navigator = navigator()
        val navigation = AppTreatmentsNavigation(navigator)

        navigation.closeTreatments()
        navigation.closeTreatments()
        testScheduler.runCurrent()

        assertEquals(listOf(IllnessesRoute), navigator.shownStackFlow.value)
    }
}
