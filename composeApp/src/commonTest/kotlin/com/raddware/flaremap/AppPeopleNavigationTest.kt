package com.raddware.flaremap

import androidx.navigation3.runtime.NavKey
import com.raddware.flaremap.core.testing.TestAppDispatchers
import com.raddware.flaremap.feature.people.api.PeopleRoute
import com.raddware.flaremap.feature.people.api.PersonEditorRoute
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The people feature's wishes on the real navigator, with no Compose host (NAV-02, NAV-04). */
class AppPeopleNavigationTest {
    private fun TestScope.navigator() = AppNavigator(TestAppDispatchers(testScheduler)).apply {
        navigate(PeopleRoute)
        testScheduler.runCurrent()
    }

    @Test
    fun openPersonOpensThatPersonsEditorAboveTheList() = runTest {
        val navigator = navigator()

        AppPeopleNavigation(navigator).openPerson("p2")
        testScheduler.runCurrent()

        assertEquals(listOf(StartRoute, PeopleRoute, PersonEditorRoute(personId = "p2")), navigator.backStack)
    }

    @Test
    fun addPersonOpensTheEditorWithNoPerson() = runTest {
        val navigator = navigator()

        AppPeopleNavigation(navigator).addPerson()
        testScheduler.runCurrent()

        assertEquals(listOf(StartRoute, PeopleRoute, PersonEditorRoute(personId = null)), navigator.backStack)
    }

    @Test
    fun backLeavesTheList() = runTest {
        val navigator = navigator()

        AppPeopleNavigation(navigator).back()
        testScheduler.runCurrent()

        assertEquals(listOf<NavKey>(StartRoute), navigator.backStack)
    }

    /** Save, Delete and Discard in the editor all end in `back()`: the list is what is left, not a second one. */
    @Test
    fun backFromTheEditorLeavesTheListItWasOpenedAbove() = runTest {
        val navigator = navigator()
        val people = AppPeopleNavigation(navigator)
        people.openPerson("p2")
        testScheduler.runCurrent()

        people.back()
        testScheduler.runCurrent()

        assertEquals(listOf(StartRoute, PeopleRoute), navigator.backStack)
    }

    @Test
    fun addingThenGoingBackThenAddingAgainOpensAFreshEditor() = runTest {
        val navigator = navigator()
        val people = AppPeopleNavigation(navigator)

        people.addPerson()
        testScheduler.runCurrent()
        people.back()
        testScheduler.runCurrent()
        people.addPerson()
        testScheduler.runCurrent()

        assertEquals(listOf(StartRoute, PeopleRoute, PersonEditorRoute(personId = null)), navigator.backStack)
    }
}
