package com.raddware.flaremap

import androidx.navigation3.runtime.NavKey
import com.raddware.flaremap.core.navigation.NavigationSnapshot
import com.raddware.flaremap.core.testing.TestAppDispatchers
import com.raddware.flaremap.feature.checkin.api.CheckInRoute
import com.raddware.flaremap.feature.illnesses.api.IllnessEditorRoute
import com.raddware.flaremap.feature.people.api.PersonEditorRoute
import com.raddware.flaremap.feature.treatments.api.AsNeededRoute
import com.raddware.flaremap.feature.treatments.api.TreatmentEditorRoute
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.descriptors.elementNames
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * After a process end no editor gets the number of one that was not in the saved stacks, because what the host saved
 * for that one may still be there (ADR 0004, addendum of 2026-12-23). On the real navigator, with no Compose host.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class EditorOpeningsTest {
    private fun TestScope.navigator() = AppNavigator(TestAppDispatchers(testScheduler))

    /** The navigator after a process end while the editor [open] opened waited, by [close], under a check-in. */
    private fun TestScope.restoredWithoutTheEditor(
        open: (AppNavigator) -> Unit,
        close: (AppNavigator) -> Unit,
    ): AppNavigator {
        val before = navigator()
        open(before)
        before.openCheckIn()
        close(before)
        testScheduler.runCurrent()
        val saved = before.snapshot()
        assertEquals(listOf(listOf(StartRoute, CheckInRoute(opening = 0))), saved.stacks)
        return navigator().also { it.restore(saved) }
    }

    private fun TestScope.topAfter(navigator: AppNavigator, open: (AppNavigator) -> Unit): NavKey {
        navigator.goBackFrom { it is CheckInRoute }
        open(navigator)
        testScheduler.runCurrent()
        return navigator.backStack.last()
    }

    @Test
    fun anIllnessEditorNeverReusesTheNumberOfOneThatWaitedAtAProcessEnd() = runTest {
        val open = { navigator: AppNavigator -> AppIllnessesNavigation(navigator).addBlankIllness() }
        val restored = restoredWithoutTheEditor(open) { AppIllnessesNavigation(it).closeEditor(opening = 0) }

        assertEquals(IllnessEditorRoute(opening = 1), topAfter(restored, open))
    }

    @Test
    fun aPersonEditorNeverReusesTheNumberOfOneThatWaitedAtAProcessEnd() = runTest {
        val open = { navigator: AppNavigator -> AppPeopleNavigation(navigator).addPerson() }
        val restored = restoredWithoutTheEditor(open) { AppPeopleNavigation(it).closeEditor(opening = 0) }

        assertEquals(PersonEditorRoute(opening = 1), topAfter(restored, open))
    }

    @Test
    fun anAsNeededLogNeverReusesTheNumberOfOneThatWaitedAtAProcessEnd() = runTest {
        val open = { navigator: AppNavigator -> AppTreatmentsNavigation(navigator).openAsNeeded("t1") }
        val restored = restoredWithoutTheEditor(open) { AppTreatmentsNavigation(it).closeAsNeeded(opening = 0) }

        assertEquals(AsNeededRoute("t1", opening = 1), topAfter(restored, open))
    }

    /** This editor never waits under another screen, but it can still slide out when the process ends. */
    @Test
    fun aTreatmentEditorNeverReusesTheNumberOfOneThatHadLeftBeforeAProcessEnd() = runTest {
        val before = navigator()
        AppTreatmentsNavigation(before).addTreatment()
        before.goBack()
        testScheduler.runCurrent()
        val restored = navigator().also { it.restore(before.snapshot()) }

        val top = topAfter(restored) { AppTreatmentsNavigation(it).addTreatment() }

        assertEquals(TreatmentEditorRoute(opening = 1), top)
    }

    /** The saved number is read when an editor opens, so a navigation made before the restore gets it too. */
    @Test
    fun aNavigationMadeBeforeTheRestoreCountsFromTheSavedNumberToo() = runTest {
        val navigator = navigator()
        val people = AppPeopleNavigation(navigator)
        navigator.restore(NavigationSnapshot(listOf(listOf(StartRoute)), nextOpening = 3))

        people.addPerson()
        testScheduler.runCurrent()

        assertEquals(PersonEditorRoute(opening = 3), navigator.backStack.last())
    }

    /** The number outlives a second process end with no editor opened between the two. */
    @Test
    fun theSavedNumberIsSavedAgain() = runTest {
        val navigator = navigator()
        navigator.restore(NavigationSnapshot(listOf(listOf(StartRoute)), nextOpening = 3))

        assertEquals(3, navigator.snapshot().nextOpening)
    }

    /** A new route with an `opening` that [openingNumber] does not know would not be counted, and this fails. */
    @OptIn(ExperimentalSerializationApi::class)
    @Test
    fun everyRouteWithAnOpeningIsCounted() {
        val withOpening = everyRoute.filter { route ->
            val serializer = assertNotNull(routeSerializers.getPolymorphic(NavKey::class, route), "$route")
            "opening" in serializer.descriptor.elementNames
        }

        assertTrue(withOpening.isNotEmpty())
        assertEquals(withOpening, everyRoute.filter { it.openingNumber != null })
    }
}
